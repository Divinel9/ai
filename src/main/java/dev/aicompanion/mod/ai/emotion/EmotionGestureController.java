package dev.aicompanion.mod.ai.emotion;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.util.Hand;

/**
 * Drives gesture animations for the companion: hand waves, head nods, and head shakes.
 */
public final class EmotionGestureController {
    private static final int WAVE_SWING_COUNT = 3;
    private static final int WAVE_INTERVAL = 6;
    private static final float NOD_PITCH_DELTA = 20.0F;
    private static final int NOD_DURATION = 10;
    private static final float SHAKE_YAW_DELTA = 25.0F;
    private static final int SHAKE_DURATION = 12;

    private GestureType activeGesture = GestureType.NONE;
    private int gestureTicksRemaining;
    private int gesturePhase;

    public enum GestureType {
        NONE, WAVE, NOD, SHAKE
    }

    public void startWave() {
        this.activeGesture = GestureType.WAVE;
        this.gestureTicksRemaining = WAVE_SWING_COUNT * WAVE_INTERVAL;
        this.gesturePhase = 0;
    }

    public void startNod() {
        this.activeGesture = GestureType.NOD;
        this.gestureTicksRemaining = NOD_DURATION;
        this.gesturePhase = 0;
    }

    public void startShake() {
        this.activeGesture = GestureType.SHAKE;
        this.gestureTicksRemaining = SHAKE_DURATION;
        this.gesturePhase = 0;
    }

    public void tick(CompanionEntity entity) {
        if (entity == null || this.activeGesture == GestureType.NONE) {
            return;
        }
        this.gestureTicksRemaining--;
        this.gesturePhase++;

        switch (this.activeGesture) {
            case WAVE -> tickWave(entity);
            case NOD -> tickNod(entity);
            case SHAKE -> tickShake(entity);
            default -> { /* no-op */ }
        }

        if (this.gestureTicksRemaining <= 0) {
            this.activeGesture = GestureType.NONE;
            this.gesturePhase = 0;
        }
    }

    private void tickWave(CompanionEntity entity) {
        if (this.gesturePhase % WAVE_INTERVAL == 0) {
            entity.swingHand(Hand.MAIN_HAND);
        }
    }

    private void tickNod(CompanionEntity entity) {
        // Oscillate pitch down and back
        float progress = (float) this.gesturePhase / NOD_DURATION;
        float pitchOffset = (float) Math.sin(progress * Math.PI * 2.0D) * NOD_PITCH_DELTA;
        entity.setPitch(entity.getPitch() + pitchOffset * 0.3F);
    }

    private void tickShake(CompanionEntity entity) {
        // Oscillate yaw left and right
        float progress = (float) this.gesturePhase / SHAKE_DURATION;
        float yawOffset = (float) Math.sin(progress * Math.PI * 4.0D) * SHAKE_YAW_DELTA;
        entity.setBodyYaw(entity.getBodyYaw() + yawOffset * 0.3F);
    }

    public GestureType getActiveGesture() {
        return this.activeGesture;
    }

    public boolean isActive() {
        return this.activeGesture != GestureType.NONE;
    }
}
