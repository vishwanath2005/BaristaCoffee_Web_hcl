package com.example.coffee_shop.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SimulationSummary {
    private int totalOrders;
    private double avgWaitMinutes;
    private double maxWaitMinutes;
    private double timeoutRatePercent;
    private int fairnessViolations;
    private int complaints;
    private double utilizationPercent;
}
