package com.example.coffee_shop.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SimulationStats {
    private int testCaseId;
    private String timeWindow; // e.g., "2:00 PM - 3:00 PM"
    private int totalOrders;
    private double averageWaitingTimeMinutes;
    private double maxWaitingTimeMinutes;
    private int emergencyBoostCount;
    private Map<String, Integer> baristaLoadMinutes; // Name -> Total Minutes
    private Map<String, Integer> baristaOrderCount; // Name -> Total Orders
    private Map<String, Integer> coffeeTypeCount; // Coffee Name -> Count
    private Map<String, Map<String, Integer>> baristaCoffeeBreakdown; // Barista -> Coffee -> Count
    private java.util.List<com.example.coffee_shop.dto.SimulationSlotStats> slots;
}
