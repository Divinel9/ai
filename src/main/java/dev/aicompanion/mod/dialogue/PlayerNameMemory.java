package dev.aicompanion.mod.dialogue;

import java.util.HashMap;
import java.util.Map;

public final class PlayerNameMemory {
    private final Map<String, StoredName> namesByPlayerId = new HashMap<>();

    public NameProfile remember(String playerId, String observedName, int trustLevel) {
        String key = normalize(playerId == null || playerId.isBlank() ? observedName : playerId);
        String canonical = sanitizeName(observedName);
        StoredName stored = this.namesByPlayerId.compute(key, (unused, previous) -> {
            int encounters = previous == null ? 1 : previous.encounters() + 1;
            return new StoredName(canonical, encounters, Math.max(0, trustLevel));
        });
        return new NameProfile(stored.name(), resolveAddress(stored.name(), trustLevel), trustLevel >= 60);
    }

    public NameProfile recall(String playerId) {
        StoredName stored = this.namesByPlayerId.get(normalize(playerId));
        if (stored == null) {
            return new NameProfile("player", "player", false);
        }
        return new NameProfile(stored.name(), resolveAddress(stored.name(), stored.trustLevel()), stored.trustLevel() >= 60);
    }

    private String resolveAddress(String canonical, int trustLevel) {
        if (canonical.isBlank()) {
            return "player";
        }
        if (trustLevel >= 80) {
            return canonical;
        }
        String[] parts = canonical.split("\\s+");
        return parts[0];
    }

    private String sanitizeName(String observedName) {
        if (observedName == null || observedName.isBlank()) {
            return "player";
        }
        return observedName.trim();
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "player";
        }
        return value.trim().toLowerCase();
    }

    private record StoredName(String name, int encounters, int trustLevel) {
    }

    public record NameProfile(String canonicalName, String addressForm, boolean familiar) {
    }
}
