package dev.aicompanion.mod.dialogue;

public enum UrgencyLevel {
    HIGH,
    NORMAL,
    LOW;

    public int priorityWeight() {
        return switch (this) {
            case HIGH -> 3;
            case NORMAL -> 2;
            case LOW -> 1;
        };
    }
}
