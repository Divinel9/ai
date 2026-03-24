package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.dialogue.RegistryLexicon;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class ImplicitIntentInferrer {
    private static final Map<String, String> IMPLICIT_MAP = RegistryLexicon.getImplicitIntentMap();
    private static final double BASE_CONFIDENCE = 0.6D;
    static final String IMPLICIT_MINING_ASSIST = "implicit.mining_assist";
    static final String IMPLICIT_COMBAT_ASSIST = "implicit.combat_assist";
    static final double IMPLICIT_TRUST_THRESHOLD = 60.0D;
    static final double CONFIRM_THRESHOLD = 0.5D;
    static final double AUTO_EXECUTE_THRESHOLD = 0.8D;

    public Optional<String> infer(String input, Map<String, String> context) {
        if (input == null || input.isBlank() || isExplicitCommand(input)) {
            return Optional.empty();
        }
        String normalized = input.toLowerCase(Locale.ROOT);
        return IMPLICIT_MAP.entrySet().stream()
            .filter(entry -> normalized.contains(entry.getKey()))
            .map(Map.Entry::getValue)
            .findFirst();
    }

    public double getConfidence(String input) {
        if (input == null || input.isBlank()) {
            return 0.0D;
        }
        return IMPLICIT_MAP.keySet().stream().anyMatch(input::contains) ? BASE_CONFIDENCE : 0.0D;
    }

    private boolean isExplicitCommand(String input) {
        return RegistryLexicon.getExplicitCommandMarkers().stream().anyMatch(input::contains);
    }

    public Optional<String> inferFromPlayerActivity(String playerActivity, double trustLevel) {
        if (playerActivity == null || playerActivity.isBlank() || trustLevel < IMPLICIT_TRUST_THRESHOLD) {
            return Optional.empty();
        }
        String normalized = playerActivity.toLowerCase(Locale.ROOT);
        if (RegistryLexicon.matchesImplicitMining(normalized)) {
            return Optional.of(IMPLICIT_MINING_ASSIST);
        }
        if (RegistryLexicon.matchesImplicitCombat(normalized)) {
            return Optional.of(IMPLICIT_COMBAT_ASSIST);
        }
        return Optional.empty();
    }

    public boolean shouldConfirmImplicit(double confidence, double trustLevel) {
        if (confidence >= AUTO_EXECUTE_THRESHOLD && trustLevel >= IMPLICIT_TRUST_THRESHOLD) {
            return false;
        }
        return confidence < CONFIRM_THRESHOLD || trustLevel < IMPLICIT_TRUST_THRESHOLD;
    }
}
