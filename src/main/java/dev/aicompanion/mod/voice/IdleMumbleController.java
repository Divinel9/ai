package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import java.util.Optional;

public final class IdleMumbleController {
    static final long MUMBLE_INTERVAL_TICKS = 300L;
    static final String STATUS_MUMBLE_BORED = "voice:mumble:bored";
    private long lastMumbleTick;

    public Optional<String> tick(EmotionState emotion, long currentTick) {
        if (!shouldMumble(emotion, currentTick)) {
            return Optional.empty();
        }
        this.lastMumbleTick = currentTick;
        return Optional.of(getMumbleStatusCode());
    }

    public boolean shouldMumble(EmotionState state, long idleTicks) {
        if (state != EmotionState.BORED) {
            return false;
        }
        return idleTicks - this.lastMumbleTick >= MUMBLE_INTERVAL_TICKS;
    }

    public String getMumbleStatusCode() {
        return STATUS_MUMBLE_BORED;
    }

    public String selectMumble(EmotionState emotion, long idleTicks) {
        return shouldMumble(emotion, idleTicks) ? STATUS_MUMBLE_BORED : "";
    }
}
