package com.railway.booking.repository;

import com.railway.booking.entity.Booking;

import java.util.List;
import java.time.LocalDateTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Integer> {

    @Query("SELECT COALESCE(SUM(b.numberOfSeats), 0) FROM Booking b WHERE b.trainId = :trainId AND b.bookingStatus = 'CONFIRMED'")
    Integer countConfirmedSeatsByTrainId(@Param("trainId") Integer trainId);

    boolean existsByUserIdAndTrainIdAndJourneyDateAndBookingStatus(
            Integer userId,
            Integer trainId,
            LocalDateTime journeyDate,
            String bookingStatus
    );

    boolean existsByUserIdAndTrainIdAndJourneyDateAndBookingStatusAndBookingIdNot(
            Integer userId,
            Integer trainId,
            LocalDateTime journeyDate,
            String bookingStatus,
            Integer bookingId
    );

    boolean existsByTrainId(Integer trainId);

    boolean existsByUserId(Integer userId);

    List<Booking> findByUserId(Integer userId);
}