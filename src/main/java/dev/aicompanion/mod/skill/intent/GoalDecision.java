package dev.aicompanion.mod.skill.intent;

import java.util.List;
import java.util.Map;

/**
 * GoalDeliberator의 심의 결과.
 */
public record GoalDecision(
        Intent selectedGoal,
        String reason,
        List<Intent> alternatives,
        Map<Intent, String> rejectedWithReasons,
        long tick
) {
    public boolean hasGoal() {
        return selectedGoal != null;
    }
}
