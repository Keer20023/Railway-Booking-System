package com.railway.booking.service;

import com.railway.booking.entity.Booking;
import com.railway.booking.repository.BookingRepository;
import com.railway.booking.repository.UserRepository;
import com.railway.booking.repository.TrainRepository;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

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
public Booking addBooking(Booking booking) {

    // Check whether User ID exists
    if (!userRepository.existsById(booking.getUserId())) {

        throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "User ID does not exist"
        );
    }

    // Check whether Train ID exists
    if (!trainRepository.existsById(booking.getTrainId())) {

        throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Train ID does not exist"
        );
    }

    // Save booking if both IDs exist
    return bookingRepository.save(booking);
    }

    // Get All Bookings
    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    // Get Booking By ID
    public Booking getBookingById(Integer bookingId) {
        return bookingRepository.findById(bookingId).orElse(null);
    }

    // Delete Booking
    public void deleteBooking(Integer bookingId) {
        bookingRepository.deleteById(bookingId);
    }
    // Update Booking
    public Booking updateBooking(Integer bookingId, Booking updatedBooking) {

        Booking existingBooking = bookingRepository.findById(bookingId).orElse(null);

             if (existingBooking != null) {

                 existingBooking.setUserId(updatedBooking.getUserId());
                 existingBooking.setTrainId(updatedBooking.getTrainId());
                 existingBooking.setSource(updatedBooking.getSource());
                 existingBooking.setDestination(updatedBooking.getDestination());
                 existingBooking.setJourneyDate(updatedBooking.getJourneyDate());
                 existingBooking.setSeatClass(updatedBooking.getSeatClass());
                 existingBooking.setNumberOfSeats(updatedBooking.getNumberOfSeats());
                 existingBooking.setTotalAmount(updatedBooking.getTotalAmount());
                 existingBooking.setBookingStatus(updatedBooking.getBookingStatus());

                      return bookingRepository.save(existingBooking);
                }

        return null;
    }
}