package dev.aicompanion.mod.gather;

import java.util.Locale;

final class FarmingSeasonalPlanner {
    record SeasonalPlan(String season, String cropType, String strategy) {}

    SeasonalPlan plan(long worldTick, String cropType, boolean foodShortage, boolean tradePriority) {
        String season = season(worldTick);
        String normalizedCrop = cropType == null || cropType.isBlank() ? "wheat" : cropType.toLowerCase(Locale.ROOT);
        if ("winter".equals(season)) {
            return new SeasonalPlan(season, "beetroot", "recover");
        }
        if (foodShortage) {
            return new SeasonalPlan(season, "potato", "food_buffer");
        }
        if (tradePriority) {
            return new SeasonalPlan(season, "carrot", "trade_cycle");
        }
        return new SeasonalPlan(season, normalizedCrop, "steady");
    }

    String emitCode(SeasonalPlan plan) {
        SeasonalPlan resolved = plan == null ? new SeasonalPlan("spring", "wheat", "steady") : plan;
        return "farm:season_plan:season=" + resolved.season()
            + ":crop=" + resolved.cropType()
            + ":mode=" + resolved.strategy();
    }

    private String season(long worldTick) {
        long day = Math.floorMod(worldTick, 96000L) / 24000L;
        return switch ((int) day) {
            case 0 -> "spring";
            case 1 -> "summer";
            case 2 -> "autumn";
            default -> "winter";
        };
    }
}
