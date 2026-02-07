package com.example.coffee_shop.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SimulationBaristaStats {
    private double b1AvgWaitMinutes;
    private double b2AvgWaitMinutes;
    private double b3AvgWaitMinutes;
}
