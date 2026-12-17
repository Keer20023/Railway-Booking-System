package com.railway.booking.service;

import com.railway.booking.dto.ChatRequest;
import com.railway.booking.dto.ChatResponse;
import com.railway.booking.entity.Booking;
import com.railway.booking.entity.Train;
import com.railway.booking.repository.BookingRepository;
import com.railway.booking.repository.TrainRepository;
import com.railway.booking.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private TrainRepository trainRepository;

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private UserRepository userRepository;

    private ChatService chatService;

    @BeforeEach
    void setUp() {
        chatService = new ChatService(
                trainRepository,
                bookingRepository,
                userRepository,
                new ObjectMapper()
        );
    }

    @Test
    void searchesMatchingTrainsAndReturnsPrefillActionWhenSingleMatch() {
        Train train = new Train(1, "12301", "Rajdhani Express", "Delhi", "Mumbai", "16:30", "08:15", 100);
        train.setAvailableSeats(42);
        when(trainRepository.findAll()).thenReturn(List.of(train));
        when(trainRepository.existsById(1)).thenReturn(true);

        ChatRequest request = new ChatRequest();
        request.setMessage("Trains from Delhi to Mumbai");

        ChatResponse response = chatService.chat(request);

        assertEquals("LOCAL_ASSISTANT", response.getMode());
        assertTrue(response.getReply().contains("Rajdhani Express"));
        assertTrue(response.getReply().contains("42/100"));
        assertNotNull(response.getAction());
        assertEquals("PREFILL_BOOKING", response.getAction().getType());
        assertEquals(1, response.getAction().getTrainId());
    }

    @Test
    void calculatesTicketFareForRequestedClassAndSeats() {
        when(trainRepository.findAll()).thenReturn(List.of());

        ChatRequest request = new ChatRequest();
        request.setMessage("How much do 2 AC tickets cost?");

        ChatResponse response = chatService.chat(request);

        assertTrue(response.getReply().contains("2500"));
        assertNull(response.getAction());
    }

    @Test
    void requiresLoginBeforeAccessingPersonalBookings() {
        when(trainRepository.findAll()).thenReturn(List.of());

        ChatRequest request = new ChatRequest();
        request.setMessage("Show my bookings");

        ChatResponse response = chatService.chat(request);

        assertTrue(response.getReply().toLowerCase().contains("log in"));
        assertNull(response.getAction());
    }

    @Test
    void returnsCancelActionForLoggedInUserBooking() {
        Train train = new Train(1, "12301", "Rajdhani Express", "Delhi", "Mumbai", "16:30", "08:15", 100);
        Booking booking = new Booking(
                10, 5, 1, "Delhi", "Mumbai",
                LocalDateTime.now().plusDays(2), "AC", 2, 2500.0, "CONFIRMED", LocalDateTime.now()
        );
        when(trainRepository.findAll()).thenReturn(List.of(train));
        when(bookingRepository.findByUserId(5)).thenReturn(List.of(booking));
        when(bookingRepository.findById(10)).thenReturn(Optional.of(booking));

        ChatRequest request = new ChatRequest();
        request.setUserId(5);
        request.setMessage("Cancel booking #10");

        ChatResponse response = chatService.chat(request);

        assertNotNull(response.getAction());
        assertEquals("CANCEL_BOOKING", response.getAction().getType());
        assertEquals(10, response.getAction().getBookingId());
    }
}
