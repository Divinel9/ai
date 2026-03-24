package dev.aicompanion.mod.observation;

import java.util.LinkedHashMap;
import java.util.Map;

public final class GatheringPatternObserver {
    private final Map<String, Integer> gatherCounts = new LinkedHashMap<>();
    private int totalGathered;
    private int miningActions;
    private int woodcuttingActions;
    private int farmingActions;

    public String observe(String itemId, String gatherType) {
        try {
            if (itemId == null || itemId.isBlank()) {
                return statusCode("idle");
            }
            String normalized = ObservationAdapterSupport.normalizeToken(itemId);
            this.gatherCounts.merge(normalized, 1, Integer::sum);
            this.totalGathered++;
            if (gatherType != null) {
                switch (gatherType.toLowerCase(java.util.Locale.ROOT)) {
                    case "mining" -> this.miningActions++;
                    case "woodcutting" -> this.woodcuttingActions++;
                    case "farming" -> this.farmingActions++;
                    default -> { /* other types */ }
                }
            }
            return statusCode("gathered");
        } catch (Exception e) {
            return statusCode("error");
        }
    }

    public String getMostGathered() {
        return ObservationAdapterSupport.dominantKey(this.gatherCounts);
    }

    public String detectMiningStyle() {
        if (this.totalGathered == 0) {
            return "unknown";
        }
        if (this.miningActions > this.woodcuttingActions && this.miningActions > this.farmingActions) {
            return "miner";
        }
        if (this.woodcuttingActions > this.miningActions) {
            return "lumberjack";
        }
        if (this.farmingActions > this.miningActions) {
            return "farmer";
        }
        return "mixed";
    }

    public int getTotalGathered() {
        return this.totalGathered;
    }

    public String statusCode(String state) {
        return "observation:gathering_pattern:state=" + state
            + ":style=" + detectMiningStyle()
            + ":most_gathered=" + getMostGathered()
            + ":total=" + this.totalGathered;
    }
}
