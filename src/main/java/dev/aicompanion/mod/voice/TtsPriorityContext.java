package dev.aicompanion.mod.voice;

public enum TtsPriorityContext {
    COMBAT(36, true),
    ALERT(48, true),
    NORMAL(96, false),
    CASUAL(120, false);

    private final int hardLimit;
    private final boolean forcesLowLatency;

    TtsPriorityContext(int hardLimit, boolean forcesLowLatency) {
        this.hardLimit = hardLimit;
        this.forcesLowLatency = forcesLowLatency;
    }

    public int hardLimit() {
        return this.hardLimit;
    }

    public boolean forcesLowLatency() {
        return this.forcesLowLatency;
    }

    public int priorityWeight() {
        return switch (this) {
            case COMBAT -> 4;
            case ALERT -> 3;
            case NORMAL -> 2;
            case CASUAL -> 1;
        };
    }
}
