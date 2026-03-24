package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.relationship.PlayerNameRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class PlayerMentionDetector {
    private PlayerMentionDetector() {
    }

    public static List<UUID> detectMentionedPlayers(String input, PlayerNameRegistry registry) {
        if (registry == null) {
            return List.of();
        }
        String normalized = input == null ? "" : input.toLowerCase(Locale.ROOT);
        List<UUID> matches = new ArrayList<>();
        for (UUID playerUuid : registry.allPlayers()) {
            registry.getName(playerUuid)
                .map(name -> name.toLowerCase(Locale.ROOT))
                .filter(name -> !name.isBlank() && normalized.contains(name))
                .ifPresent(ignored -> matches.add(playerUuid));
        }
        return List.copyOf(matches);
    }

    public static List<String> extractMentionedNames(String input, PlayerNameRegistry registry) {
        if (registry == null) {
            return List.of();
        }
        return detectMentionedPlayers(input, registry).stream()
            .map(playerUuid -> registry.getName(playerUuid).orElse(""))
            .filter(name -> !name.isBlank())
            .toList();
    }
}
