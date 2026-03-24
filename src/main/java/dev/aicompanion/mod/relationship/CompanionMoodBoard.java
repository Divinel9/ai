package dev.aicompanion.mod.relationship;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Companion's own preferences and mood board.
 * Tracks favorite biome, activity, liked/disliked mobs, and food preferences.
 */
public final class CompanionMoodBoard {
    private static final int MAX_ENTRIES = 30;

    private final Map<String, Integer> biomeExperience = new LinkedHashMap<>();
    private final Map<String, Integer> activityExperience = new LinkedHashMap<>();
    private final Map<String, Integer> mobOpinions = new LinkedHashMap<>();
    private final Map<String, Integer> foodPreference = new LinkedHashMap<>();

    public String recordBiomeVisit(String biomeId, int duration) {
        try {
            if (biomeId == null || biomeId.isBlank()) return "mood:error:no_biome";
            biomeExperience.merge(biomeId, duration, Integer::sum);
            return "mood:biome:" + biomeId;
        } catch (Exception e) {
            return "mood:error:" + e.getMessage();
        }
    }

    public String recordActivity(String activity) {
        try {
            if (activity == null || activity.isBlank()) return "mood:error:no_activity";
            activityExperience.merge(activity, 1, Integer::sum);
            return "mood:activity:" + activity;
        } catch (Exception e) {
            return "mood:error:" + e.getMessage();
        }
    }

    public String recordMobEncounter(String mobType, boolean positive) {
        try {
            if (mobType == null || mobType.isBlank()) return "mood:error:no_mob";
            int delta = positive ? 1 : -1;
            mobOpinions.merge(mobType, delta, Integer::sum);
            return "mood:mob:" + mobType + ":" + (positive ? "liked" : "disliked");
        } catch (Exception e) {
            return "mood:error:" + e.getMessage();
        }
    }

    public String recordFoodEaten(String foodId, boolean enjoyed) {
        try {
            if (foodId == null || foodId.isBlank()) return "mood:error:no_food";
            int delta = enjoyed ? 2 : -1;
            foodPreference.merge(foodId, delta, Integer::sum);
            return "mood:food:" + foodId + ":" + (enjoyed ? "enjoyed" : "disliked");
        } catch (Exception e) {
            return "mood:error:" + e.getMessage();
        }
    }

    public String favoriteBiome() {
        try {
            return topEntry(biomeExperience);
        } catch (Exception e) {
            return "unknown";
        }
    }

    public String favoriteActivity() {
        try {
            return topEntry(activityExperience);
        } catch (Exception e) {
            return "unknown";
        }
    }

    public List<String> likedMobs() {
        try {
            return mobOpinions.entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .map(Map.Entry::getKey)
                .toList();
        } catch (Exception e) {
            return List.of();
        }
    }

    public List<String> dislikedMobs() {
        try {
            return mobOpinions.entrySet().stream()
                .filter(e -> e.getValue() < 0)
                .map(Map.Entry::getKey)
                .toList();
        } catch (Exception e) {
            return List.of();
        }
    }

    public String favoriteFood() {
        try {
            return topEntry(foodPreference);
        } catch (Exception e) {
            return "unknown";
        }
    }

    public String statusCode() {
        return "mood:biome=" + favoriteBiome()
            + ":activity=" + favoriteActivity()
            + ":food=" + favoriteFood();
    }

    private String topEntry(Map<String, Integer> map) {
        if (map.isEmpty()) return "unknown";
        return map.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("unknown");
    }
}
