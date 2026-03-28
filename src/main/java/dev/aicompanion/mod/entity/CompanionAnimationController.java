package dev.aicompanion.mod.entity;

import java.util.Locale;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Main animation state machine.
 * States: IDLE, WALKING, RUNNING, COMBAT, MINING, BUILDING, SWIMMING, CLIMBING,
 * DANCING, SITTING, SLEEPING.
 * Transitions enforce minimum-duration cooldowns to prevent flickering.
 */
public final class CompanionAnimationController {

    public enum AnimationState {
        IDLE(0),
        WALKING(5),
        RUNNING(5),
        COMBAT(10),
        MINING(8),
        BUILDING(8),
        SWIMMING(4),
        CLIMBING(4),
        DANCING(20),
        SITTING(10),
        SLEEPING(40);

        private final int minDurationTicks;

        AnimationState(int minDurationTicks) {
            this.minDurationTicks = minDurationTicks;
        }

        public int minDurationTicks() {
            return this.minDurationTicks;
        }
    }

    private AnimationState current = AnimationState.IDLE;
    private int ticksInState;
    private int transitionCooldown;

    public void tick() {
        try {
            this.ticksInState++;
            if (this.transitionCooldown > 0) {
                this.transitionCooldown--;
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionAnimationController] Swallowed exception", ignored); // safety
        }
    }

    public boolean requestTransition(AnimationState target) {
        try {
            if (target == null || target == this.current) return false;
            if (this.transitionCooldown > 0) return false;
            if (this.ticksInState < this.current.minDurationTicks()) return false;
            this.current = target;
            this.ticksInState = 0;
            this.transitionCooldown = target.minDurationTicks();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean forceTransition(AnimationState target) {
        try {
            if (target == null) return false;
            this.current = target;
            this.ticksInState = 0;
            this.transitionCooldown = 0;
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public AnimationState current() {
        return this.current;
    }

    public int ticksInState() {
        return this.ticksInState;
    }

    public boolean isInCooldown() {
        return this.transitionCooldown > 0;
    }

    public float stateProgress(int expectedDuration) {
        if (expectedDuration <= 0) return 1.0F;
        return Math.min(1.0F, (float) this.ticksInState / expectedDuration);
    }

    public String statusCode() {
        return "animation:state=" + this.current.name().toLowerCase(Locale.ROOT)
                + ",ticks=" + this.ticksInState;
    }
}
