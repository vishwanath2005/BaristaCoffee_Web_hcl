package com.example.coffee_shop.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SimulationOrderRow {
    private double arrivalMinutes;
    private String drinkType;
    private String customerType;
    private String loyaltyType;
    private double waitMinutes;
    private String assignedBarista;
    private String status;
}
