package dev.aicompanion.mod.dialogue.skill;

public final class SkillStats {
    private int totalRuns;
    private int successRuns;
    private int failureRuns;
    private int successStreak;
    private int failureStreak;
    private long totalExecutionTimeMs;
    private long lastExecutedTick;

    public void record(SkillResult result) {
        if (result == null) {
            return;
        }
        this.totalRuns++;
        this.totalExecutionTimeMs += Math.max(0L, result.executionTimeMs());
        if (result.success()) {
            this.successRuns++;
            this.successStreak++;
            this.failureStreak = 0;
        } else {
            this.failureRuns++;
            this.failureStreak++;
            this.successStreak = 0;
        }
        this.lastExecutedTick = System.currentTimeMillis();
    }

    public int totalRuns() {
        return this.totalRuns;
    }

    public int totalExecutions() {
        return this.totalRuns;
    }

    public int successRuns() {
        return this.successRuns;
    }

    public int successCount() {
        return this.successRuns;
    }

    public int failureRuns() {
        return this.failureRuns;
    }

    public int failCount() {
        return this.failureRuns;
    }

    public int successStreak() {
        return this.successStreak;
    }

    public int failureStreak() {
        return this.failureStreak;
    }

    public double successRate() {
        return this.totalRuns <= 0 ? 0.0D : (double) this.successRuns / (double) this.totalRuns;
    }

    public long averageExecutionTimeMs() {
        return this.totalRuns <= 0 ? 0L : Math.round((double) this.totalExecutionTimeMs / (double) this.totalRuns);
    }

    public long avgExecutionTimeMs() {
        return averageExecutionTimeMs();
    }

    public long lastExecuted() {
        return this.lastExecutedTick;
    }

    public void restore(int totalRuns, int successRuns, int failureRuns, int successStreak, int failureStreak, long totalExecutionTimeMs, long lastExecutedTick) {
        this.totalRuns = totalRuns;
        this.successRuns = successRuns;
        this.failureRuns = failureRuns;
        this.successStreak = successStreak;
        this.failureStreak = failureStreak;
        this.totalExecutionTimeMs = totalExecutionTimeMs;
        this.lastExecutedTick = lastExecutedTick;
    }
}
