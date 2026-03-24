package dev.aicompanion.mod.ai.emotion;

import java.util.Optional;

public final class HostileDetectionTrigger {
    static final int OVERWHELMING_HOSTILE_COUNT = 3;

    public Optional<EmotionState> evaluate(int hostileCount) {
        return checkHostilePresence(hostileCount);
    }

    public Optional<EmotionState> checkHostilePresence(int nearbyHostileCount) {
        return nearbyHostileCount > 0 ? Optional.of(EmotionState.ALERT) : Optional.empty();
    }

    public Optional<EmotionState> checkOverwhelmingHostiles(int nearbyHostileCount) {
        return nearbyHostileCount >= OVERWHELMING_HOSTILE_COUNT ? Optional.of(EmotionState.AFRAID) : Optional.empty();
    }
}
