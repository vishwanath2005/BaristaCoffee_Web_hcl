package com.example.coffee_shop.controller;

import com.example.coffee_shop.dto.CustomSimulationRequest;
import com.example.coffee_shop.dto.CustomSimulationResult;
import com.example.coffee_shop.service.SimulationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SimulationController {

    private final SimulationService simulationService;

    // getStats is handled by StatsController

    @PostMapping("/simulate")
    public ResponseEntity<CustomSimulationResult> runCustomSimulation(@RequestBody CustomSimulationRequest request) {
        return ResponseEntity.ok(simulationService.runCustomSimulation(request));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleInvalidSimulation(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(ex.getMessage());
    }
}
