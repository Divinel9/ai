package dev.aicompanion.mod.entity;

import java.util.Locale;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Body posture management.
 * Postures: STANDING, CROUCHING, PRONE, LEANING.
 * Affects hitbox height factor and visual appearance.
 */
public final class CompanionPostureController {

    public enum Posture {
        STANDING(1.0F),
        CROUCHING(0.75F),
        PRONE(0.4F),
        LEANING(0.9F);

        private final float heightFactor;

        Posture(float heightFactor) {
            this.heightFactor = heightFactor;
        }

        public float heightFactor() {
            return this.heightFactor;
        }
    }

    private Posture current = Posture.STANDING;
    private int transitionTicks;
    private static final int TRANSITION_DURATION = 6;

    public void setPosture(Posture posture) {
        try {
            if (posture == null || posture == this.current) return;
            this.current = posture;
            this.transitionTicks = TRANSITION_DURATION;
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionPostureController] Swallowed exception", ignored); // safety
        }
    }

    public void tick() {
        try {
            if (this.transitionTicks > 0) {
                this.transitionTicks--;
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionPostureController] Swallowed exception", ignored); // safety
        }
    }

    public Posture current() {
        return this.current;
    }

    public boolean isTransitioning() {
        return this.transitionTicks > 0;
    }

    public float heightFactor() {
        return this.current.heightFactor();
    }

    public float transitionProgress() {
        if (this.transitionTicks <= 0) return 1.0F;
        return 1.0F - ((float) this.transitionTicks / TRANSITION_DURATION);
    }

    public String statusCode() {
        return "posture:state=" + this.current.name().toLowerCase(Locale.ROOT)
                + ",transitioning=" + isTransitioning();
    }
}
