package dev.aicompanion.mod.dialogue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class IncompleteSentenceHandler {
    private static final long DEFAULT_TTL_MS = 30_000L;
    static final double INCOMPLETE_CONFIDENCE_THRESHOLD = 0.3D;

    private final ConcurrentMap<UUID, CachedIntent> lastSuccessfulIntentByPlayer = new ConcurrentHashMap<>();
    private final CommandCompletionSuggester commandCompletionSuggester = new CommandCompletionSuggester();

    private static final List<String> TRAILING_MARKERS = RegistryLexicon.getIncompleteSentenceTrailingMarkers();

    public static boolean isIncomplete(String text) {
        String normalized = text == null ? "" : text.trim();
        if (normalized.isBlank()) {
            return false;
        }
        int tokenCount = normalized.split("\\s+").length;
        if (tokenCount > 5) return false;
        for (String marker : TRAILING_MARKERS) {
            if (normalized.contains(marker) || normalized.endsWith(marker)) {
                return true;
            }
        }
        return tokenCount <= 3 && (normalized.contains("...") || RegistryLexicon.matchesIncompleteSentenceEnding(normalized));
    }

    public Optional<DialogueIntent> recoverFromContext(UUID playerUuid, long nowMs) {
        if (playerUuid == null) {
            return Optional.empty();
        }
        CachedIntent cached = this.lastSuccessfulIntentByPlayer.get(playerUuid);
        if (cached == null || nowMs < cached.recordedAtMs() || nowMs - cached.recordedAtMs() > DEFAULT_TTL_MS) {
            return Optional.empty();
        }
        return Optional.of(cached.intent());
    }

    public void recordSuccess(UUID playerUuid, DialogueIntent intent, long nowMs) {
        if (playerUuid == null || intent == null || intent.clarificationRequired() || intent.unsupportedReason().isPresent()) {
            return;
        }
        this.lastSuccessfulIntentByPlayer.put(playerUuid, new CachedIntent(intent, nowMs));
    }

    public String handleIncomplete(String partialMessage, java.util.List<String> conversationHistory) {
        String normalized = partialMessage == null ? "" : partialMessage.trim();
        if (!isIncomplete(normalized)) {
            return "";
        }
        String suggestion = this.commandCompletionSuggester.suggestCompletion(normalized, conversationHistory == null ? java.util.List.of() : conversationHistory)
            .stream()
            .findFirst()
            .orElse(conversationHistory == null || conversationHistory.isEmpty() ? "nlu.incomplete.no_context" : conversationHistory.get(conversationHistory.size() - 1));
        return "nlu.incomplete:context=" + suggestion.replace(' ', '_');
    }

    private record CachedIntent(DialogueIntent intent, long recordedAtMs) {
    }
}
