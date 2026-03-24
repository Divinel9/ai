package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class UtilitySafeReturn {
    static final double RETURN_TRIGGER_HEALTH_LOW = 6.0D;
    static final int RETURN_TRIGGER_HUNGER_LOW = 6;
    static final int DISTANCE_DANGER_THRESHOLD = 128;
    private BlockPos homePoint = BlockPos.ORIGIN;

    void setHomePoint(BlockPos pos) {
        this.homePoint = pos == null ? BlockPos.ORIGIN : pos;
    }

    int getDistanceToHome(BlockPos current, BlockPos home) {
        BlockPos from = current == null ? BlockPos.ORIGIN : current;
        BlockPos target = home == null ? this.homePoint : home;
        return (int) Math.round(Math.sqrt(from.getSquaredDistance(target)));
    }

    boolean shouldReturn(double health, int foodLevel, boolean isNight) {
        return isNight || health <= RETURN_TRIGGER_HEALTH_LOW || foodLevel <= RETURN_TRIGGER_HUNGER_LOW;
    }

    boolean shouldReturn(int distance, double health, int foodLevel, boolean isNight) {
        return shouldReturn(health, foodLevel, isNight) || Math.max(0, distance) >= DISTANCE_DANGER_THRESHOLD;
    }

    boolean hasEnoughFood(int distance, int foodCount) {
        return foodCount >= Math.max(1, (int) Math.ceil(Math.max(0, distance) / 32.0D));
    }

    double returnRisk(int distance, double health, int foodLevel, boolean isNight) {
        double risk = Math.min(1.0D, Math.max(0, distance) / (double) DISTANCE_DANGER_THRESHOLD);
        if (health <= RETURN_TRIGGER_HEALTH_LOW) {
            risk += 0.35D;
        }
        if (foodLevel <= RETURN_TRIGGER_HUNGER_LOW) {
            risk += 0.2D;
        }
        if (isNight) {
            risk += 0.25D;
        }
        return Math.min(1.0D, risk);
    }

    String emitCode(int distance, boolean foodEnough) {
        return "survival:safe_return:distance=" + Math.max(0, distance) + ":food_enough=" + foodEnough;
    }

    String emitCode(int distance, boolean foodEnough, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:safe_return:distance=" + Math.max(0, distance)
            + ":food_enough=" + foodEnough
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + returnMode(foodEnough, normalizedContext)
            + ":focus=" + returnFocus(normalizedContext);
    }

    private String returnMode(boolean foodEnough, String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "evacuate";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return foodEnough ? "return" : "restock";
    }

    private String returnFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "food", "hunger", "campfire")) {
            return "food";
        }
        return "return";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "survival" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
