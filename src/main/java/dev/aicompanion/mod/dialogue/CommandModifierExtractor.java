package dev.aicompanion.mod.dialogue;

import java.util.List;
import java.util.Locale;

public final class CommandModifierExtractor {
    static final String MODIFIER_FAST = "modifier.fast";
    static final String MODIFIER_SLOW = "modifier.slow";
    static final String MODIFIER_CAREFUL = "modifier.careful";
    static final double FAST_SPEED_MULTIPLIER = 1.3D;
    static final double SLOW_SPEED_MULTIPLIER = 0.8D;
    static final double SLOW_ACCURACY_BONUS = 0.1D;
    static final double CAREFUL_SPEED_MULTIPLIER = 0.7D;
    static final double CAREFUL_ACCURACY_BONUS = 0.2D;
    private static final List<String> FAST_MARKERS = List.of("빨리", "서둘러", "신속히", "급하게");
    private static final List<String> SLOW_MARKERS = List.of("천천히", "느긋하게", "서두르지 말고");
    private static final List<String> CAREFUL_MARKERS = List.of("조심", "신중", "안전하게");

    public String extractModifier(String playerMessage) {
        String normalized = normalize(playerMessage);
        int fastIndex = findLastMatchIndex(normalized, FAST_MARKERS, RegistryLexicon.matchesModifierFast(normalized));
        int slowIndex = findLastMatchIndex(normalized, SLOW_MARKERS, RegistryLexicon.matchesModifierSlow(normalized));
        int carefulIndex = findLastMatchIndex(normalized, CAREFUL_MARKERS, RegistryLexicon.matchesModifierCareful(normalized));
        int strongestIndex = Math.max(fastIndex, Math.max(slowIndex, carefulIndex));
        if (strongestIndex < 0) {
            return "";
        }
        if (strongestIndex == carefulIndex) {
            return MODIFIER_CAREFUL;
        }
        if (strongestIndex == slowIndex) {
            return MODIFIER_SLOW;
        }
        return MODIFIER_FAST;
    }

    public ModifierProfile applyModifier(String modifier) {
        return switch (modifier == null ? "" : modifier) {
            case MODIFIER_FAST -> new ModifierProfile(FAST_SPEED_MULTIPLIER, 0.0D);
            case MODIFIER_CAREFUL -> new ModifierProfile(CAREFUL_SPEED_MULTIPLIER, CAREFUL_ACCURACY_BONUS);
            case MODIFIER_SLOW -> new ModifierProfile(SLOW_SPEED_MULTIPLIER, SLOW_ACCURACY_BONUS);
            default -> new ModifierProfile(1.0D, 0.0D);
        };
    }

    private static int findLastMatchIndex(String normalized, List<String> markers, boolean registryMatched) {
        if (normalized.isBlank() || (!registryMatched && (markers == null || markers.isEmpty()))) {
            return -1;
        }
        int lastMatchIndex = -1;
        if (markers != null) {
            for (String marker : markers) {
                if (marker == null || marker.isBlank()) {
                    continue;
                }
                int markerIndex = normalized.lastIndexOf(marker);
                if (markerIndex > lastMatchIndex) {
                    lastMatchIndex = markerIndex;
                }
            }
        }
        return lastMatchIndex;
    }

    private static String normalize(String playerMessage) {
        if (playerMessage == null) {
            return "";
        }
        return playerMessage.toLowerCase(Locale.ROOT)
            .replace(",", " ")
            .replace(".", " ")
            .replace("!", " ")
            .replace("?", " ")
            .replaceAll("\\s+", " ")
            .trim();
    }

    public record ModifierProfile(double speedMultiplier, double accuracyBonus) {
    }
}
