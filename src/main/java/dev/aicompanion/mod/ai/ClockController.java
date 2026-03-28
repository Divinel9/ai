package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Use clock: report current game time, estimate time until sunset/sunrise,
 * schedule activities based on time.
 */
public final class ClockController {
    private static final int CHECK_INTERVAL = 400;
    private static final long SUNRISE = 0L;
    private static final long NOON = 6000L;
    private static final long SUNSET = 12000L;
    private static final long MIDNIGHT = 18000L;
    private static final long DAY_LENGTH = 24000L;

    private int cooldown;

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) { this.cooldown--; return; }
            this.cooldown = CHECK_INTERVAL;

            if (companion.getWorld().isClient()) return;

            ItemStack mainHand = companion.getMainHandStack();
            if (!mainHand.isOf(Items.CLOCK)) return;

            long timeOfDay = companion.getWorld().getTimeOfDay() % DAY_LENGTH;
            String period = getTimePeriod(timeOfDay);
            long ticksUntilSunset = timeOfDay < SUNSET ? (SUNSET - timeOfDay) : (DAY_LENGTH - timeOfDay + SUNSET);
            long ticksUntilSunrise = timeOfDay < DAY_LENGTH ? (DAY_LENGTH - timeOfDay) : 0;
            if (timeOfDay >= SUNRISE && timeOfDay < SUNSET) {
                ticksUntilSunrise = DAY_LENGTH - timeOfDay;
            }

            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "clock:time:" + timeOfDay + ":period=" + period
                + ":sunset_in=" + ticksUntilSunset);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[ClockController] Swallowed exception", e); // Silently recover
        }
    }

    public String execute(CompanionEntity companion) {
        try {
            if (companion.getWorld().isClient()) return "error:client_side";

            long timeOfDay = companion.getWorld().getTimeOfDay() % DAY_LENGTH;
            String period = getTimePeriod(timeOfDay);
            long ticksUntilSunset = timeOfDay < SUNSET ? (SUNSET - timeOfDay) : (DAY_LENGTH - timeOfDay + SUNSET);

            return "clock:time=" + timeOfDay + ":period=" + period
                + ":sunset_in=" + ticksUntilSunset;
        } catch (Exception e) {
            return "error:clock_failed";
        }
    }

    private String getTimePeriod(long timeOfDay) {
        if (timeOfDay < 6000L) return "morning";
        if (timeOfDay < 12000L) return "afternoon";
        if (timeOfDay < 13000L) return "dusk";
        if (timeOfDay < 23000L) return "night";
        return "dawn";
    }

    public long getTicksUntilSunset(CompanionEntity companion) {
        long timeOfDay = companion.getWorld().getTimeOfDay() % DAY_LENGTH;
        return timeOfDay < SUNSET ? (SUNSET - timeOfDay) : (DAY_LENGTH - timeOfDay + SUNSET);
    }

    public long getTicksUntilSunrise(CompanionEntity companion) {
        long timeOfDay = companion.getWorld().getTimeOfDay() % DAY_LENGTH;
        if (timeOfDay >= SUNSET) return DAY_LENGTH - timeOfDay;
        return 0;
    }
}
