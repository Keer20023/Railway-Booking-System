package com.railway.booking.service;

import com.railway.booking.entity.Train;
import com.railway.booking.repository.TrainRepository;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TrainService {

    private final TrainRepository trainRepository;

    // Constructor
    public TrainService(TrainRepository trainRepository) {
        this.trainRepository = trainRepository;
    }

    // Add Train
    public Train addTrain(Train train) {
        return trainRepository.save(train);
    }

    // Get All Trains
    public List<Train> getAllTrains() {
        return trainRepository.findAll();
    }

    // Get Train By ID
    public Train getTrainById(Integer trainId) {
        return trainRepository.findById(trainId).orElse(null);
    }

    // Delete Train
    public void deleteTrain(Integer trainId) {
        trainRepository.deleteById(trainId);
    }
    // Update Train
    public Train updateTrain(Integer trainId, Train updatedTrain) {

           Train existingTrain = trainRepository.findById(trainId).orElse(null);

                if (existingTrain != null) {

                    existingTrain.setTrainNumber(updatedTrain.getTrainNumber());
                    existingTrain.setTrainName(updatedTrain.getTrainName());
                    existingTrain.setSource(updatedTrain.getSource());
                    existingTrain.setDestination(updatedTrain.getDestination());
                    existingTrain.setDepartureTime(updatedTrain.getDepartureTime());
                    existingTrain.setArrivalTime(updatedTrain.getArrivalTime());
                    existingTrain.setTotalSeats(updatedTrain.getTotalSeats());

                         return trainRepository.save(existingTrain);
                        }

            return null;
        }
}
