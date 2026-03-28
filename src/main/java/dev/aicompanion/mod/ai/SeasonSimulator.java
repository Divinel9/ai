package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Simulate seasons based on game time.
 * Spring: farming focus, Summer: exploration, Fall: harvest, Winter: shelter/survival.
 */
public final class SeasonSimulator {
    private static final int CHECK_INTERVAL = 2400;
    private static final long SEASON_LENGTH_TICKS = 24000L * 7;

    private int cooldown;
    private String lastSeason = "";

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) { this.cooldown--; return; }
            this.cooldown = CHECK_INTERVAL;

            String season = computeSeason(companion.getWorld().getTimeOfDay());

            if (!season.equals(this.lastSeason) && !this.lastSeason.isEmpty()) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "season:changed:" + season);
            }

            switch (season) {
                case "spring" -> companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "season:spring:farming_focus");
                case "summer" -> companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "season:summer:exploration_focus");
                case "fall" -> companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "season:fall:harvest_focus");
                case "winter" -> companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "season:winter:shelter_survival_focus");
            }

            this.lastSeason = season;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[SeasonSimulator] Swallowed exception", e); // Silently recover
        }
    }

    private String computeSeason(long totalTime) {
        long cycle = totalTime % (SEASON_LENGTH_TICKS * 4);
        if (cycle < SEASON_LENGTH_TICKS) return "spring";
        if (cycle < SEASON_LENGTH_TICKS * 2) return "summer";
        if (cycle < SEASON_LENGTH_TICKS * 3) return "fall";
        return "winter";
    }

    public String getCurrentSeason() {
        return this.lastSeason.isEmpty() ? "spring" : this.lastSeason;
    }
}
