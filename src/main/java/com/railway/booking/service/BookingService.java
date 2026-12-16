
package com.railway.booking.service;

import com.railway.booking.entity.Train;
import com.railway.booking.entity.Booking;
import com.railway.booking.repository.BookingRepository;
import com.railway.booking.repository.UserRepository;
import com.railway.booking.repository.TrainRepository;
import com.railway.booking.dto.TicketResponse;
import com.railway.booking.entity.User;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;


@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final TrainRepository trainRepository;

    // Constructor
    public BookingService(
        BookingRepository bookingRepository,
        UserRepository userRepository,
        TrainRepository trainRepository) {

        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.trainRepository = trainRepository;
    }

    // Add Booking
    @Transactional
    public Booking addBooking(Booking booking) {

        // Validate User ID
        if (booking.getUserId() == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "User ID is required");
        }

        if (!userRepository.existsById(booking.getUserId())) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, "User ID does not exist");
        }

        // Validate Train ID
        if (booking.getTrainId() == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Train ID is required");
        }

        // Validate journey details
        if (booking.getSource() == null || booking.getSource().isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Source is required");
        }

        if (booking.getDestination() == null ||
            booking.getDestination().isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Destination is required");
        }

        if (booking.getJourneyDate() == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Journey date is required");
        }

        // Validate journey date
        if (booking.getJourneyDate().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
               "Journey date cannot be in the past"
           );
        }

        if (booking.getSeatClass() == null ||
            booking.getSeatClass().isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Seat class is required");
        }

        // Validate seat class
       String seatClass = booking.getSeatClass().trim();

        if (seatClass.equalsIgnoreCase("AC")) {
            seatClass = "AC";
        } else if (seatClass.equalsIgnoreCase("Sleeper")) {
            seatClass = "Sleeper";
        } else if (seatClass.equalsIgnoreCase("General")) {
            seatClass = "General";
        } else {
            throw new ResponseStatusException(
              HttpStatus.BAD_REQUEST,
             "Invalid seat class. Allowed classes: AC, Sleeper, General");
        }

        booking.setSeatClass(seatClass);

               // Get Train details
        Train train = trainRepository.findById(booking.getTrainId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Train ID does not exist"));

        // Validate booking route with train route
        if (!train.getSource().equalsIgnoreCase(booking.getSource()) ||
            !train.getDestination().equalsIgnoreCase(booking.getDestination())) {

             throw new ResponseStatusException(
             HttpStatus.BAD_REQUEST,
               "Booking route does not match train route"
              );
        }

        // Prevent duplicate confirmed bookings
        if (bookingRepository
           .existsByUserIdAndTrainIdAndJourneyDateAndBookingStatus(
                booking.getUserId(),
                booking.getTrainId(),
                booking.getJourneyDate(),
                "CONFIRMED")) {

            throw new ResponseStatusException(
              HttpStatus.BAD_REQUEST,
             "You have already booked this train for this journey"
            );
        }
        // Initialize available seats
        if (train.getAvailableSeats() == null) {
            train.setAvailableSeats(train.getTotalSeats());
        }

        // Validate number of seats
        if (booking.getNumberOfSeats() == null ||
            booking.getNumberOfSeats() <= 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Number of seats must be greater than zero");
        }

        // Calculate ticket fare automatically
        double farePerSeat;

        switch (booking.getSeatClass().trim()) {
            case "AC":
               farePerSeat = 1250;
                  break;

            case "Sleeper":
               farePerSeat = 750;
                  break;

            case "General":
               farePerSeat = 400;
                 break;

        default:
             throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid seat class");
    }

    double totalFare = farePerSeat * booking.getNumberOfSeats();

    booking.setTotalAmount(totalFare);
         
        // Check seat availability
        if (booking.getNumberOfSeats() > train.getAvailableSeats()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Not enough seats available");
        }

        // Reduce available seats
        train.setAvailableSeats(
            train.getAvailableSeats() - booking.getNumberOfSeats());

        trainRepository.save(train);

        return bookingRepository.save(booking);
    }

    // Delete Booking
    @Transactional
    public void deleteBooking(Integer bookingId) {

        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Booking ID does not exist"));

        if (!"CANCELLED".equalsIgnoreCase(booking.getBookingStatus())) {

            Train train = trainRepository.findById(booking.getTrainId())
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Train ID does not exist"));
            if (train.getAvailableSeats() == null) {
                train.setAvailableSeats(train.getTotalSeats());
            }

            int restoredSeats =
                train.getAvailableSeats() + booking.getNumberOfSeats();

            if (restoredSeats > train.getTotalSeats()) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Restored seats exceed total train capacity");
            }

            train.setAvailableSeats(restoredSeats);
            trainRepository.save(train);
        }

        bookingRepository.deleteById(bookingId);
    }

    // Update Booking
    @Transactional
    public Booking updateBooking(
        Integer bookingId, Booking updatedBooking) {

        Booking existingBooking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Booking ID does not exist"));

        if ("CANCELLED".equalsIgnoreCase(existingBooking.getBookingStatus())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Cancelled booking cannot be updated");
        }

        // Validate User ID
        if (updatedBooking.getUserId() == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "User ID is required");
        }

        if (!userRepository.existsById(updatedBooking.getUserId())) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, "User ID does not exist");
        }

        // Prevent changing Train ID
        if (updatedBooking.getTrainId() == null ||
            !existingBooking.getTrainId().equals(updatedBooking.getTrainId())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Changing train is not supported");
        }

        // Validate journey details
        if (updatedBooking.getSource() == null ||
            updatedBooking.getSource().isBlank() ||
            updatedBooking.getDestination() == null ||
            updatedBooking.getDestination().isBlank() ||
            updatedBooking.getJourneyDate() == null ||
            updatedBooking.getSeatClass() == null ||
            updatedBooking.getSeatClass().isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Source, destination, journey date and seat class are required");
        }
                // Validate journey date
        if (updatedBooking.getJourneyDate().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(
              HttpStatus.BAD_REQUEST,
             "Journey date cannot be in the past"
            );
        }

        if (updatedBooking.getNumberOfSeats() == null ||
            updatedBooking.getNumberOfSeats() <= 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Number of seats must be greater than zero");
        }

        Train train = trainRepository.findById(existingBooking.getTrainId())
       .orElseThrow(() -> new ResponseStatusException(
        HttpStatus.NOT_FOUND, "Train ID does not exist")); 
        
        if (!train.getSource().equalsIgnoreCase(updatedBooking.getSource()) ||
        !train.getDestination().equalsIgnoreCase(updatedBooking.getDestination())) {

           throw new ResponseStatusException(
              HttpStatus.BAD_REQUEST,
              "Booking route does not match train route"
            );
        }

        if (bookingRepository
           .existsByUserIdAndTrainIdAndJourneyDateAndBookingStatusAndBookingIdNot(
            updatedBooking.getUserId(),
            updatedBooking.getTrainId(),
            updatedBooking.getJourneyDate(),
            "CONFIRMED",
            bookingId)) {

           throw new ResponseStatusException(
             HttpStatus.BAD_REQUEST,
            "You have already booked this train for this journey"
         );
        }

       String seatClass = updatedBooking.getSeatClass().trim();

        if (seatClass.equalsIgnoreCase("AC")) {
            seatClass = "AC";
        } else if (seatClass.equalsIgnoreCase("Sleeper")) {
             seatClass = "Sleeper";
        } else if (seatClass.equalsIgnoreCase("General")) {
             seatClass = "General";
        } else {
            throw new ResponseStatusException(
              HttpStatus.BAD_REQUEST,
             "Invalid seat class. Allowed classes: AC, Sleeper, General");
        }

        updatedBooking.setSeatClass(seatClass);

        double farePerSeat;

        switch (seatClass) {
            case "AC":
               farePerSeat = 1250;
                break;

            case "Sleeper":
               farePerSeat = 750;
                break;

            case "General":
               farePerSeat = 400;
                break;

            default:
                throw new ResponseStatusException(
                  HttpStatus.BAD_REQUEST,
                 "Invalid seat class. Allowed classes: AC, Sleeper, General"
               );
            }
       
              if (train.getAvailableSeats() == null) {
                  train.setAvailableSeats(train.getTotalSeats());
            }

       int seatDifference =
         updatedBooking.getNumberOfSeats() -
         existingBooking.getNumberOfSeats();

       int updatedAvailableSeats =
          train.getAvailableSeats() - seatDifference;

        if (updatedAvailableSeats < 0) {
          throw new ResponseStatusException(
           HttpStatus.BAD_REQUEST, "Not enough seats available");
        }

        if (updatedAvailableSeats > train.getTotalSeats()) {
           throw new ResponseStatusException(
             HttpStatus.BAD_REQUEST,
            "Updated seats exceed total train capacity");
        }

        train.setAvailableSeats(updatedAvailableSeats);

        trainRepository.save(train);

        existingBooking.setUserId(updatedBooking.getUserId());
        existingBooking.setNumberOfSeats(updatedBooking.getNumberOfSeats());
        existingBooking.setSource(updatedBooking.getSource());
        existingBooking.setDestination(updatedBooking.getDestination());
        existingBooking.setJourneyDate(updatedBooking.getJourneyDate());
        existingBooking.setSeatClass(updatedBooking.getSeatClass());
    

        double totalFare = farePerSeat * updatedBooking.getNumberOfSeats();

            existingBooking.setTotalAmount(totalFare);
            return bookingRepository.save(existingBooking);
    }

    // Get All Bookings
    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    // Get Bookings By Passenger ID
    public List<Booking> getBookingsByUserId(Integer userId) {
        return bookingRepository.findByUserId(userId);
    }

    // Get Booking By ID
    public Booking getBookingById(Integer bookingId) {
        return bookingRepository.findById(bookingId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Booking ID does not exist"));
                
    }

   // Cancel Booking
@Transactional
public Booking cancelBooking(Integer bookingId, Integer userId) {

    Booking booking = bookingRepository.findById(bookingId)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Booking ID does not exist"));

    // Verify booking belongs to the logged-in passenger
    if (userId == null || !booking.getUserId().equals(userId)) {
        throw new ResponseStatusException(
           HttpStatus.FORBIDDEN,
           "You are not authorized to cancel this booking"
        );
    }

    if ("CANCELLED".equalsIgnoreCase(booking.getBookingStatus())) {
        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST, "Booking is already cancelled");
    }

    Train train = trainRepository.findById(booking.getTrainId())
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Train ID does not exist"));

    if (train.getAvailableSeats() == null) {
        train.setAvailableSeats(train.getTotalSeats());
    }

    int restoredSeats =
        train.getAvailableSeats() + booking.getNumberOfSeats();

    if (restoredSeats > train.getTotalSeats()) {
        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Restored seats exceed total train capacity");
    }

    train.setAvailableSeats(restoredSeats);
    trainRepository.save(train);

    booking.setBookingStatus("CANCELLED");

    return bookingRepository.save(booking);
}
// Get complete ticket details
public TicketResponse getTicketById(Integer bookingId) {

    // Find booking
    Booking booking = bookingRepository.findById(bookingId)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Booking not found"));

    // Find passenger
    User user = userRepository.findById(booking.getUserId())
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Passenger not found"));

    // Find train
    Train train = trainRepository.findById(booking.getTrainId())
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Train not found"));

    // Create ticket response
    return new TicketResponse(
        booking.getBookingId(),
        user.getName(),
        user.getEmail(),
        train.getTrainNumber(),
        train.getTrainName(),
        booking.getSource(),
        booking.getDestination(),
        booking.getJourneyDate(),
        booking.getSeatClass(),
        booking.getNumberOfSeats(),
        booking.getTotalAmount(),
        booking.getBookingStatus()
    );
}
}