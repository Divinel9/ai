package dev.aicompanion.mod.gather;

import java.util.Locale;

final class TradeCompletionDetector {
    boolean isComplete(int targetAmount, int acquiredAmount) {
        return Math.max(0, acquiredAmount) >= Math.max(0, targetAmount);
    }

    int getCompletionPercent(int acquired, int target) {
        if (target <= 0) {
            return acquired > 0 ? 100 : 0;
        }
        return (int) Math.min(100L, Math.round(((double) Math.max(0, acquired) / (double) target) * 100.0D));
    }

    int estimateRemaining(int remaining, double tradeRate) {
        if (tradeRate <= 0.0D) {
            return Math.max(0, remaining);
        }
        return (int) Math.ceil(Math.max(0, remaining) / tradeRate);
    }

    boolean shouldContinue(int completionPercent, int emeraldBalance) {
        return completionPercent < 100 && emeraldBalance > 0;
    }

    String emitCode(int percent, int remaining) {
        return "trade:completion:percent=" + Math.max(0, percent) + ":remaining=" + Math.max(0, remaining);
    }

    boolean isComplete(String goalType, int current, int target) {
        return goalType != null && !goalType.isBlank() && Math.max(0, current) >= Math.max(0, target);
    }

    String emitCode(String goalType, int achieved) {
        return "trade:goal_complete:type=" + normalize(goalType) + ":achieved=" + Math.max(0, achieved);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "goal" : value.toLowerCase(Locale.ROOT);
    }
}
