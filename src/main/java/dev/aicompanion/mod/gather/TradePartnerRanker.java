package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

final class TradePartnerRanker {
    static final int PARTNER_RANK_TOP = 1;

    List<String> rankPartners(List<String> villagerIds, Map<String, Integer> reputations) {
        List<String> safeVillagers = villagerIds == null ? List.of() : villagerIds;
        Map<String, Integer> safeReputation = reputations == null ? Map.of() : reputations;
        return safeVillagers.stream()
            .map(this::normalize)
            .sorted(Comparator
                .comparingInt((String villagerId) -> safeReputation.getOrDefault(villagerId, 0))
                .reversed()
                .thenComparing(java.util.Comparator.naturalOrder()))
            .toList();
    }

    String emitCode(List<String> rankedPartners) {
        List<String> safePartners = rankedPartners == null ? List.of() : rankedPartners;
        String top = safePartners.isEmpty() ? "none" : safePartners.getFirst();
        return "trade:partner_rank:top=" + top + ":count=" + safePartners.size() + ":rank=" + PARTNER_RANK_TOP;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
