package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class TradeMerchantRelationship {
    static final double TRADE_RELATIONSHIP_BOOST = 0.05D;
    static final double CURE_RELATIONSHIP_BOOST = 0.5D;
    static final double PROTECT_RELATIONSHIP_BOOST = 0.3D;
    static final double MAX_RELATIONSHIP = 1.0D;
    static final int REPUTATION_MAX = 100;
    static final int RELATIONSHIP_TRUSTED = 80;

    private final Map<String, Integer> affinityByMerchant = new HashMap<>();
    private final Map<String, Integer> reputationByMerchant = new HashMap<>();

    int record(String merchantId, boolean success) {
        String key = normalize(merchantId);
        int delta = success ? 2 : -1;
        int updated = Math.max(-10, Math.min(10, this.affinityByMerchant.getOrDefault(key, 0) + delta));
        this.affinityByMerchant.put(key, updated);
        return updated;
    }

    String emitCode(String merchantId) {
        String key = normalize(merchantId);
        return "trade:relationship:merchant=" + key + ":affinity=" + this.affinityByMerchant.getOrDefault(key, 0);
    }

    int recordReputation(String villagerId, int change) {
        String key = normalize(villagerId);
        int updated = Math.max(0, Math.min(REPUTATION_MAX, this.reputationByMerchant.getOrDefault(key, 0) + change));
        this.reputationByMerchant.put(key, updated);
        return updated;
    }

    int getReputation(String villagerId) {
        return this.reputationByMerchant.getOrDefault(normalize(villagerId), 0);
    }

    double score(String villagerId, boolean cured, boolean protectedMerchant) {
        String key = normalize(villagerId);
        double score = Math.min(1.0D, Math.max(0, getReputation(villagerId)) / (double) REPUTATION_MAX);
        score += Math.max(-10, this.affinityByMerchant.getOrDefault(key, 0)) / 20.0D;
        if (cured) {
            score += CURE_RELATIONSHIP_BOOST;
        }
        if (protectedMerchant) {
            score += PROTECT_RELATIONSHIP_BOOST;
        }
        return Math.max(0.0D, Math.min(MAX_RELATIONSHIP, score + TRADE_RELATIONSHIP_BOOST));
    }

    Map<String, String> buildRelationshipMap(List<String> villagerIds) {
        Map<String, String> relationships = new HashMap<>();
        if (villagerIds == null) {
            return relationships;
        }
        for (String villagerId : villagerIds) {
            int reputation = getReputation(villagerId);
            String grade = reputation >= RELATIONSHIP_TRUSTED ? "trusted" : reputation >= 40 ? "known" : "new";
            relationships.put(normalize(villagerId), grade);
        }
        return relationships;
    }

    String emitReputationCode(String villagerId) {
        return "trade:reputation:merchant=" + normalize(villagerId) + ":value=" + getReputation(villagerId);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
