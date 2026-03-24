package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

import java.util.List;

/**
 * Adjust plans based on weather.
 * Rain = indoor activities. Clear = outdoor. Thunder = shelter.
 */
public final class WeatherBasedPlanner {

    private static final int PLAN_INTERVAL = 200;
    private static final List<String> INDOOR_ACTIVITIES = List.of(
        "organize_storage", "craft_items", "sort_inventory", "repair_tools", "cook_food"
    );
    private static final List<String> OUTDOOR_ACTIVITIES = List.of(
        "gather_resources", "explore", "farm", "mine", "patrol"
    );
    private static final List<String> SHELTER_ACTIVITIES = List.of(
        "seek_shelter", "guard_base", "rest", "plan_next"
    );

    private int cooldown;
    private String currentPlan = "";
    private String currentWeather = "clear";

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) {
                this.cooldown--;
                return;
            }
            this.cooldown = PLAN_INTERVAL;

            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            if (snapshot == null) {
                return;
            }

            String weather = snapshot.weather();
            if (weather == null) weather = "clear";

            if (!weather.equals(this.currentWeather)) {
                this.currentWeather = weather;
                this.currentPlan = planForWeather(weather);
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "weather_plan:" + weather + ":" + this.currentPlan);
            }
        } catch (Exception e) {
            this.cooldown = PLAN_INTERVAL;
        }
    }

    public String evaluate(CompanionEntity companion) {
        try {
            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            if (snapshot == null) {
                return "weather_plan:no_snapshot";
            }

            String weather = snapshot.weather();
            if (weather == null) weather = "clear";

            this.currentPlan = planForWeather(weather);
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "weather_plan:" + weather + ":" + this.currentPlan);
            return "weather_plan:" + this.currentPlan;
        } catch (Exception e) {
            return "weather_plan:error";
        }
    }

    private String planForWeather(String weather) {
        return switch (weather.toLowerCase()) {
            case "thunder" -> "shelter";
            case "rain" -> "indoor";
            case "clear" -> "outdoor";
            default -> "outdoor";
        };
    }

    public List<String> getSuggestedActivities() {
        return switch (this.currentPlan) {
            case "shelter" -> SHELTER_ACTIVITIES;
            case "indoor" -> INDOOR_ACTIVITIES;
            case "outdoor" -> OUTDOOR_ACTIVITIES;
            default -> OUTDOOR_ACTIVITIES;
        };
    }

    public boolean isOutdoorSafe() {
        return "clear".equalsIgnoreCase(this.currentWeather);
    }

    public String getCurrentPlan() {
        return this.currentPlan;
    }

    public String getCurrentWeather() {
        return this.currentWeather;
    }
}
