package dev.aicompanion.mod.entity;

import java.util.Locale;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Emote expressions triggered by dialogue or events.
 * Supports: WAVE, NOD, SHAKE_HEAD, POINT, CHEER, CRY, SHRUG.
 */
public final class CompanionEmoteSystem {

    public enum Emote {
        NONE(0),
        WAVE(30),
        NOD(15),
        SHAKE_HEAD(20),
        POINT(25),
        CHEER(40),
        CRY(60),
        SHRUG(20);

        private final int durationTicks;

        Emote(int durationTicks) {
            this.durationTicks = durationTicks;
        }

        public int durationTicks() {
            return this.durationTicks;
        }
    }

    private Emote active = Emote.NONE;
    private int remainingTicks;

    public void trigger(Emote emote) {
        try {
            if (emote == null || emote == Emote.NONE) return;
            this.active = emote;
            this.remainingTicks = emote.durationTicks();
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionEmoteSystem] Swallowed exception", ignored); // safety
        }
    }

    public void tick() {
        try {
            if (this.remainingTicks > 0) {
                this.remainingTicks--;
                if (this.remainingTicks <= 0) {
                    this.active = Emote.NONE;
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionEmoteSystem] Swallowed exception", ignored); // safety
        }
    }

    public boolean isPlaying() {
        return this.active != Emote.NONE && this.remainingTicks > 0;
    }

    public Emote active() {
        return this.active;
    }

    public int remainingTicks() {
        return this.remainingTicks;
    }

    public float progress() {
        if (this.active == Emote.NONE || this.active.durationTicks() <= 0) return 0.0F;
        return 1.0F - ((float) this.remainingTicks / this.active.durationTicks());
    }

    public void cancel() {
        this.active = Emote.NONE;
        this.remainingTicks = 0;
    }

    public String statusCode() {
        return "emote:active=" + this.active.name().toLowerCase(Locale.ROOT)
                + ",remaining=" + this.remainingTicks;
    }
}
