package com.railway.booking.service;

import com.railway.booking.entity.Train;
import com.railway.booking.repository.TrainRepository;
import com.railway.booking.repository.BookingRepository;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class TrainService {

    private final TrainRepository trainRepository;
    private final BookingRepository bookingRepository;

    // Constructor
    public TrainService(
            TrainRepository trainRepository,
            BookingRepository bookingRepository) {

        this.trainRepository = trainRepository;
        this.bookingRepository = bookingRepository;
    }

    // Add Train
    public Train addTrain(Train train) {
        train.setAvailableSeats(train.getTotalSeats());
        return trainRepository.save(train);
    }

    // Get All Trains
    public List<Train> getAllTrains() {
        return trainRepository.findAll();
    }

    // Get Train By ID
    public Train getTrainById(Integer trainId) {
        return trainRepository.findById(trainId)
          .orElseThrow(() -> new ResponseStatusException(
              HttpStatus.NOT_FOUND,
             "Train ID does not exist"
     ));
    }

    // Delete Train
    public void deleteTrain(Integer trainId) {

        Train existingTrain = trainRepository.findById(trainId)
           .orElseThrow(() -> new ResponseStatusException(
              HttpStatus.NOT_FOUND,
             "Train ID does not exist"
           ));
        if (bookingRepository.existsByTrainId(trainId)) {
           throw new ResponseStatusException(
              HttpStatus.BAD_REQUEST,
             "Cannot delete a train that has bookings");
       }
        trainRepository.delete(existingTrain);
    }

   
    // Update Train
    public Train updateTrain(Integer trainId, Train updatedTrain) {

        Train existingTrain = trainRepository.findById(trainId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Train ID does not exist"
            ));

        // Calculate confirmed booked seats from database
        Integer bookedSeats =
            bookingRepository.countConfirmedSeatsByTrainId(trainId);

        // Validate new total seats
        if (updatedTrain.getTotalSeats() < bookedSeats) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Total seats cannot be less than already booked seats"
            );
        }

        existingTrain.setTrainNumber(updatedTrain.getTrainNumber());
        existingTrain.setTrainName(updatedTrain.getTrainName());
        existingTrain.setSource(updatedTrain.getSource());
        existingTrain.setDestination(updatedTrain.getDestination());
        existingTrain.setDepartureTime(updatedTrain.getDepartureTime());
        existingTrain.setArrivalTime(updatedTrain.getArrivalTime());

        // Update seat counts
        existingTrain.setTotalSeats(updatedTrain.getTotalSeats());

        existingTrain.setAvailableSeats(
            updatedTrain.getTotalSeats() - bookedSeats
        );

        return trainRepository.save(existingTrain);
    }
}