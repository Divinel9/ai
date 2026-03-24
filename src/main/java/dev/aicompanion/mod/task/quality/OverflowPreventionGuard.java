package dev.aicompanion.mod.task.quality;

public final class OverflowPreventionGuard {
    public static final boolean OVERFLOW_LOG_ENABLED = true;

    public int clampValue(int value, int min, int max, String fieldName) {
        if (min > max) {
            return value;
        }
        return Math.max(min, Math.min(max, value));
    }

    public float clampValue(float value, float min, float max, String fieldName) {
        if (Float.isNaN(value)) {
            return min;
        }
        if (min > max) {
            return value;
        }
        return Math.max(min, Math.min(max, value));
    }
}
