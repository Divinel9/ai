package dev.aicompanion.mod.dialogue;

import java.util.Map;

public final class LoreKnowledgeBase {
    private static final Map<String, String> LORE = Map.of(
        "end", "lore:end:ancient_ruins",
        "nether", "lore:nether:forgotten_paths",
        "warden", "lore:warden:deep_dark_echoes",
        "villager", "lore:villager:trading_society"
    );

    public LoreEntry lookup(String topic) {
        String key = topic == null || topic.isBlank() ? "unknown" : topic.trim().toLowerCase();
        String message = LORE.getOrDefault(key, "lore:generic:survival_world");
        return new LoreEntry(key, message, !message.equals("lore:generic:survival_world"));
    }

    public record LoreEntry(String topic, String message, boolean specific) {
    }
}
