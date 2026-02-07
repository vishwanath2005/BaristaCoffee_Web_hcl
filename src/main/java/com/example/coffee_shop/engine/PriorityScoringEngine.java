package com.example.coffee_shop.engine;

import com.example.coffee_shop.model.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class PriorityScoringEngine {

    public int calculateScore(Order order, LocalDateTime currentTime) {
        int score = 0;

        // 1. Waiting Time (Base Priority)
        // More wait = Higher score.
        // Reduced weight to allow SJF to dominate for efficiency.
        long waitSeconds = java.time.Duration.between(order.getOrderTime(), currentTime).getSeconds();
        double waitMinutes = waitSeconds / 60.0;
        score += (int) (waitMinutes * 1); // 1 point per minute

        // 2. Prep Time Priority (Shortest Job First - SJF)
        // Shorter drinks get a boost to clear the queue faster.
        // Increased weight: (10 - prep) * 3
        // Example: Prep 2m -> (8)*3 = 24 pts. Prep 5m -> (5)*3 = 15 pts. Diff = 9 pts.
        // It takes 9 minutes of waiting for a long drink to catch up (without fairness
        // override).
        int prepBonus = Math.max(0, 10 - order.getEstimatedPrepTimeMinutes());
        score += prepBonus * 3;

        // 3. Urgency / Emergency
        // If getting close to 8-10 mins, BOOST significantly.
        // This is handled in SimulationService via specific checks, but adding partial
        // score here helps.
        if (waitMinutes >= 8) {
            score += 20;
        }

        // 4. Customer Type / Loyalty (Minor Tie-Breaker)
        // "Specialty drinks do NOT automatically go first"
        // But maybe status gives a tiny nudge?
        if (order.getLoyaltyType() != null && order.getLoyaltyType().toString().equals("GOLD")) {
            score += 3;
        }

        return score;
    }
}
