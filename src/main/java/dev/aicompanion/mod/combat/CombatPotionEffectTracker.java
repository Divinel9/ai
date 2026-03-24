package dev.aicompanion.mod.combat;

import java.util.HashMap;
import java.util.Map;

public final class CombatPotionEffectTracker {
    private final Map<String, PotionStatus> activeEffects = new HashMap<>();

    public PotionStatus record(String effectId, int amplifier, long expiresAtTick) {
        PotionStatus status = new PotionStatus(effectId == null ? "unknown" : effectId, amplifier, expiresAtTick);
        this.activeEffects.put(status.effectId(), status);
        return status;
    }

    public Map<String, PotionStatus> snapshot(long currentTick) {
        this.activeEffects.entrySet().removeIf(entry -> currentTick >= entry.getValue().expiresAtTick());
        return Map.copyOf(this.activeEffects);
    }

    public record PotionStatus(String effectId, int amplifier, long expiresAtTick) {
    }
}
