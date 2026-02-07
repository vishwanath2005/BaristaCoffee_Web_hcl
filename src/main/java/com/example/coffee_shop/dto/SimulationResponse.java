package com.example.coffee_shop.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class SimulationResponse {
    private SimulationSummary summary;
    private SimulationBaristaStats baristas;
    private List<SimulationSlotStats> slots;
    private List<SimulationOrderRow> orders;
}
