package com.example.coffee_shop.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SimulationSlotStats {
    private String timeSlot;
    private int arrived;
    private int completed;
    private double avgWaitMinutes;
    private double maxWaitMinutes;
    private double timeoutRatePercent;
    private int fairnessViolations;
    private double utilizationPercent;
}
