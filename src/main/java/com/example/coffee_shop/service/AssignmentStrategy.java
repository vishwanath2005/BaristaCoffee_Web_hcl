package com.example.coffee_shop.service;

import com.example.coffee_shop.model.Barista;
import com.example.coffee_shop.model.Order;
import com.example.coffee_shop.model.OrderStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
public class AssignmentStrategy {

    /**
     * Assigns orders to baristas based on load balancing logic.
     * This method modifies the state of the passed Order and Barista objects
     * but does NOT save them to the database.
     */
    public void assignOrders(List<Order> sortedOrders, List<Barista> activeBaristas) {
        if (sortedOrders.isEmpty() || activeBaristas.isEmpty()) {
            return;
        }

        // Simple load balancing: try to keep baristas effectively utilized
        // Logic extracted from original BaristaScheduler

        // We iterate through available baristas and try to give them an order
        // if they aren't overloaded.
        for (Barista barista : activeBaristas) {
            // Re-calculate load stats dynamically as we assign
            double totalLoad = activeBaristas.stream().mapToInt(Barista::getCurrentLoadMinutes).sum();
            double avgLoad = activeBaristas.isEmpty() ? 0 : totalLoad / activeBaristas.size();

            if (barista.getCurrentLoadMinutes() > 15) {
                continue; // Too busy
            }

            boolean isOverloaded = barista.getCurrentLoadMinutes() > (avgLoad * 1.2);
            Order orderToAssign = null;

            if (isOverloaded) {
                // Prefer 1-2 min drinks if overloaded (to clear queue count without adding much
                // load)
                for (Order order : sortedOrders) {
                    if (order.getDrink().getPrepTimeMinutes() <= 2) {
                        orderToAssign = order;
                        break;
                    }
                }
            } else {
                // Take the highest priority order
                if (!sortedOrders.isEmpty()) {
                    orderToAssign = sortedOrders.get(0);
                }
            }

            if (orderToAssign != null) {
                sortedOrders.remove(orderToAssign);
                assignToBarista(orderToAssign, barista);
            }

            if (sortedOrders.isEmpty())
                break;
        }
    }

    private void assignToBarista(Order order, Barista barista) {
        order.setAssignedBarista(barista);
        order.setStatus(OrderStatus.PREPARING);

        // Ensure we don't overwrite an existing simulated start time if one exists (for
        // simulation),
        // but for now, we just rely on "current" time relative to the context.
        // In simulation, we might need to set specific times, but here we just set
        // estimated completion.
        // NOTE: For live system, LocalDateTime.now() is correct.
        // For simulation, we will need to handle time differently or specific logic.
        // For now, to keep it simple and shared:
        // We will assume "now" is the relevant start time.
        // In simulation, we might update this later or just use this relative
        // calculation.

        // Actually, strictly speaking, order.setEstimatedCompletionTime uses
        // LocalDateTime.now().
        // This is tricky for simulation which runs in "virtual time".
        // Fix: We will NOT set timestamps here if they are null, or we assume caller
        // updates them?
        // Or better: We pass a "currentTime" provider?
        // Let's settle for: calculate prep duration, update load. Callers handle
        // timestamp specifics if needed?
        // Or just let it be. For simulation, "now" is fast-forwarded.
        // Wait, LocalDateTime.now() inside here will use SYSTEM clock. Simulation runs
        // in seconds.
        // 10 test cases in 1 ms?
        // We should pass `LocalDateTime referenceTime` to this method.
    }

    // Revised signature to support simulation time
    public void assignOrders(List<Order> sortedOrders, List<Barista> activeBaristas, LocalDateTime currentTime) {
        if (sortedOrders.isEmpty() || activeBaristas.isEmpty()) {
            return;
        }

        for (Barista barista : activeBaristas) {
            // Re-calculate load stats dynamically
            double totalLoad = activeBaristas.stream().mapToInt(Barista::getCurrentLoadMinutes).sum();
            double avgLoad = activeBaristas.isEmpty() ? 0 : totalLoad / activeBaristas.size();

            // STRICT 3-BARISTA CONSTRAINT:
            // Only assign if the barista is completely free (load approx 0).
            // This ensures we never have > 3 orders in PREPARING state.
            // Orders stay in Global WAITING queue until a barista is ready.
            if (barista.getCurrentLoadMinutes() > 0.1) {
                continue; // Barista is busy with 1 order
            }

            // If free, pick the best order
            Order orderToAssign = null;
            if (!sortedOrders.isEmpty()) {
                orderToAssign = sortedOrders.get(0);
                // Note regarding "Overloaded/Complexity":
                // Since we only assign when FREE, the "overloaded" check is moot here.
                // The "Predictive" part handles the *sorting* of the queue before this method
                // is called.
            }

            if (orderToAssign != null) {
                sortedOrders.remove(orderToAssign);
                assignToBarista(orderToAssign, barista, currentTime);
                // After assigning 1, this barista is now BUSY. Move to next barista.
            }

            if (sortedOrders.isEmpty())
                break;
        }
    }

    private void assignToBarista(Order order, Barista barista, LocalDateTime currentTime) {
        order.setAssignedBarista(barista);
        order.setStatus(OrderStatus.PREPARING);
        // Set completion time relative to NOW
        order.setEstimatedCompletionTime(currentTime.plusMinutes(order.getDrink().getPrepTimeMinutes()));

        // Update Barista Load (active)
        barista.setCurrentLoadMinutes(order.getDrink().getPrepTimeMinutes());

        log.debug("Strict Assignment: Order #{} ({}) -> Barista {}", order.getId(), order.getDrink().getName(),
                barista.getName());
    }
}
