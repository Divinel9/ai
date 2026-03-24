package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

import java.util.List;

/**
 * Adjust plans based on time of day.
 * Morning = gather. Afternoon = build. Evening = organize. Night = guard/sleep.
 */
public final class TimeBasedPlanner {

    private static final long MORNING_START = 0L;
    private static final long AFTERNOON_START = 6000L;
    private static final long EVENING_START = 11000L;
    private static final long NIGHT_START = 13000L;
    private static final long DAY_LENGTH = 24000L;
    private static final int PLAN_INTERVAL = 200;

    private static final List<String> MORNING_ACTIVITIES = List.of(
        "gather_resources", "mine_ores", "chop_wood", "collect_food"
    );
    private static final List<String> AFTERNOON_ACTIVITIES = List.of(
        "build_structures", "craft_items", "farm", "breed_animals"
    );
    private static final List<String> EVENING_ACTIVITIES = List.of(
        "organize_storage", "sort_inventory", "cook_food", "repair_tools"
    );
    private static final List<String> NIGHT_ACTIVITIES = List.of(
        "guard_area", "sleep", "stay_near_base", "patrol_perimeter"
    );

    private int cooldown;
    private TimePeriod currentPeriod = TimePeriod.MORNING;
    private String currentPlan = "gather";

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) {
                this.cooldown--;
                return;
            }
            this.cooldown = PLAN_INTERVAL;

            long timeOfDay = companion.getWorld().getTimeOfDay() % DAY_LENGTH;
            TimePeriod period = getPeriod(timeOfDay);

            if (period != this.currentPeriod) {
                this.currentPeriod = period;
                this.currentPlan = planForPeriod(period);
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "time_plan:" + period.name().toLowerCase() + ":" + this.currentPlan);
            }
        } catch (Exception e) {
            this.cooldown = PLAN_INTERVAL;
        }
    }

    public String evaluate(CompanionEntity companion) {
        try {
            long timeOfDay = companion.getWorld().getTimeOfDay() % DAY_LENGTH;
            this.currentPeriod = getPeriod(timeOfDay);
            this.currentPlan = planForPeriod(this.currentPeriod);

            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "time_plan:" + this.currentPeriod.name().toLowerCase() + ":" + this.currentPlan);
            return "time_plan:" + this.currentPlan;
        } catch (Exception e) {
            return "time_plan:error";
        }
    }

    private TimePeriod getPeriod(long timeOfDay) {
        if (timeOfDay >= NIGHT_START) return TimePeriod.NIGHT;
        if (timeOfDay >= EVENING_START) return TimePeriod.EVENING;
        if (timeOfDay >= AFTERNOON_START) return TimePeriod.AFTERNOON;
        return TimePeriod.MORNING;
    }

    private String planForPeriod(TimePeriod period) {
        return switch (period) {
            case MORNING -> "gather";
            case AFTERNOON -> "build";
            case EVENING -> "organize";
            case NIGHT -> "guard";
        };
    }

    public List<String> getSuggestedActivities() {
        return switch (this.currentPeriod) {
            case MORNING -> MORNING_ACTIVITIES;
            case AFTERNOON -> AFTERNOON_ACTIVITIES;
            case EVENING -> EVENING_ACTIVITIES;
            case NIGHT -> NIGHT_ACTIVITIES;
        };
    }

    public TimePeriod getCurrentPeriod() {
        return this.currentPeriod;
    }

    public String getCurrentPlan() {
        return this.currentPlan;
    }

    public boolean isDaytime() {
        return this.currentPeriod == TimePeriod.MORNING || this.currentPeriod == TimePeriod.AFTERNOON;
    }

    public enum TimePeriod {
        MORNING,
        AFTERNOON,
        EVENING,
        NIGHT
    }
}
