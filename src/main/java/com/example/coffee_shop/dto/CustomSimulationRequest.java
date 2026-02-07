package com.example.coffee_shop.dto;

import lombok.Data;
import java.util.List;

@Data
public class CustomSimulationRequest {
    private String startTime; // "HH:mm"
    private String endTime; // "HH:mm"
    private List<OrderRequestItem> orders;

    @Data
    public static class OrderRequestItem {
        private String coffeeName;
        private int count;
    }
}
