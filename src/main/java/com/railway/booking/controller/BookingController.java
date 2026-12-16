package com.railway.booking.controller;

import com.railway.booking.entity.Booking;
import com.railway.booking.service.BookingService;
import com.railway.booking.dto.TicketResponse;

import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@CrossOrigin(origins = "*")
public class BookingController {

    private final BookingService bookingService;

    // Constructor
    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    // Add Booking
    @PostMapping
    public Booking addBooking(@Valid @RequestBody Booking booking) {
        return bookingService.addBooking(booking);
    }

    // Get All Bookings
    @GetMapping
    public List<Booking> getAllBookings() {
        return bookingService.getAllBookings();
    }


    // Get Bookings By Passenger ID
    @GetMapping("/user/{userId}")
    public List<Booking> getBookingsByUserId(
        @PathVariable Integer userId) {
        return bookingService.getBookingsByUserId(userId);
    }
 

    // Get Booking By ID
    @GetMapping("/{id}")
    public Booking getBookingById(@PathVariable Integer id) {
        return bookingService.getBookingById(id);
    }

    // Delete Booking
    @DeleteMapping("/{id}")
    public void deleteBooking(@PathVariable Integer id) {
        bookingService.deleteBooking(id);
    }

   // Cancel Booking
   @PutMapping("/cancel/{id}/{userId}")
   public Booking cancelBooking(
        @PathVariable Integer id,
        @PathVariable Integer userId) {

        return bookingService.cancelBooking(id, userId);
    }
    // Update Booking
    @PutMapping("/{id}")
    public Booking updateBooking(@PathVariable Integer id, @Valid @RequestBody Booking booking) {
        return bookingService.updateBooking(id, booking);
    }

    // Get Complete Ticket Details
    @GetMapping("/{id}/ticket")
    public TicketResponse getTicketById(@PathVariable Integer id) {
       return bookingService.getTicketById(id);
    }
}