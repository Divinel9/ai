package dev.aicompanion.mod.entity;

public final class CompanionWaveController {
    private static final int WAVE_DURATION_TICKS = 30;
    private int waveTicks;

    public void startWave() {
        this.waveTicks = WAVE_DURATION_TICKS;
    }

    public void tick() {
        if (this.waveTicks > 0) this.waveTicks--;
    }

    public boolean isWaving() {
        return this.waveTicks > 0;
    }

    public float armSwingProgress() {
        if (this.waveTicks <= 0) return 0.0F;
        return (float) this.waveTicks / WAVE_DURATION_TICKS;
    }

    public int remainingTicks() {
        return this.waveTicks;
    }

    public static int waveDuration() {
        return WAVE_DURATION_TICKS;
    }
}
