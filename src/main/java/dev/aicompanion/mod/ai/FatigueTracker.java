package dev.aicompanion.mod.ai;

/**
 * 피로 시뮬레이션. 연속 작업 시간에 따라 피로도 증가.
 * 피로 → 이동속도 감소, 실수 확률 증가.
 */
public final class FatigueTracker {
    private static final long FATIGUE_ONSET_TICKS = 600L;
    private static final long MAX_FATIGUE_TICKS = 2400L;
    private static final double MIN_SPEED_MULTIPLIER = 0.75;
    private static final double BASE_MISTAKE_RATE = 0.02;
    private static final double MAX_MISTAKE_RATE = 0.08;

    private long continuousWorkTicks;
    private long restTicks;

    public void tickWork() {
        this.continuousWorkTicks++;
        this.restTicks = 0;
    }

    public void tickRest() {
        this.restTicks++;
        if (this.restTicks > 120) {
            this.continuousWorkTicks = Math.max(0, this.continuousWorkTicks - 2);
        }
    }

    public boolean isFatigued() {
        return this.continuousWorkTicks >= FATIGUE_ONSET_TICKS;
    }

    public double speedMultiplier() {
        if (!isFatigued()) return 1.0;
        double fatigueRatio = Math.min(1.0,
            (double) (this.continuousWorkTicks - FATIGUE_ONSET_TICKS) / (MAX_FATIGUE_TICKS - FATIGUE_ONSET_TICKS));
        return 1.0 - (1.0 - MIN_SPEED_MULTIPLIER) * fatigueRatio;
    }

    public double mistakeRate() {
        if (!isFatigued()) return BASE_MISTAKE_RATE;
        double fatigueRatio = Math.min(1.0,
            (double) (this.continuousWorkTicks - FATIGUE_ONSET_TICKS) / (MAX_FATIGUE_TICKS - FATIGUE_ONSET_TICKS));
        return BASE_MISTAKE_RATE + (MAX_MISTAKE_RATE - BASE_MISTAKE_RATE) * fatigueRatio;
    }

    public String statusCode() {
        if (!isFatigued()) return "";
        return "fatigue:level=" + (int) (speedMultiplier() * 100) + ":work_ticks=" + this.continuousWorkTicks;
    }

    public void reset() {
        this.continuousWorkTicks = 0;
        this.restTicks = 0;
    }

    public long getContinuousWorkTicks() {
        return this.continuousWorkTicks;
    }
}
