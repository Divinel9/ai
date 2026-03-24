package dev.aicompanion.mod.dialogue.verify;

public enum FailureCause {
    INSUFFICIENT_EQUIPMENT(0.9D),
    WRONG_STRATEGY(0.8D),
    LOW_SKILL_LEVEL(0.7D),
    BAD_TIMING(0.6D),
    RESOURCE_SHORTAGE(0.7D),
    ENVIRONMENTAL_HAZARD(0.75D),
    UNKNOWN(0.4D);

    private final double weight;

    FailureCause(double weight) {
        this.weight = weight;
    }

    public double weight() {
        return this.weight;
    }
}
