package dev.aicompanion.mod.memory;

public enum PlayerFeedbackSignal {
    CANCELLED,
    PAUSED,
    RESUMED,
    REINSTRUCTED,
    AFFIRMED;

    public double getWeight() {
        return switch (this) {
            case AFFIRMED -> 1.0D;
            case RESUMED -> 0.5D;
            case PAUSED -> -0.3D;
            case REINSTRUCTED -> -0.5D;
            case CANCELLED -> -1.0D;
        };
    }

    public boolean isPositive() {
        return getWeight() > 0.0D;
    }

    public boolean isNegative() {
        return getWeight() < 0.0D;
    }
}
