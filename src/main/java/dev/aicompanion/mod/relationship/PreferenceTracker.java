package dev.aicompanion.mod.relationship;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tracks player preferences: favorite biome, activity, item.
 * Adapts suggestions based on observed patterns.
 */
public final class PreferenceTracker {
    private static final int MAX_TRACKED_ENTRIES = 50;

    private final Map<String, Integer> biomeTime = new LinkedHashMap<>();
    private final Map<String, Integer> activityCount = new LinkedHashMap<>();
    private final Map<String, Integer> itemGatherCount = new LinkedHashMap<>();

    public String recordBiomeTime(String biomeId, int ticks) {
        try {
            if (biomeId == null || biomeId.isBlank() || ticks <= 0) {
                return "preference:error:invalid_input";
            }
            biomeTime.merge(biomeId, ticks, Integer::sum);
            trimMap(biomeTime);
            return "preference:biome:recorded:" + biomeId;
        } catch (Exception e) {
            return "preference:error:" + e.getMessage();
        }
    }

    public String recordActivity(String activityType) {
        try {
            if (activityType == null || activityType.isBlank()) {
                return "preference:error:no_activity";
            }
            activityCount.merge(activityType, 1, Integer::sum);
            trimMap(activityCount);
            return "preference:activity:recorded:" + activityType;
        } catch (Exception e) {
            return "preference:error:" + e.getMessage();
        }
    }

    public String recordItemGathered(String itemId, int count) {
        try {
            if (itemId == null || itemId.isBlank() || count <= 0) {
                return "preference:error:invalid_item";
            }
            itemGatherCount.merge(itemId, count, Integer::sum);
            trimMap(itemGatherCount);
            return "preference:item:recorded:" + itemId;
        } catch (Exception e) {
            return "preference:error:" + e.getMessage();
        }
    }

    public String favoriteBiome() {
        try {
            return topEntry(biomeTime);
        } catch (Exception e) {
            return "unknown";
        }
    }

    public String favoriteActivity() {
        try {
            return topEntry(activityCount);
        } catch (Exception e) {
            return "unknown";
        }
    }

    public String favoriteItem() {
        try {
            return topEntry(itemGatherCount);
        } catch (Exception e) {
            return "unknown";
        }
    }

    public String suggestActivity() {
        try {
            String fav = favoriteActivity();
            if ("unknown".equals(fav)) return "preference:suggest:explore";
            return "preference:suggest:" + fav;
        } catch (Exception e) {
            return "preference:suggest:explore";
        }
    }

    public String statusCode() {
        return "preference:biome=" + favoriteBiome()
            + ":activity=" + favoriteActivity()
            + ":item=" + favoriteItem();
    }

    private String topEntry(Map<String, Integer> map) {
        if (map.isEmpty()) return "unknown";
        return map.entrySet().stream()
            .max(Comparator.comparingInt(Map.Entry::getValue))
            .map(Map.Entry::getKey)
            .orElse("unknown");
    }

    private void trimMap(Map<String, Integer> map) {
        while (map.size() > MAX_TRACKED_ENTRIES) {
            String oldest = map.keySet().iterator().next();
            map.remove(oldest);
        }
    }
}
