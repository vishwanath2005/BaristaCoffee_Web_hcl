package com.example.coffee_shop.service;

import com.example.coffee_shop.model.Barista;
import com.example.coffee_shop.model.BaristaStatus;
import com.example.coffee_shop.model.Order;
import com.example.coffee_shop.model.OrderStatus;
import com.example.coffee_shop.repository.BaristaRepository;
import com.example.coffee_shop.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class BaristaScheduler {

    private final OrderRepository orderRepository;
    private final BaristaRepository baristaRepository;
    private final PriorityService priorityService;

    @Scheduled(fixedRate = 30000) // Run every 30 seconds
    @Transactional
    public void processQueue() {
        log.info("Running BaristaScheduler...");

        // 1. Check for orders that are done preparing
        checkReadyOrders();

        // 2. Recalculate priorities for all WAITING orders
        List<Order> waitingOrders = orderRepository.findByStatus(OrderStatus.WAITING);

        for (Order order : waitingOrders) {
            double newScore = priorityService.calculatePriority(order);
            order.setPriorityScore(newScore);
        }
        orderRepository.saveAll(waitingOrders);

        // 3. Assign orders to available baristas
        List<Barista> activeBaristas = baristaRepository.findByStatus(BaristaStatus.ACTIVE);

        // Fetch orders sorted by priority (Highest first)
        List<Order> sortedOrders = orderRepository.findByStatusOrderByPriorityScoreDesc(OrderStatus.WAITING);

        if (sortedOrders.isEmpty() || activeBaristas.isEmpty()) {
            return;
        }

        double totalLoad = activeBaristas.stream().mapToInt(Barista::getCurrentLoadMinutes).sum();
        double avgLoad = activeBaristas.isEmpty() ? 0 : totalLoad / activeBaristas.size();

        for (Barista barista : activeBaristas) {
            if (barista.getCurrentLoadMinutes() > 15) {
                continue; // Too busy
            }

            boolean isOverloaded = barista.getCurrentLoadMinutes() > (avgLoad * 1.2);
            Order orderToAssign = null;

            if (isOverloaded) {
                // Prefer 1-2 min drinks
                for (Order order : sortedOrders) {
                    if (order.getDrink().getPrepTimeMinutes() <= 2) {
                        orderToAssign = order;
                        break;
                    }
                }
            } else {
                if (!sortedOrders.isEmpty()) {
                    orderToAssign = sortedOrders.get(0);
                }
            }

            if (orderToAssign != null) {
                sortedOrders.remove(orderToAssign);
                assignOrderToBarista(orderToAssign, barista);
            }
        }
    }

    private void checkReadyOrders() {
        // Find all orders that are PREPARING
        // Since we don't have a direct repository method for PREPARING, we might need
        // to add it or fetch all and filter.
        // Better to add findByStatus to repository if not strictly just WAITING.
        // Actually OrderRepository likely has findByStatus which is generic.
        List<Order> preparingOrders = orderRepository.findByStatus(OrderStatus.PREPARING);
        LocalDateTime now = LocalDateTime.now();

        for (Order order : preparingOrders) {
            if (order.getEstimatedCompletionTime() != null && order.getEstimatedCompletionTime().isBefore(now)) {
                log.info("Order {} is ready for pickup!", order.getId());
                order.setStatus(OrderStatus.READY_TO_PICKUP);
                // Reduce load on barista?
                // Ideally yes, but our simple model increments load at assignment.
                // We could decrement it here, or just let the scheduler reset loads
                // periodically.
                // For this simple logic, let's assume load clears over time or we decrement it.
                if (order.getAssignedBarista() != null) {
                    Barista b = order.getAssignedBarista();
                    b.setCurrentLoadMinutes(
                            Math.max(0, b.getCurrentLoadMinutes() - order.getDrink().getPrepTimeMinutes()));
                    baristaRepository.save(b);
                }
                orderRepository.save(order);
            }
        }
    }

    private void assignOrderToBarista(Order order, Barista barista) {
        order.setAssignedBarista(barista);
        order.setStatus(OrderStatus.PREPARING);
        order.setEstimatedCompletionTime(LocalDateTime.now().plusMinutes(order.getDrink().getPrepTimeMinutes()));

        barista.setCurrentLoadMinutes(barista.getCurrentLoadMinutes() + order.getDrink().getPrepTimeMinutes());

        orderRepository.save(order);
        baristaRepository.save(barista);

        log.info("Assigned Order {} to Barista {}", order.getId(), barista.getName());
    }
}
