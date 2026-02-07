package com.example.coffee_shop.dto;

import com.example.coffee_shop.model.SimulationStats;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class CustomSimulationResult extends SimulationStats {
    private List<SimulatedOrderLog> orderTimeline;

    public CustomSimulationResult(SimulationStats stats, List<SimulatedOrderLog> orderTimeline) {
        super(stats.getTestCaseId(), stats.getTimeWindow(), stats.getTotalOrders(),
                stats.getAverageWaitingTimeMinutes(), stats.getMaxWaitingTimeMinutes(),
                stats.getEmergencyBoostCount(), stats.getBaristaLoadMinutes(),
                stats.getBaristaOrderCount(), stats.getCoffeeTypeCount(),
                stats.getBaristaCoffeeBreakdown(), stats.getSlots());
        this.orderTimeline = orderTimeline;
    }

    @Data
    public static class SimulatedOrderLog {
        private Long orderId;
        private String coffeeName;
        private String arrivalTime;
        private String assignedBarista;
        private String startTime;
        private String endTime;
        private double waitTimeMinutes;
        private boolean emergencyBoost;

        public SimulatedOrderLog(Long orderId, String coffeeName, String arrivalTime,
                String assignedBarista, String startTime, String endTime,
                double waitTimeMinutes, boolean emergencyBoost) {
            this.orderId = orderId;
            this.coffeeName = coffeeName;
            this.arrivalTime = arrivalTime;
            this.assignedBarista = assignedBarista;
            this.startTime = startTime;
            this.endTime = endTime;
            this.waitTimeMinutes = waitTimeMinutes;
            this.emergencyBoost = emergencyBoost;
        }
    }
}
