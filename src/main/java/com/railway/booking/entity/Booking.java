package com.railway.booking.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.PrePersist;

import java.time.LocalDateTime;

@Entity
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer bookingId;

    private Integer userId;
    private Integer trainId;

    private String source;
    private String destination;

    private LocalDateTime journeyDate;

    private String seatClass;
    private Integer numberOfSeats;
    private Double totalAmount;

    private String bookingStatus;

    private LocalDateTime bookedAt;

        // Default constructor
    public Booking() {
    }

    // Parameterized constructor
    public Booking(Integer bookingId, Integer userId, Integer trainId,
                   String source, String destination,
                   LocalDateTime journeyDate, String seatClass,
                   Integer numberOfSeats, Double totalAmount,
                   String bookingStatus, LocalDateTime bookedAt) {

        this.bookingId = bookingId;
        this.userId = userId;
        this.trainId = trainId;
        this.source = source;
        this.destination = destination;
        this.journeyDate = journeyDate;
        this.seatClass = seatClass;
        this.numberOfSeats = numberOfSeats;
        this.totalAmount = totalAmount;
        this.bookingStatus = bookingStatus;
        this.bookedAt = bookedAt;
    }

        public Integer getBookingId() {
        return bookingId;
    }

    public void setBookingId(Integer bookingId) {
        this.bookingId = bookingId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public Integer getTrainId() {
        return trainId;
    }

    public void setTrainId(Integer trainId) {
        this.trainId = trainId;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public LocalDateTime getJourneyDate() {
        return journeyDate;
    }

    public void setJourneyDate(LocalDateTime journeyDate) {
        this.journeyDate = journeyDate;
    }

    public String getSeatClass() {
        return seatClass;
    }

    public void setSeatClass(String seatClass) {
        this.seatClass = seatClass;
    }

    public Integer getNumberOfSeats() {
        return numberOfSeats;
    }

    public void setNumberOfSeats(Integer numberOfSeats) {
        this.numberOfSeats = numberOfSeats;
    }

    public Double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(Double totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getBookingStatus() {
        return bookingStatus;
    }

    public void setBookingStatus(String bookingStatus) {
        this.bookingStatus = bookingStatus;
    }

    public LocalDateTime getBookedAt() {
        return bookedAt;
    }

    public void setBookedAt(LocalDateTime bookedAt) {
        this.bookedAt = bookedAt;
    }

    // Automatically set booking date and time
    @PrePersist
    public void setBookingTime() {
       this.bookedAt = LocalDateTime.now();
    }

}