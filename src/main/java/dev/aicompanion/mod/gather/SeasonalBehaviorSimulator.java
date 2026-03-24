package dev.aicompanion.mod.gather;

public final class SeasonalBehaviorSimulator {
    static final String SEASON_SPRING = "season.spring";
    static final String SEASON_SUMMER = "season.summer";
    static final String SEASON_AUTUMN = "season.autumn";
    static final String SEASON_WINTER = "season.winter";
    static final long SEASON_LENGTH_TICKS = 168000L;
    static final String BEHAVIOR_SPRING = "behavior.farm";
    static final String BEHAVIOR_SUMMER = "behavior.build";
    static final String BEHAVIOR_AUTUMN = "behavior.harvest";
    static final String BEHAVIOR_WINTER = "behavior.indoor";

    private SeasonalBehaviorSimulator() {
    }

    public static String detectSeason(String biomeId, long worldAge) {
        long seasonIndex = Math.floorMod(worldAge / SEASON_LENGTH_TICKS, 4L);
        return switch ((int) seasonIndex) {
            case 0 -> SEASON_SPRING;
            case 1 -> SEASON_SUMMER;
            case 2 -> SEASON_AUTUMN;
            default -> SEASON_WINTER;
        };
    }

    public static String getSeasonalBehavior(String season) {
        if (SEASON_SPRING.equals(season)) {
            return BEHAVIOR_SPRING;
        }
        if (SEASON_SUMMER.equals(season)) {
            return BEHAVIOR_SUMMER;
        }
        if (SEASON_AUTUMN.equals(season)) {
            return BEHAVIOR_AUTUMN;
        }
        return BEHAVIOR_WINTER;
    }
}
