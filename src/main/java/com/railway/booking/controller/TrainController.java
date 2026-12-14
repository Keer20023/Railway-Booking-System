package com.railway.booking.controller;

import com.railway.booking.entity.Train;
import com.railway.booking.service.TrainService;

import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/trains")
@CrossOrigin(origins = "*")
public class TrainController {

    private final TrainService trainService;

    // Constructor
    public TrainController(TrainService trainService) {
        this.trainService = trainService;
    }

    // Add Train
    @PostMapping
    public Train addTrain(@Valid @RequestBody Train train) {
        return trainService.addTrain(train);
    }

    // Get All Trains
    @GetMapping
    public List<Train> getAllTrains() {
        return trainService.getAllTrains();
    }

    // Get Train By ID
    @GetMapping("/{id}")
    public Train getTrainById(@PathVariable Integer id) {
        return trainService.getTrainById(id);
    }

    // Delete Train
    @DeleteMapping("/{id}")
    public void deleteTrain(@PathVariable Integer id) {
        trainService.deleteTrain(id);
    }
        // Update Train
    @PutMapping("/{id}")
    public Train updateTrain(@PathVariable Integer id,  @Valid @RequestBody Train train) {
        return trainService.updateTrain(id, train);
    }
}