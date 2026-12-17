package com.railway.booking.dto;

public class ChatAction {

    private String type;
    private Integer trainId;
    private String seatClass;
    private Integer numberOfSeats;
    private String journeyDate;
    private Integer bookingId;
    private String label;

    public ChatAction() {
    }

    public ChatAction(
            String type,
            Integer trainId,
            String seatClass,
            Integer numberOfSeats,
            String journeyDate,
            Integer bookingId,
            String label) {
        this.type = type;
        this.trainId = trainId;
        this.seatClass = seatClass;
        this.numberOfSeats = numberOfSeats;
        this.journeyDate = journeyDate;
        this.bookingId = bookingId;
        this.label = label;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Integer getTrainId() {
        return trainId;
    }

    public void setTrainId(Integer trainId) {
        this.trainId = trainId;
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

    public String getJourneyDate() {
        return journeyDate;
    }

    public void setJourneyDate(String journeyDate) {
        this.journeyDate = journeyDate;
    }

    public Integer getBookingId() {
        return bookingId;
    }

    public void setBookingId(Integer bookingId) {
        this.bookingId = bookingId;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }
}
