package com.example.coffee_shop.service;

import com.example.coffee_shop.dto.*;
import com.example.coffee_shop.engine.PriorityScoringEngine;
import com.example.coffee_shop.enums.CustomerType;
import com.example.coffee_shop.enums.DrinkType;
import com.example.coffee_shop.enums.LoyaltyType;
import com.example.coffee_shop.model.Order;
import com.example.coffee_shop.model.SimulationStats;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SimulationService {

    private static final int BARISTA_COUNT = 3;
    private static final int SLOT_MINUTES = 30;
    private static final int TEST_2_WINDOW_MINUTES = 180;
    private static final double ARRIVAL_LAMBDA_PER_MINUTE = 1.4;
    private static final double NEW_CUSTOMER_RATE = 0.7;
    private static final double GOLD_CUSTOMER_RATE = 0.1;
    private static final int FAIRNESS_TOLERANCE = 3;
    private static final int MAX_AVG_WAIT_LIMIT = 10;
    private static final int EMERGENCY_WAIT_THRESHOLD = 8;
    private static final int HARD_WAIT_LIMIT = 10;

    private final PriorityScoringEngine scoringEngine;

    public SimulationResponse runSimulation(String testCase) {
        SimulationTestCase resolved = SimulationTestCase.from(testCase);
        LocalDateTime baseTime = LocalDateTime.of(2024, 1, 1, 7, 0);

        List<SimOrder> orders = generateOrders(resolved, baseTime);
        SimulationResult result = simulateQueue(orders, baseTime);

        SimulationSummary summary = SimulationSummary.builder()
                .totalOrders(result.totalOrders)
                .avgWaitMinutes(round(result.avgWaitMinutes))
                .maxWaitMinutes(round(result.maxWaitMinutes))
                .timeoutRatePercent(round(result.timeoutRatePercent))
                .fairnessViolations(result.fairnessViolations)
                .complaints(result.complaints)
                .utilizationPercent(round(result.utilizationPercent))
                .build();

        SimulationBaristaStats baristas = SimulationBaristaStats.builder()
                .b1AvgWaitMinutes(round(result.baristaAvgWait[0]))
                .b2AvgWaitMinutes(round(result.baristaAvgWait[1]))
                .b3AvgWaitMinutes(round(result.baristaAvgWait[2]))
                .build();

        List<SimulationSlotStats> slots = buildSlotStats(result, resolved);
        List<SimulationOrderRow> orderRows = buildOrderRows(result.completedOrders);

        return SimulationResponse.builder()
                .summary(summary)
                .baristas(baristas)
                .slots(slots)
                .orders(orderRows)
                .build();
    }

    public CustomSimulationResult runCustomSimulation(CustomSimulationRequest request) {
        LocalDateTime baseTime = LocalDateTime.of(2024, 1, 1, 0, 0);
        LocalTime start = LocalTime.parse(request.getStartTime());
        LocalTime end = LocalTime.parse(request.getEndTime());

        LocalDateTime startDateTime = baseTime.with(start);
        LocalDateTime endDateTime = baseTime.with(end);

        if (endDateTime.isBefore(startDateTime)) {
            endDateTime = endDateTime.plusDays(1);
        }

        List<SimOrder> orders = generateCustomOrders(request, startDateTime, endDateTime);

        // 1. Validation Before Simulation
        validateLoadVsCapacity(orders, startDateTime, endDateTime);

        SimulationResult result = simulateQueue(orders, startDateTime);

        // 2. Validation After Simulation (Constraint Check)
        // STRICT RULE: Average Wait must be < 10.0 minutes
        if (result.avgWaitMinutes >= 10.0) {
            throw new IllegalArgumentException("Scenario violates system constraints. Average wait time (" +
                    String.format("%.1f", result.avgWaitMinutes)
                    + " min) must be < 10 minutes. Reduce load or extend time window.");
        }

        // Convert key stats
        SimulationStats stats = convertToStats(result, 999, start + " - " + end, null);

        List<CustomSimulationResult.SimulatedOrderLog> timeline = result.completedOrders.stream()
                .sorted(Comparator.comparingDouble(o -> o.startTimeMinutes))
                .map(o -> new CustomSimulationResult.SimulatedOrderLog(
                        o.arrivalSequence,
                        o.drinkType.name(),
                        startDateTime.plusMinutes((long) o.arrivalTimeMinutes).toString(),
                        o.assignedBarista >= 0 ? "Barista " + (o.assignedBarista + 1) : "Unassigned",
                        startDateTime.plusMinutes((long) o.startTimeMinutes).toLocalTime().toString(),
                        startDateTime.plusMinutes((long) o.endTimeMinutes).toLocalTime().toString(),
                        round(o.waitMinutes),
                        o.emergencyBoost)) // Use the boosted flag
                .collect(Collectors.toList());

        return new CustomSimulationResult(stats, timeline);
    }

    public List<SimulationStats> getStats() {
        List<SimulationStats> statsList = new ArrayList<>();
        LocalDateTime base = LocalDateTime.now();

        // Run 10 Test Cases as requested
        for (int i = 1; i <= 10; i++) {
            SimulationTestCase type = (i % 2 == 1) ? SimulationTestCase.TEST_1 : SimulationTestCase.TEST_2;
            String label = "Test Case " + i;
            String timeWindow = (type == SimulationTestCase.TEST_1) ? "7:00 AM - 11:00 AM" : "7:00 AM - 10:00 AM";

            SimulationResult r = simulateQueue(generateOrders(type, base), base);
            statsList.add(convertToStats(r, i, timeWindow, type));
        }

        return statsList;
    }

    private SimulationStats convertToStats(SimulationResult result, int testCaseId, String timeWindow,
            SimulationTestCase testCase) {
        Map<String, Integer> baristaLoad = new HashMap<>();
        Map<String, Integer> baristaOrderCount = new HashMap<>();
        Map<String, Integer> coffeeTypeCount = new HashMap<>();
        Map<String, Map<String, Integer>> baristaCoffeeBreakdown = new HashMap<>();

        for (SimOrder o : result.completedOrders) {
            if (o.assignedBarista >= 0) {
                String bName = "Barista " + (o.assignedBarista + 1);
                baristaOrderCount.put(bName, baristaOrderCount.getOrDefault(bName, 0) + 1);
                coffeeTypeCount.put(o.drinkType.name(), coffeeTypeCount.getOrDefault(o.drinkType.name(), 0) + 1);
                baristaCoffeeBreakdown.putIfAbsent(bName, new HashMap<>());
                baristaCoffeeBreakdown.get(bName).put(o.drinkType.name(),
                        baristaCoffeeBreakdown.get(bName).getOrDefault(o.drinkType.name(), 0) + 1);
                baristaLoad.put(bName, baristaLoad.getOrDefault(bName, 0) + o.prepMinutes);
            }
        }

        List<SimulationSlotStats> slots = buildSlotStats(result, testCase);

        return new SimulationStats(
                testCaseId,
                timeWindow,
                result.totalOrders,
                result.avgWaitMinutes,
                result.maxWaitMinutes,
                result.emergencyBoostCount,
                baristaLoad,
                baristaOrderCount,
                coffeeTypeCount,
                baristaCoffeeBreakdown,
                slots);
    }

    private List<SimOrder> generateCustomOrders(CustomSimulationRequest request, LocalDateTime start,
            LocalDateTime end) {
        List<SimOrder> orders = new ArrayList<>();
        Random rng = new Random();
        long durationSeconds = java.time.Duration.between(start, end).getSeconds();

        for (CustomSimulationRequest.OrderRequestItem item : request.getOrders()) {
            DrinkType drinkType = DrinkType.valueOf(
                    item.getCoffeeName().toUpperCase().replace(" ", "_").replace("SPECIALTY_(MOCHA)", "MOCHA"));
            for (int i = 0; i < item.getCount(); i++) {
                SimOrder order = new SimOrder();
                long offset = (long) (rng.nextDouble() * durationSeconds);
                order.createdAt = start.plusSeconds(offset);
                order.arrivalTimeMinutes = offset / 60.0;
                order.drinkType = drinkType;
                order.customerType = rng.nextDouble() < NEW_CUSTOMER_RATE ? CustomerType.NEW : CustomerType.REGULAR;
                order.loyaltyType = rng.nextDouble() < GOLD_CUSTOMER_RATE ? LoyaltyType.GOLD : LoyaltyType.NONE;
                order.arrivalSequence = orders.size() + 1;
                order.prepMinutes = drinkType.getPrepTimeMinutes();
                order.estimatedPrepMinutes = order.prepMinutes;
                orders.add(order);
            }
        }
        return orders;
    }

    private List<SimOrder> generateOrders(SimulationTestCase testCase, LocalDateTime baseTime) {
        Random rng = new Random();
        List<SimOrder> orders = new ArrayList<>();

        double time = 0.0;
        int targetCount = testCase == SimulationTestCase.TEST_1 ? 250 : Integer.MAX_VALUE;
        double timeLimit = testCase == SimulationTestCase.TEST_2 ? TEST_2_WINDOW_MINUTES : Double.MAX_VALUE;

        while (orders.size() < targetCount && time <= timeLimit) {
            time += sampleExponential(rng, ARRIVAL_LAMBDA_PER_MINUTE);
            if (time > timeLimit) {
                break;
            }

            DrinkType drinkType = sampleDrink(rng);
            CustomerType customerType = rng.nextDouble() < NEW_CUSTOMER_RATE
                    ? CustomerType.NEW
                    : CustomerType.REGULAR;
            LoyaltyType loyaltyType = rng.nextDouble() < GOLD_CUSTOMER_RATE
                    ? LoyaltyType.GOLD
                    : LoyaltyType.NONE;

            SimOrder order = new SimOrder();
            order.arrivalTimeMinutes = time;
            order.drinkType = drinkType;
            order.customerType = customerType;
            order.loyaltyType = loyaltyType;
            order.arrivalSequence = orders.size() + 1;
            order.createdAt = baseTime.plusSeconds((long) (time * 60));
            order.prepMinutes = drinkType.getPrepTimeMinutes();
            order.estimatedPrepMinutes = order.prepMinutes;
            orders.add(order);
        }

        return orders;
    }

    private SimulationResult simulateQueue(List<SimOrder> orders, LocalDateTime baseTime) {
        orders.sort(Comparator.comparingDouble(o -> o.arrivalTimeMinutes));

        double[] baristaAvailableAt = new double[BARISTA_COUNT];
        int[] baristaWorkload = new int[BARISTA_COUNT];
        List<SimOrder> waiting = new ArrayList<>();
        List<SimOrder> completed = new ArrayList<>();

        int index = 0;
        double currentTime = 0.0;

        while (index < orders.size() || !waiting.isEmpty() || hasBusyBarista(baristaAvailableAt, currentTime)) {
            double nextArrival = index < orders.size() ? orders.get(index).arrivalTimeMinutes : Double.MAX_VALUE;
            double nextFree = nextBaristaFree(baristaAvailableAt, currentTime);
            currentTime = Math.min(nextArrival, nextFree);

            while (index < orders.size() && orders.get(index).arrivalTimeMinutes <= currentTime) {
                waiting.add(orders.get(index));
                index += 1;
            }

            boolean assigned = true;
            while (assigned) {
                int freeBarista = findFreeBarista(baristaAvailableAt, currentTime, baristaWorkload);
                if (freeBarista < 0 || waiting.isEmpty()) {
                    assigned = false;
                    continue;
                }

                SimOrder selected = selectOrder(waiting, baseTime, currentTime, baristaWorkload, freeBarista);
                assignOrder(selected, waiting, baristaAvailableAt, baristaWorkload, freeBarista, currentTime);
                completed.add(selected);
            }
        }

        return buildResults(completed, baristaAvailableAt, baseTime, orders.size());
    }

    private void validateLoadVsCapacity(List<SimOrder> orders, LocalDateTime start, LocalDateTime end) {
        long durationMinutes = java.time.Duration.between(start, end).toMinutes();
        int totalCapacityMinutes = (int) (durationMinutes * BARISTA_COUNT);

        int totalPrepTime = orders.stream().mapToInt(o -> o.prepMinutes).sum();

        // If load is > 100% of capacity, it's mathematically impossible to catch up
        // We add a buffer of 20% because spacing also matters
        if (totalPrepTime > totalCapacityMinutes * 1.2) {
            throw new IllegalArgumentException("Input scenario violates system constraints. " +
                    "Total Prep Time (" + totalPrepTime + "m) exceeds theoretical capacity (" + totalCapacityMinutes
                    + "m) by >20%.");
        }
    }

    private SimulationResult buildResults(List<SimOrder> completed, double[] baristaAvailableAt,
            LocalDateTime baseTime, int totalOrdersInput) {
        SimulationResult result = new SimulationResult();
        result.totalOrders = totalOrdersInput;

        double totalWait = 0.0;
        double maxWait = 0.0;
        int timeoutCount = 0;
        int complaints = 0;
        int fairnessViolations = 0;
        int emergencyBoostCount = 0;

        double[] baristaWaitTotals = new double[BARISTA_COUNT];
        int[] baristaCounts = new int[BARISTA_COUNT];

        for (SimOrder order : completed) {
            totalWait += order.waitMinutes;
            maxWait = Math.max(maxWait, order.waitMinutes);
            int threshold = order.customerType == CustomerType.NEW ? 8 : 10;
            if (order.waitMinutes > threshold) {
                timeoutCount += 1;
                complaints += 1;
            }
            if (order.timesSkipped > FAIRNESS_TOLERANCE) {
                fairnessViolations += 1;
            }
            if (order.emergencyBoost) {
                emergencyBoostCount += 1;
            }
            if (order.assignedBarista >= 0) {
                baristaWaitTotals[order.assignedBarista] += order.waitMinutes;
                baristaCounts[order.assignedBarista] += 1;
            }
        }

        result.avgWaitMinutes = completed.isEmpty() ? 0.0 : totalWait / completed.size();
        result.maxWaitMinutes = maxWait;
        result.timeoutRatePercent = completed.isEmpty() ? 0.0 : (timeoutCount * 100.0) / completed.size();
        result.fairnessViolations = fairnessViolations;
        result.complaints = complaints;
        result.emergencyBoostCount = emergencyBoostCount;

        result.baristaAvgWait = new double[BARISTA_COUNT];
        for (int i = 0; i < BARISTA_COUNT; i += 1) {
            result.baristaAvgWait[i] = baristaCounts[i] == 0 ? 0.0 : baristaWaitTotals[i] / baristaCounts[i];
        }

        double totalBusy = 0.0;
        for (SimOrder order : completed) {
            totalBusy += order.prepMinutes;
        }
        double totalDuration = completed.isEmpty() ? 0.0
                : completed.stream().mapToDouble(o -> o.endTimeMinutes).max().orElse(0.0);
        result.utilizationPercent = totalDuration == 0.0 ? 0.0 : (totalBusy / (totalDuration * BARISTA_COUNT)) * 100.0;
        result.completedOrders = completed;
        result.totalDurationMinutes = totalDuration;
        return result;
    }

    private List<SimulationSlotStats> buildSlotStats(SimulationResult result, SimulationTestCase testCase) {
        int slots;
        if (testCase == SimulationTestCase.TEST_2) {
            slots = TEST_2_WINDOW_MINUTES / SLOT_MINUTES;
        } else {
            slots = Math.max(1, (int) Math.ceil(result.totalDurationMinutes / SLOT_MINUTES));
        }
        List<SimulationSlotStats> rows = new ArrayList<>();

        for (int i = 0; i < slots; i += 1) {
            double slotStart = i * SLOT_MINUTES;
            double slotEnd = slotStart + SLOT_MINUTES;

            List<SimOrder> inSlot = new ArrayList<>();
            List<SimOrder> completedInSlot = new ArrayList<>();
            double busyTime = 0.0;

            for (SimOrder order : result.completedOrders) {
                if (order.arrivalTimeMinutes >= slotStart && order.arrivalTimeMinutes < slotEnd) {
                    inSlot.add(order);
                }
                if (order.endTimeMinutes >= slotStart && order.endTimeMinutes < slotEnd) {
                    completedInSlot.add(order);
                }

                double overlapStart = Math.max(slotStart, order.startTimeMinutes);
                double overlapEnd = Math.min(slotEnd, order.endTimeMinutes);
                if (overlapEnd > overlapStart) {
                    busyTime += overlapEnd - overlapStart;
                }
            }

            double avgWait = averageWait(inSlot);
            double maxWait = maxWait(inSlot);
            double timeoutRate = timeoutRate(inSlot);
            int fairnessViolations = (int) inSlot.stream().filter(o -> o.timesSkipped > FAIRNESS_TOLERANCE).count();
            double utilization = (busyTime / (SLOT_MINUTES * BARISTA_COUNT)) * 100.0;

            rows.add(SimulationSlotStats.builder()
                    .timeSlot(formatSlotLabel(i))
                    .arrived(inSlot.size())
                    .completed(completedInSlot.size())
                    .avgWaitMinutes(round(avgWait))
                    .maxWaitMinutes(round(maxWait))
                    .timeoutRatePercent(round(timeoutRate))
                    .fairnessViolations(fairnessViolations)
                    .utilizationPercent(round(utilization))
                    .build());
        }

        return rows;
    }

    private List<SimulationOrderRow> buildOrderRows(List<SimOrder> completedOrders) {
        List<SimulationOrderRow> rows = new ArrayList<>();
        for (SimOrder order : completedOrders) {
            rows.add(SimulationOrderRow.builder()
                    .arrivalMinutes(round(order.arrivalTimeMinutes))
                    .drinkType(order.drinkType.name())
                    .customerType(order.customerType.name())
                    .loyaltyType(order.loyaltyType.name())
                    .waitMinutes(round(order.waitMinutes))
                    .assignedBarista(order.assignedBarista < 0 ? "" : "B" + (order.assignedBarista + 1))
                    .status("COMPLETED")
                    .build());
        }
        return rows;
    }

    private double averageWait(List<SimOrder> orders) {
        if (orders.isEmpty()) {
            return 0.0;
        }
        double total = 0.0;
        for (SimOrder order : orders) {
            total += order.waitMinutes;
        }
        return total / orders.size();
    }

    private double maxWait(List<SimOrder> orders) {
        double max = 0.0;
        for (SimOrder order : orders) {
            max = Math.max(max, order.waitMinutes);
        }
        return max;
    }

    private double timeoutRate(List<SimOrder> orders) {
        if (orders.isEmpty()) {
            return 0.0;
        }
        long count = orders.stream()
                .filter(order -> order.waitMinutes > (order.customerType == CustomerType.NEW ? 8 : 10))
                .count();
        return (count * 100.0) / orders.size();
    }

    private SimOrder selectOrder(List<SimOrder> waiting, LocalDateTime baseTime, double currentTime,
            int[] baristaWorkload, int baristaIndex) {
        SimOrder urgent = waiting.stream()
                .filter(order -> order.waitMinutes >= getThreshold(order))
                .min(Comparator.comparingDouble(o -> o.arrivalTimeMinutes))
                .orElse(null);

        if (urgent != null) {
            return urgent;
        }

        // Fairness Check: Strictly enforce NO order skipped > 3 times
        SimOrder fairnessCritical = waiting.stream()
                .filter(o -> o.timesSkipped > FAIRNESS_TOLERANCE)
                .max(Comparator.comparingInt((SimOrder o) -> o.timesSkipped)
                        .thenComparingDouble(o -> o.arrivalTimeMinutes)) // Tie-break: oldest first
                .orElse(null);

        if (fairnessCritical != null) {
            return fairnessCritical;
        }

        // Emergency Check: Any order waiting > 10 mins GETS PRIORITY (Hard Constraint)
        SimOrder critical = waiting.stream()
                .filter(o -> (currentTime - o.arrivalTimeMinutes) > HARD_WAIT_LIMIT)
                .min(Comparator.comparingDouble(o -> o.arrivalTimeMinutes))
                .orElse(null);

        if (critical != null) {
            critical.emergencyBoost = true;
            return critical;
        }

        boolean overloaded = isOverloaded(baristaWorkload, baristaIndex);
        SimOrder best = null;
        int bestScore = Integer.MIN_VALUE;

        for (SimOrder order : waiting) {
            double currentWait = currentTime - order.arrivalTimeMinutes;

            // Load Balancing: Overloaded baristas prefer SHORT drinks
            if (overloaded) {
                // If barista is overloaded, SKIP long drinks (prep > 3 mins) UNLESS they are
                // urgent
                if (order.estimatedPrepMinutes > 3 && currentWait < EMERGENCY_WAIT_THRESHOLD) {
                    continue;
                }
            }

            Order scoringOrder = toOrder(order, baseTime);
            int score = scoringEngine.calculateScore(scoringOrder, baseTime.plusSeconds((long) (currentTime * 60)));

            // EMERGENCY BOOST RULE: Wait > 8 mins -> +50 Points
            if (currentWait > EMERGENCY_WAIT_THRESHOLD) {
                score += 50;
                order.emergencyBoost = true;
            }

            if (score > bestScore) {
                bestScore = score;
                best = order;
            }
        }

        if (best != null) {
            return best;
        }

        return waiting.stream()
                .min(Comparator.comparingDouble(o -> o.arrivalTimeMinutes))
                .orElse(waiting.get(0));
    }

    private void assignOrder(SimOrder selected, List<SimOrder> waiting, double[] baristaAvailableAt,
            int[] baristaWorkload, int baristaIndex, double currentTime) {
        for (SimOrder order : waiting) {
            if (order.arrivalSequence < selected.arrivalSequence) {
                order.timesSkipped += 1;
            }
        }

        selected.startTimeMinutes = Math.max(selected.arrivalTimeMinutes, currentTime);
        selected.waitMinutes = selected.startTimeMinutes - selected.arrivalTimeMinutes;
        selected.endTimeMinutes = selected.startTimeMinutes + selected.prepMinutes;
        selected.assignedBarista = baristaIndex;

        baristaAvailableAt[baristaIndex] = selected.endTimeMinutes;
        baristaWorkload[baristaIndex] += 1;
        waiting.remove(selected);
    }

    private boolean isOverloaded(int[] workloads, int baristaIndex) {
        int min = Integer.MAX_VALUE;
        for (int workload : workloads) {
            min = Math.min(min, workload);
        }
        return workloads[baristaIndex] - min >= 2;
    }

    private int findFreeBarista(double[] baristaAvailableAt, double currentTime, int[] workloads) {
        int index = -1;
        int minWorkload = Integer.MAX_VALUE;

        for (int i = 0; i < baristaAvailableAt.length; i += 1) {
            if (baristaAvailableAt[i] <= currentTime && workloads[i] <= minWorkload) {
                minWorkload = workloads[i];
                index = i;
            }
        }

        return index;
    }

    private double nextBaristaFree(double[] baristaAvailableAt, double currentTime) {
        double min = Double.MAX_VALUE;
        for (double time : baristaAvailableAt) {
            if (time > currentTime && time < min) {
                min = time;
            }
        }
        return min;
    }

    private boolean hasBusyBarista(double[] baristaAvailableAt, double currentTime) {
        for (double time : baristaAvailableAt) {
            if (time > currentTime) {
                return true;
            }
        }
        return false;
    }

    private DrinkType sampleDrink(Random rng) {
        double pick = rng.nextDouble();
        if (pick < 0.25)
            return DrinkType.COLD_BREW;
        if (pick < 0.45)
            return DrinkType.ESPRESSO;
        if (pick < 0.60)
            return DrinkType.AMERICANO;
        if (pick < 0.80)
            return DrinkType.CAPPUCCINO;
        if (pick < 0.92)
            return DrinkType.LATTE;
        return DrinkType.MOCHA;
    }

    private double sampleExponential(Random rng, double lambdaPerMinute) {
        double u = Math.max(rng.nextDouble(), 1e-9);
        return -Math.log(u) / lambdaPerMinute;
    }

    private Order toOrder(SimOrder order, LocalDateTime baseTime) {
        return Order.builder()
                .orderTime(order.createdAt)
                .estimatedPrepTimeMinutes(order.estimatedPrepMinutes)
                .customerType(order.customerType)
                .loyaltyType(order.loyaltyType)
                .timesSkipped(order.timesSkipped)
                .build();
    }

    private int getThreshold(SimOrder order) {
        return order.customerType == CustomerType.NEW ? 8 : 10;
    }

    private String formatSlotLabel(int index) {
        int startMinutes = 7 * 60 + index * SLOT_MINUTES;
        int endMinutes = startMinutes + SLOT_MINUTES;
        return formatTime(startMinutes) + "-" + formatTime(endMinutes) + " AM";
    }

    private String formatTime(int totalMinutes) {
        int hour = totalMinutes / 60;
        int minutes = totalMinutes % 60;
        return String.format(Locale.US, "%d:%02d", hour, minutes);
    }

    private double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private enum SimulationTestCase {
        TEST_1,
        TEST_2;

        static SimulationTestCase from(String value) {
            if (value == null) {
                return TEST_1;
            }
            for (SimulationTestCase testCase : values()) {
                if (testCase.name().equalsIgnoreCase(value)) {
                    return testCase;
                }
            }
            return TEST_1;
        }
    }

    private static class SimOrder {
        double arrivalTimeMinutes;
        double startTimeMinutes;
        double endTimeMinutes;
        double waitMinutes;
        int prepMinutes;
        int timesSkipped;
        int assignedBarista = -1;
        long arrivalSequence;
        LocalDateTime createdAt;
        DrinkType drinkType;
        CustomerType customerType;
        LoyaltyType loyaltyType;
        int estimatedPrepMinutes;
        boolean emergencyBoost = false;
    }

    private static class SimulationResult {
        int totalOrders;
        double avgWaitMinutes;
        double maxWaitMinutes;
        double timeoutRatePercent;
        int fairnessViolations;
        int complaints;
        int emergencyBoostCount;
        double utilizationPercent;
        double[] baristaAvgWait;
        List<SimOrder> completedOrders;
        double totalDurationMinutes;
    }
}
