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
    private final AssignmentStrategy assignmentStrategy;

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

        // Use the Strategy to assigning orders (updates objects in memory)
        assignmentStrategy.assignOrders(sortedOrders, activeBaristas, LocalDateTime.now());

        // Save changes to DB
        // sortedOrders now contains only the orders that were NOT assigned?
        // No, assignmentStrategy removes them from the list if strict reference is
        // used,
        // but we need to save the ones that WERE assigned.
        // Actually, the List passed to assignmentStrategy is modified (items removed).
        // The objects themselves (Order) are modified (status set to PREPARING).
        // We need to save the modified orders.
        // Wait, if they are removed from sortedOrders, we lose the reference to save
        // them?
        // Strategy should probably NOT remove them or we need a copy.
        // OR: We iterate and check status.

        // Better approach:
        // We know which orders were waiting. We can just saveAll(waitingOrders) because
        // they are managed entities and their state was updated by the strategy.
        // sortedOrders is just a sorted view/copy.

        // Let's verify: sortedOrders is from repository. if we modify objects inside
        // it,
        // waitingOrders (which contains same objects) reflects changes?
        // JPA entities are valid references. Yes.

        orderRepository.saveAll(waitingOrders);
        baristaRepository.saveAll(activeBaristas);
    }

    private void checkReadyOrders() {
        // Find all orders that are PREPARING
        List<Order> preparingOrders = orderRepository.findByStatus(OrderStatus.PREPARING);
        LocalDateTime now = LocalDateTime.now();

        for (Order order : preparingOrders) {
            if (order.getEstimatedCompletionTime() != null && order.getEstimatedCompletionTime().isBefore(now)) {
                log.info("Order {} is ready for pickup!", order.getId());
                order.setStatus(OrderStatus.READY_TO_PICKUP);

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
}
