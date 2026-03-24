package dev.aicompanion.mod.ai.emotion;

/**
 * Blends between emotion states over a configurable transition period.
 * Provides interpolated particle rates and speed modifiers instead of snapping instantly.
 */
public final class EmotionBlendController {
    static final int TRANSITION_TICKS = 20;

    private EmotionState previousEmotion = EmotionState.CALM;
    private EmotionState targetEmotion = EmotionState.CALM;
    private int transitionProgress;

    /**
     * Call when the emotion state changes. Resets the blend timer.
     */
    public void onEmotionChanged(EmotionState previous, EmotionState next) {
        this.previousEmotion = previous == null ? EmotionState.CALM : previous;
        this.targetEmotion = next == null ? EmotionState.CALM : next;
        this.transitionProgress = 0;
    }

    /**
     * Advance the blend by one tick.
     */
    public void tick() {
        if (this.transitionProgress < TRANSITION_TICKS) {
            this.transitionProgress++;
        }
    }

    /**
     * Returns a blend factor 0.0 (fully previous) to 1.0 (fully target).
     */
    public float getBlendFactor() {
        if (this.transitionProgress >= TRANSITION_TICKS) {
            return 1.0F;
        }
        return (float) this.transitionProgress / TRANSITION_TICKS;
    }

    /**
     * Returns true when the blend is fully complete.
     */
    public boolean isTransitionComplete() {
        return this.transitionProgress >= TRANSITION_TICKS;
    }

    /**
     * Interpolate speed multiplier between previous and target emotion.
     */
    public double interpolateSpeed(EmotionMovementModifier modifier) {
        if (modifier == null) {
            return 1.0D;
        }
        double prevSpeed = modifier.getSpeedMultiplier(this.previousEmotion);
        double targetSpeed = modifier.getSpeedMultiplier(this.targetEmotion);
        float blend = getBlendFactor();
        return prevSpeed + (targetSpeed - prevSpeed) * blend;
    }

    /**
     * Interpolate particle spawn interval between previous and target emotion.
     */
    public int interpolateParticleInterval(EmotionParticleConfig.ParticleEntry prevEntry, EmotionParticleConfig.ParticleEntry targetEntry) {
        int prevInterval = prevEntry == null ? 0 : prevEntry.spawnIntervalTicks();
        int targetInterval = targetEntry == null ? 0 : targetEntry.spawnIntervalTicks();
        if (prevInterval == 0 && targetInterval == 0) {
            return 0;
        }
        float blend = getBlendFactor();
        return Math.max(1, Math.round(prevInterval + (targetInterval - prevInterval) * blend));
    }

    public EmotionState getPreviousEmotion() {
        return this.previousEmotion;
    }

    public EmotionState getTargetEmotion() {
        return this.targetEmotion;
    }

    public int getTransitionProgress() {
        return this.transitionProgress;
    }
}
