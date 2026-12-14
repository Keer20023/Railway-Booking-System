package com.railway.booking.dto;

import java.time.LocalDateTime;

public class TicketResponse {

    private Integer bookingId;

    private String passengerName;
    private String passengerEmail;

    private String trainNumber;
    private String trainName;

    private String source;
    private String destination;

    private LocalDateTime journeyDate;

    private String seatClass;
    private Integer numberOfSeats;

    private Double totalAmount;
    private String bookingStatus;

    // Constructor
    public TicketResponse(
            Integer bookingId,
            String passengerName,
            String passengerEmail,
            String trainNumber,
            String trainName,
            String source,
            String destination,
            LocalDateTime journeyDate,
            String seatClass,
            Integer numberOfSeats,
            Double totalAmount,
            String bookingStatus) {

        this.bookingId = bookingId;
        this.passengerName = passengerName;
        this.passengerEmail = passengerEmail;
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.source = source;
        this.destination = destination;
        this.journeyDate = journeyDate;
        this.seatClass = seatClass;
        this.numberOfSeats = numberOfSeats;
        this.totalAmount = totalAmount;
        this.bookingStatus = bookingStatus;
    }

    // Getters
    public Integer getBookingId() {
        return bookingId;
    }

    public String getPassengerName() {
        return passengerName;
    }

    public String getPassengerEmail() {
        return passengerEmail;
    }

    public String getTrainNumber() {
        return trainNumber;
    }

    public String getTrainName() {
        return trainName;
    }

    public String getSource() {
        return source;
    }

    public String getDestination() {
        return destination;
    }

    public LocalDateTime getJourneyDate() {
        return journeyDate;
    }

    public String getSeatClass() {
        return seatClass;
    }

    public Integer getNumberOfSeats() {
        return numberOfSeats;
    }

    public Double getTotalAmount() {
        return totalAmount;
    }

    public String getBookingStatus() {
        return bookingStatus;
    }
}