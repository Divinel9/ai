package dev.aicompanion.mod.memory.prediction;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PlayerRequestPredictor {
    private static final long RECENT_REQUEST_WINDOW = 24000L;

    private PlayerRequestPredictor() {
    }

    public static String predictRequest(List<String> recentRequests, String lastRequest, long timeSinceLastRequest) {
        if (recentRequests == null || recentRequests.size() < 2 || lastRequest == null || lastRequest.isBlank()) {
            return "";
        }
        if (timeSinceLastRequest > RECENT_REQUEST_WINDOW) {
            return "";
        }
        String normalizedLast = normalize(lastRequest);
        Map<String, Integer> nextCounts = new LinkedHashMap<>();
        for (int i = 0; i < recentRequests.size() - 1; i++) {
            if (normalize(recentRequests.get(i)).equals(normalizedLast)) {
                nextCounts.merge(normalize(recentRequests.get(i + 1)), 1, Integer::sum);
            }
        }
        return nextCounts.entrySet().stream()
            .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey)
            .orElse("");
    }

    private static String normalize(String request) {
        return request == null ? "" : request.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
