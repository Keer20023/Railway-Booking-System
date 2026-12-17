package com.railway.booking.service;

import com.railway.booking.dto.ChatAction;
import com.railway.booking.dto.ChatHistoryItem;
import com.railway.booking.dto.ChatRequest;
import com.railway.booking.dto.ChatResponse;
import com.railway.booking.entity.Booking;
import com.railway.booking.entity.Train;
import com.railway.booking.entity.User;
import com.railway.booking.repository.BookingRepository;
import com.railway.booking.repository.TrainRepository;
import com.railway.booking.repository.UserRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private static final String MODE_GEMINI = "GEMINI_AI";
    private static final String MODE_LOCAL = "LOCAL_ASSISTANT";
    private static final int MAX_HISTORY_ITEMS = 8;

    private static final Pattern BOOKING_ID_PATTERN =
            Pattern.compile("(?:booking\\s*(?:id)?|pnr|ticket|rbs-?|#)\\s*0*(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern SEAT_COUNT_PATTERN =
            Pattern.compile("\\b(\\d+)\\s*(?:(?:ac|sleeper|general)\\s+)?(?:seat|seats|ticket|tickets|passenger|passengers)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern ISO_DATE_PATTERN =
            Pattern.compile("\\b(\\d{4}-\\d{2}-\\d{2})\\b");

    private final TrainRepository trainRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    @Value("${gemini.model:gemini-2.5-flash}")
    private String geminiModel;

    public ChatService(
            TrainRepository trainRepository,
            BookingRepository bookingRepository,
            UserRepository userRepository,
            ObjectMapper objectMapper) {
        this.trainRepository = trainRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.create("https://generativelanguage.googleapis.com");
    }

    public boolean isGeminiConfigured() {
        return geminiApiKey != null && !geminiApiKey.isBlank();
    }

    public String getGeminiModel() {
        return geminiModel;
    }

    public ChatResponse chat(ChatRequest request) {
        String message = request.getMessage().trim();
        Integer userId = request.getUserId();

        if (isGeminiConfigured()) {
            try {
                ChatResponse aiResponse = callGemini(message, userId, request.getHistory());
                if (aiResponse != null && aiResponse.getReply() != null && !aiResponse.getReply().isBlank()) {
                    aiResponse.setAction(sanitizeAction(aiResponse.getAction(), userId));
                    return aiResponse;
                }
            } catch (Exception ex) {
                log.warn("Gemini API call failed, using local railway assistant fallback: {}", ex.getMessage());
            }
        }

        ChatResponse fallback = handleLocalFallback(message, userId);
        fallback.setAction(sanitizeAction(fallback.getAction(), userId));
        return fallback;
    }

    @SuppressWarnings("unchecked")
    private ChatResponse callGemini(String message, Integer userId, List<ChatHistoryItem> history) {
        List<Train> trains = trainRepository.findAll();
        String systemPrompt = buildSystemInstruction(userId, trains);

        List<Map<String, Object>> contents = new ArrayList<>();
        if (history != null && !history.isEmpty()) {
            int start = Math.max(0, history.size() - MAX_HISTORY_ITEMS);
            for (int i = start; i < history.size(); i++) {
                ChatHistoryItem item = history.get(i);
                if (item == null || item.getText() == null || item.getText().isBlank()) {
                    continue;
                }
                String role = "assistant".equalsIgnoreCase(item.getRole()) ? "model" : "user";
                contents.add(Map.of(
                        "role", role,
                        "parts", List.of(Map.of("text", item.getText()))
                ));
            }
        }
        contents.add(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", message))
        ));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("systemInstruction", Map.of(
                "parts", List.of(Map.of("text", systemPrompt))
        ));
        body.put("contents", contents);
        body.put("generationConfig", Map.of(
                "temperature", 0.2,
                "responseMimeType", "application/json",
                "responseSchema", buildResponseSchema()
        ));

        Map<String, Object> rawResponse = restClient.post()
                .uri("/v1beta/models/{model}:generateContent", geminiModel)
                .header("x-goog-api-key", geminiApiKey.trim())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);

        String jsonText = extractGeminiText(rawResponse);
        if (jsonText == null || jsonText.isBlank()) {
            return null;
        }

        GeminiPayload payload = objectMapper.readValue(jsonText, GeminiPayload.class);
        return new ChatResponse(payload.getReply(), MODE_GEMINI, payload.getAction());
    }

    @SuppressWarnings("unchecked")
    private String extractGeminiText(Map<String, Object> rawResponse) {
        if (rawResponse == null) {
            return null;
        }
        Object candidatesObj = rawResponse.get("candidates");
        if (!(candidatesObj instanceof List<?> candidates) || candidates.isEmpty()) {
            return null;
        }
        Object firstCandidate = candidates.get(0);
        if (!(firstCandidate instanceof Map<?, ?> candidateMap)) {
            return null;
        }
        Object contentObj = candidateMap.get("content");
        if (!(contentObj instanceof Map<?, ?> contentMap)) {
            return null;
        }
        Object partsObj = contentMap.get("parts");
        if (!(partsObj instanceof List<?> parts) || parts.isEmpty()) {
            return null;
        }
        Object firstPart = parts.get(0);
        if (!(firstPart instanceof Map<?, ?> partMap)) {
            return null;
        }
        Object textObj = partMap.get("text");
        return textObj != null ? textObj.toString() : null;
    }

    private Map<String, Object> buildResponseSchema() {
        Map<String, Object> actionProps = new LinkedHashMap<>();
        actionProps.put("type", Map.of(
                "type", "STRING",
                "enum", List.of("NONE", "PREFILL_BOOKING", "CANCEL_BOOKING", "VIEW_TICKET", "SHOW_BOOKINGS")
        ));
        actionProps.put("trainId", Map.of("type", "INTEGER"));
        actionProps.put("seatClass", Map.of("type", "STRING"));
        actionProps.put("numberOfSeats", Map.of("type", "INTEGER"));
        actionProps.put("journeyDate", Map.of("type", "STRING"));
        actionProps.put("bookingId", Map.of("type", "INTEGER"));
        actionProps.put("label", Map.of("type", "STRING"));

        Map<String, Object> rootProps = new LinkedHashMap<>();
        rootProps.put("reply", Map.of("type", "STRING"));
        rootProps.put("action", Map.of(
                "type", "OBJECT",
                "properties", actionProps
        ));

        return Map.of(
                "type", "OBJECT",
                "properties", rootProps,
                "required", List.of("reply")
        );
    }

    private String buildSystemInstruction(Integer userId, List<Train> trains) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are the AI Railway Assistant for the Railway Booking System web app.\n");
        sb.append("Today's date is ").append(LocalDate.now()).append(".\n");
        sb.append("Rules:\n");
        sb.append("- Answer concisely, accurately, and politely using ONLY the live database facts below.\n");
        sb.append("- Never invent train numbers, routes, seat counts, or bookings.\n");
        sb.append("- Fares per seat: AC = Rs 1250 (₹1250), Sleeper = Rs 750 (₹750), General = Rs 400 (₹400).\n");
        sb.append("- App features: Passenger registration & login, search trains by source/destination, book tickets, view My Bookings, cancel CONFIRMED bookings (restores train seats), view e-ticket with QR code, print ticket, and download PDF.\n");
        sb.append("- Booking date cannot be in the past; duplicate confirmed bookings for the same user, train, and exact journey date/time are not allowed.\n");
        sb.append("- Use `action` when helpful:\n");
        sb.append("  * `PREFILL_BOOKING`: when the user wants to book or select a train (include trainId, and optionally seatClass in [AC, Sleeper, General], numberOfSeats, journeyDate in YYYY-MM-DD, and a short button label like 'Fill Booking Form').\n");
        sb.append("  * `VIEW_TICKET`: when the user wants to see/print/download a ticket for one of their bookings (include bookingId and label like 'Open Ticket #12').\n");
        sb.append("  * `CANCEL_BOOKING`: when the user wants to cancel one of their CONFIRMED bookings (include bookingId and label like 'Cancel Booking #12').\n");
        sb.append("  * `SHOW_BOOKINGS`: when a logged-in user asks to view their bookings list.\n");
        sb.append("  * `NONE`: for normal answers/FAQs.\n");
        sb.append("- Never expose or guess another user's bookings. If userId is not logged in and they ask for personal bookings or cancellations, tell them to log in first under Passenger Login.\n\n");

        sb.append("LIVE TRAINS IN DATABASE:\n");
        if (trains.isEmpty()) {
            sb.append("(No trains are currently in the database.)\n");
        } else {
            for (Train train : trains) {
                sb.append(String.format(
                        "- trainId=%d | %s - %s | %s -> %s | Dep: %s | Arr: %s | AvailableSeats: %d/%d%n",
                        train.getTrainId(),
                        train.getTrainNumber(),
                        train.getTrainName(),
                        train.getSource(),
                        train.getDestination(),
                        train.getDepartureTime(),
                        train.getArrivalTime(),
                        safeAvailableSeats(train),
                        train.getTotalSeats() != null ? train.getTotalSeats() : 0
                ));
            }
        }

        sb.append("\nPASSENGER CONTEXT:\n");
        if (userId == null) {
            sb.append("Passenger is NOT logged in.\n");
        } else {
            Optional<User> userOpt = userRepository.findById(userId);
            if (userOpt.isEmpty()) {
                sb.append("Passenger ID ").append(userId).append(" was not found.\n");
            } else {
                User user = userOpt.get();
                sb.append("Logged-in passenger: ").append(user.getName())
                        .append(" (userId=").append(user.getUserId()).append(")\n");
                List<Booking> bookings = bookingRepository.findByUserId(userId);
                if (bookings.isEmpty()) {
                    sb.append("Bookings: none.\n");
                } else {
                    sb.append("Passenger bookings:\n");
                    for (Booking b : bookings) {
                        sb.append(String.format(
                                "- bookingId=%d (Ref RBS-%06d) | trainId=%d | %s -> %s | Date: %s | Class: %s | Seats: %d | Total: ₹%.0f | Status: %s%n",
                                b.getBookingId(),
                                b.getBookingId(),
                                b.getTrainId(),
                                b.getSource(),
                                b.getDestination(),
                                b.getJourneyDate(),
                                b.getSeatClass(),
                                b.getNumberOfSeats(),
                                b.getTotalAmount() != null ? b.getTotalAmount() : 0.0,
                                b.getBookingStatus()
                        ));
                    }
                }
            }
        }
        return sb.toString();
    }

    private ChatResponse handleLocalFallback(String message, Integer userId) {
        String lower = message.toLowerCase(Locale.ROOT);
        List<Train> trains = trainRepository.findAll();

        if (isGreeting(lower)) {
            return new ChatResponse(
                    "Hello! I'm your Railway Assistant. I can help you search trains, check live seat availability, calculate AC/Sleeper/General fares, check or cancel your bookings, and open your e-ticket.\n\nTry asking:\n• \"Show all trains\"\n• \"Trains from Delhi to Mumbai\"\n• \"How much are 2 AC tickets?\"\n• \"Show my bookings\"",
                    MODE_LOCAL,
                    null
            );
        }

        // Fare inquiry (checked before general "ticket" intent so "2 AC tickets cost" resolves to fare)
        if (lower.contains("fare") || lower.contains("price") || lower.contains("cost") || lower.contains("rate") || lower.contains("how much")) {
            String seatClass = extractSeatClass(lower);
            Integer seatCount = extractSeatCount(lower);
            if (seatClass != null && seatCount != null) {
                int total = farePerSeat(seatClass) * seatCount;
                return new ChatResponse(
                        String.format("%d %s ticket(s) cost **₹%d** (₹%d per seat).\n\nAll class fares:\n• AC: ₹1250/seat\n• Sleeper: ₹750/seat\n• General: ₹400/seat",
                                seatCount, seatClass, total, farePerSeat(seatClass)),
                        MODE_LOCAL,
                        null
                );
            }
            return new ChatResponse(
                    "Ticket fares per seat are:\n• **AC:** ₹1250\n• **Sleeper:** ₹750\n• **General:** ₹400\n\nTotal fare is calculated automatically as `fare × number of seats`.",
                    MODE_LOCAL,
                    null
            );
        }

        // Ticket or Cancel or Booking ID requests
        Integer mentionedBookingId = extractBookingId(message);
        if (lower.contains("cancel")) {
            return handleCancelIntent(mentionedBookingId, userId);
        }
        if (lower.contains("ticket") || lower.contains("qr") || lower.contains("pdf") || lower.contains("print")) {
            if (lower.contains("how") || (lower.contains("download") && mentionedBookingId == null && userId == null)) {
                return new ChatResponse(
                        "To view, print, or download your ticket as PDF:\n1. Log in under **Passenger Login**.\n2. Go to **My Bookings** and click **View Ticket**.\n3. Inside the ticket popup (which includes your QR code), click **Print Ticket** or **Download Ticket PDF**.",
                        MODE_LOCAL,
                        null
                );
            }
            return handleTicketIntent(mentionedBookingId, userId);
        }

        if (lower.contains("my booking") || lower.contains("status") || lower.contains("pnr") || mentionedBookingId != null) {
            return handleBookingsLookup(mentionedBookingId, userId, trains);
        }

        // Booking assistance / prefill
        if (lower.contains("book") || lower.contains("reserve") || lower.contains("select train")) {
            Train matchedTrain = findBestMatchingTrain(lower, trains);
            String seatClass = extractSeatClass(lower);
            Integer seatCount = extractSeatCount(lower);
            String journeyDate = extractJourneyDate(lower);

            if (matchedTrain != null) {
                StringBuilder reply = new StringBuilder();
                reply.append(String.format("I found **%s - %s** (%s to %s, %d seats available).",
                        matchedTrain.getTrainNumber(),
                        matchedTrain.getTrainName(),
                        matchedTrain.getSource(),
                        matchedTrain.getDestination(),
                        safeAvailableSeats(matchedTrain)));
                if (seatClass != null && seatCount != null) {
                    reply.append(String.format(" Estimated fare for %d %s seat(s): ₹%d.",
                            seatCount, seatClass, farePerSeat(seatClass) * seatCount));
                }
                reply.append(" Click **Fill Booking Form** below to load it into the booking section.");

                ChatAction action = new ChatAction(
                        "PREFILL_BOOKING",
                        matchedTrain.getTrainId(),
                        seatClass,
                        seatCount != null ? seatCount : 1,
                        journeyDate,
                        null,
                        "Fill Booking Form"
                );
                return new ChatResponse(reply.toString(), MODE_LOCAL, action);
            }

            if (lower.contains("how")) {
                return new ChatResponse(
                        "To book a ticket:\n1. Search or select a train in **Book Tickets**.\n2. Enter passenger details (or log in first if you already have an account).\n3. Pick your journey date, seat class (**AC ₹1250**, **Sleeper ₹750**, **General ₹400**), and number of seats, then click **Book Now**.",
                        MODE_LOCAL,
                        null
                );
            }
        }

        // Train search / availability
        if (lower.contains("train") || lower.contains("seat") || lower.contains("available") || lower.contains("route")
                || lower.contains("schedule") || lower.contains("from") || lower.contains("to") || lower.contains("show all")) {
            return handleTrainSearch(lower, trains);
        }

        // Login / registration FAQs
        if (lower.contains("login") || lower.contains("register") || lower.contains("password") || lower.contains("account")) {
            return new ChatResponse(
                    "New passengers are registered automatically when submitting the **Book Tickets** form (password must be at least 6 characters and is encrypted with BCrypt). Existing passengers can sign in anytime using **Passenger Login** with their email and password.",
                    MODE_LOCAL,
                    null
            );
        }

        // General station match even without the word "train"
        List<Train> stationMatches = filterTrainsByText(lower, trains);
        if (!stationMatches.isEmpty()) {
            return formatTrainsReply(stationMatches);
        }

        return new ChatResponse(
                "I can help with:\n• **Train search & seats:** e.g. \"Show all trains\" or \"Trains from Delhi to Mumbai\"\n• **Fares:** \"What is the AC and Sleeper fare?\"\n• **Booking help:** \"Book 2 AC seats on train 12301 tomorrow\"\n• **Your bookings & tickets:** \"Show my bookings\", \"View ticket #1\", or \"Cancel booking #1\"",
                MODE_LOCAL,
                null
        );
    }

    private ChatResponse handleTrainSearch(String lower, List<Train> trains) {
        if (trains.isEmpty()) {
            return new ChatResponse("There are currently no trains added in the database.", MODE_LOCAL, null);
        }

        List<Train> matches = filterTrainsByText(lower, trains);
        if (matches.isEmpty() && (lower.contains("all") || lower.contains("available") || lower.contains("list") || lower.contains("show"))) {
            matches = trains;
        }
        if (matches.isEmpty()) {
            return new ChatResponse(
                    "I couldn't find a train matching that route or name. Ask \"Show all trains\" to see every available route.",
                    MODE_LOCAL,
                    null
            );
        }
        return formatTrainsReply(matches);
    }

    private ChatResponse formatTrainsReply(List<Train> matches) {
        StringBuilder sb = new StringBuilder();
        sb.append("Here ").append(matches.size() == 1 ? "is the matching train:\n" : "are the matching trains:\n");
        for (Train t : matches) {
            sb.append(String.format("• **%s - %s**: %s → %s | Dep %s, Arr %s | Seats: %d/%d%n",
                    t.getTrainNumber(),
                    t.getTrainName(),
                    t.getSource(),
                    t.getDestination(),
                    t.getDepartureTime(),
                    t.getArrivalTime(),
                    safeAvailableSeats(t),
                    t.getTotalSeats() != null ? t.getTotalSeats() : 0));
        }

        ChatAction action = null;
        if (matches.size() == 1) {
            Train only = matches.get(0);
            action = new ChatAction("PREFILL_BOOKING", only.getTrainId(), null, 1, null, null, "Select " + only.getTrainName());
        }
        return new ChatResponse(sb.toString().trim(), MODE_LOCAL, action);
    }

    private ChatResponse handleBookingsLookup(Integer bookingId, Integer userId, List<Train> trains) {
        if (userId == null) {
            return new ChatResponse(
                    "Please log in under **Passenger Login** first so I can securely view your bookings and ticket status.",
                    MODE_LOCAL,
                    null
            );
        }

        List<Booking> bookings = bookingRepository.findByUserId(userId);
        if (bookings.isEmpty()) {
            return new ChatResponse("You don't have any bookings yet. Use **Book Tickets** or ask me to help you select a train!", MODE_LOCAL, null);
        }

        if (bookingId != null) {
            Optional<Booking> match = bookings.stream().filter(b -> bookingId.equals(b.getBookingId())).findFirst();
            if (match.isEmpty()) {
                return new ChatResponse(
                        "I couldn't find Booking #" + bookingId + " under your account.",
                        MODE_LOCAL,
                        null
                );
            }
            Booking b = match.get();
            String trainLabel = resolveTrainName(b.getTrainId(), trains);
            return new ChatResponse(
                    String.format("Booking **#%d** (Ref `RBS-%06d`): %s | %s → %s | %s | %s × %d seat(s) | ₹%.0f | Status: **%s**",
                            b.getBookingId(),
                            b.getBookingId(),
                            trainLabel,
                            b.getSource(),
                            b.getDestination(),
                            b.getJourneyDate(),
                            b.getSeatClass(),
                            b.getNumberOfSeats(),
                            b.getTotalAmount() != null ? b.getTotalAmount() : 0.0,
                            b.getBookingStatus()),
                    MODE_LOCAL,
                    new ChatAction("VIEW_TICKET", null, null, null, null, b.getBookingId(), "View Ticket #" + b.getBookingId())
            );
        }

        StringBuilder sb = new StringBuilder("Your bookings:\n");
        for (Booking b : bookings) {
            sb.append(String.format("• **#%d** (%s): %s → %s | %s | %d seat(s) | ₹%.0f | **%s**%n",
                    b.getBookingId(),
                    resolveTrainName(b.getTrainId(), trains),
                    b.getSource(),
                    b.getDestination(),
                    b.getSeatClass(),
                    b.getNumberOfSeats(),
                    b.getTotalAmount() != null ? b.getTotalAmount() : 0.0,
                    b.getBookingStatus()));
        }
        return new ChatResponse(
                sb.toString().trim(),
                MODE_LOCAL,
                new ChatAction("SHOW_BOOKINGS", null, null, null, null, null, "Go to My Bookings")
        );
    }

    private ChatResponse handleTicketIntent(Integer bookingId, Integer userId) {
        if (userId == null) {
            return new ChatResponse(
                    "Please log in under **Passenger Login** first so I can open your e-ticket with QR code.",
                    MODE_LOCAL,
                    null
            );
        }

        List<Booking> bookings = bookingRepository.findByUserId(userId);
        if (bookings.isEmpty()) {
            return new ChatResponse("You don't have any bookings yet to generate a ticket for.", MODE_LOCAL, null);
        }

        Booking target = null;
        if (bookingId != null) {
            target = bookings.stream().filter(b -> bookingId.equals(b.getBookingId())).findFirst().orElse(null);
            if (target == null) {
                return new ChatResponse("Booking #" + bookingId + " was not found under your account.", MODE_LOCAL, null);
            }
        } else {
            target = bookings.get(bookings.size() - 1);
        }

        return new ChatResponse(
                "Click **View Ticket #" + target.getBookingId() + "** below to open your electronic reservation ticket with QR code, Print, and PDF download.",
                MODE_LOCAL,
                new ChatAction("VIEW_TICKET", null, null, null, null, target.getBookingId(), "View Ticket #" + target.getBookingId())
        );
    }

    private ChatResponse handleCancelIntent(Integer bookingId, Integer userId) {
        if (userId == null) {
            return new ChatResponse(
                    "To cancel a booking, please log in under **Passenger Login** first, then tell me the booking ID (for example: \"Cancel booking #1\").",
                    MODE_LOCAL,
                    null
            );
        }

        if (bookingId == null) {
            List<Booking> confirmed = bookingRepository.findByUserId(userId).stream()
                    .filter(b -> "CONFIRMED".equalsIgnoreCase(b.getBookingStatus()))
                    .toList();
            if (confirmed.isEmpty()) {
                return new ChatResponse("You have no CONFIRMED bookings available to cancel.", MODE_LOCAL, null);
            }
            if (confirmed.size() == 1) {
                Booking only = confirmed.get(0);
                return new ChatResponse(
                        String.format("Do you want to cancel Booking **#%d** (%s → %s, ₹%.0f)? Cancelling will restore %d seat(s) to the train.",
                                only.getBookingId(), only.getSource(), only.getDestination(),
                                only.getTotalAmount() != null ? only.getTotalAmount() : 0.0,
                                only.getNumberOfSeats()),
                        MODE_LOCAL,
                        new ChatAction("CANCEL_BOOKING", null, null, null, null, only.getBookingId(), "Cancel Booking #" + only.getBookingId())
                );
            }
            StringBuilder sb = new StringBuilder("Which booking would you like to cancel? Tell me the ID:\n");
            for (Booking b : confirmed) {
                sb.append(String.format("• **#%d**: %s → %s (%s, %d seat(s))%n",
                        b.getBookingId(), b.getSource(), b.getDestination(), b.getSeatClass(), b.getNumberOfSeats()));
            }
            return new ChatResponse(sb.toString().trim(), MODE_LOCAL, null);
        }

        Optional<Booking> match = bookingRepository.findByUserId(userId).stream()
                .filter(b -> bookingId.equals(b.getBookingId()))
                .findFirst();
        if (match.isEmpty()) {
            return new ChatResponse("Booking #" + bookingId + " was not found under your account.", MODE_LOCAL, null);
        }
        Booking b = match.get();
        if ("CANCELLED".equalsIgnoreCase(b.getBookingStatus())) {
            return new ChatResponse("Booking #" + bookingId + " is already cancelled.", MODE_LOCAL, null);
        }
        return new ChatResponse(
                String.format("Click below to confirm cancelling Booking **#%d** (%s → %s). Your %d seat(s) will be restored.",
                        b.getBookingId(), b.getSource(), b.getDestination(), b.getNumberOfSeats()),
                MODE_LOCAL,
                new ChatAction("CANCEL_BOOKING", null, null, null, null, b.getBookingId(), "Cancel Booking #" + b.getBookingId())
        );
    }

    private ChatAction sanitizeAction(ChatAction action, Integer userId) {
        if (action == null || action.getType() == null || "NONE".equalsIgnoreCase(action.getType())) {
            return null;
        }
        String type = action.getType().trim().toUpperCase(Locale.ROOT);
        action.setType(type);

        switch (type) {
            case "PREFILL_BOOKING": {
                if (action.getTrainId() == null || !trainRepository.existsById(action.getTrainId())) {
                    return null;
                }
                if (action.getSeatClass() != null) {
                    String normalized = normalizeSeatClass(action.getSeatClass());
                    action.setSeatClass(normalized);
                }
                if (action.getNumberOfSeats() != null && action.getNumberOfSeats() <= 0) {
                    action.setNumberOfSeats(1);
                }
                if (action.getLabel() == null || action.getLabel().isBlank()) {
                    action.setLabel("Fill Booking Form");
                }
                return action;
            }
            case "VIEW_TICKET":
            case "CANCEL_BOOKING": {
                if (userId == null || action.getBookingId() == null) {
                    return null;
                }
                Optional<Booking> booking = bookingRepository.findById(action.getBookingId());
                if (booking.isEmpty() || !userId.equals(booking.get().getUserId())) {
                    return null;
                }
                if ("CANCEL_BOOKING".equals(type) && "CANCELLED".equalsIgnoreCase(booking.get().getBookingStatus())) {
                    return null;
                }
                if (action.getLabel() == null || action.getLabel().isBlank()) {
                    action.setLabel(("VIEW_TICKET".equals(type) ? "View Ticket #" : "Cancel Booking #") + action.getBookingId());
                }
                return action;
            }
            case "SHOW_BOOKINGS": {
                if (userId == null) {
                    return null;
                }
                if (action.getLabel() == null || action.getLabel().isBlank()) {
                    action.setLabel("Go to My Bookings");
                }
                return action;
            }
            default:
                return null;
        }
    }

    private List<Train> filterTrainsByText(String lower, List<Train> trains) {
        List<Train> matches = new ArrayList<>();
        for (Train t : trains) {
            String src = safeLower(t.getSource());
            String dst = safeLower(t.getDestination());
            String name = safeLower(t.getTrainName());
            String num = safeLower(t.getTrainNumber());
            boolean mentionsSrc = !src.isBlank() && lower.contains(src);
            boolean mentionsDst = !dst.isBlank() && lower.contains(dst);
            boolean mentionsTrain = (!name.isBlank() && lower.contains(name)) || (!num.isBlank() && lower.contains(num));

            if (mentionsTrain || (mentionsSrc && mentionsDst)) {
                matches.add(t);
            }
        }
        if (!matches.isEmpty()) {
            return matches;
        }
        for (Train t : trains) {
            String src = safeLower(t.getSource());
            String dst = safeLower(t.getDestination());
            if ((!src.isBlank() && lower.contains(src)) || (!dst.isBlank() && lower.contains(dst))) {
                matches.add(t);
            }
        }
        return matches;
    }

    private Train findBestMatchingTrain(String lower, List<Train> trains) {
        List<Train> matches = filterTrainsByText(lower, trains);
        return matches.isEmpty() ? null : matches.get(0);
    }

    private Integer extractBookingId(String text) {
        Matcher m = BOOKING_ID_PATTERN.matcher(text);
        if (m.find()) {
            try {
                return Integer.parseInt(m.group(1));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private Integer extractSeatCount(String lower) {
        Matcher m = SEAT_COUNT_PATTERN.matcher(lower);
        if (m.find()) {
            try {
                int count = Integer.parseInt(m.group(1));
                return count > 0 ? count : null;
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private String extractSeatClass(String lower) {
        if (lower.contains("sleeper")) {
            return "Sleeper";
        }
        if (lower.contains("general")) {
            return "General";
        }
        if (lower.matches(".*\\bac\\b.*")) {
            return "AC";
        }
        return null;
    }

    private String normalizeSeatClass(String raw) {
        String trimmed = raw.trim();
        if ("AC".equalsIgnoreCase(trimmed)) {
            return "AC";
        }
        if ("Sleeper".equalsIgnoreCase(trimmed)) {
            return "Sleeper";
        }
        if ("General".equalsIgnoreCase(trimmed)) {
            return "General";
        }
        return null;
    }

    private String extractJourneyDate(String lower) {
        if (lower.contains("tomorrow")) {
            return LocalDate.now().plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE);
        }
        if (lower.contains("today")) {
            return LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
        }
        Matcher m = ISO_DATE_PATTERN.matcher(lower);
        if (m.find()) {
            return m.group(1);
        }
        return null;
    }

    private int farePerSeat(String seatClass) {
        return switch (seatClass) {
            case "AC" -> 1250;
            case "Sleeper" -> 750;
            case "General" -> 400;
            default -> 0;
        };
    }

    private int safeAvailableSeats(Train train) {
        if (train.getAvailableSeats() != null) {
            return train.getAvailableSeats();
        }
        return train.getTotalSeats() != null ? train.getTotalSeats() : 0;
    }

    private String resolveTrainName(Integer trainId, List<Train> trains) {
        for (Train t : trains) {
            if (trainId != null && trainId.equals(t.getTrainId())) {
                return t.getTrainNumber() + " - " + t.getTrainName();
            }
        }
        return "Train #" + trainId;
    }

    private boolean isGreeting(String lower) {
        return lower.matches("^(hi|hello|hey|hii|hola|good morning|good afternoon|good evening|help|start)[!.?\\s]*$");
    }

    private String safeLower(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }

    private static class GeminiPayload {
        private String reply;
        private ChatAction action;

        public String getReply() {
            return reply;
        }

        public void setReply(String reply) {
            this.reply = reply;
        }

        public ChatAction getAction() {
            return action;
        }

        public void setAction(ChatAction action) {
            this.action = action;
        }
    }
}
