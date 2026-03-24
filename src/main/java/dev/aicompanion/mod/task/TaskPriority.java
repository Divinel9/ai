package dev.aicompanion.mod.task;

public enum TaskPriority {
    CRITICAL(0),
    HIGH(1),
    NORMAL(2),
    LOW(3);

    private final int level;

    TaskPriority(int level) {
        this.level = level;
    }

    public int level() {
        return this.level;
    }

    public boolean isHigherThan(TaskPriority other) {
        if (other == null) {
            return true;
        }
        return this.level < other.level;
    }

    public static TaskPriority score(boolean playerRequested, boolean dangerous, boolean resourceReady, boolean deadlineSoon) {
        double score = 0.0D;
        if (playerRequested) {
            score += 0.5D;
        }
        if (dangerous) {
            score += 0.8D;
        }
        if (resourceReady) {
            score += 0.2D;
        }
        if (deadlineSoon) {
            score += 0.3D;
        }
        if (score >= 1.0D) {
            return CRITICAL;
        }
        if (score >= 0.7D) {
            return HIGH;
        }
        if (score >= 0.3D) {
            return NORMAL;
        }
        return LOW;
    }
}
