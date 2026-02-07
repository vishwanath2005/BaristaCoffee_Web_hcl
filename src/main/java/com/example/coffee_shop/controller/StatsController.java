package com.example.coffee_shop.controller;

import com.example.coffee_shop.model.SimulationStats;
import com.example.coffee_shop.service.SimulationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final SimulationService simulationService;

    @GetMapping
    public List<SimulationStats> getStats() {
        return simulationService.getStats();
    }
}
