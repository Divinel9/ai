package dev.aicompanion.mod.observation.scanner;

import net.minecraft.server.world.ServerWorld;

public final class NightfallCountdown {
    public static final int NIGHT_START_TICK = 13000;
    private static final int DAWN_TICK = 23000;
    private static final int FULL_DAY_TICKS = 24000;

    public int getTicksUntilNight(ServerWorld world) {
        if (world == null) {
            return NIGHT_START_TICK;
        }
        return getTicksUntilNight(world.getTimeOfDay());
    }

    int getTicksUntilNight(long timeOfDay) {
        int current = (int) Math.floorMod(timeOfDay, FULL_DAY_TICKS);
        if (current <= NIGHT_START_TICK) {
            return NIGHT_START_TICK - current;
        }
        return FULL_DAY_TICKS - current + NIGHT_START_TICK;
    }

    public String phase(long timeOfDay) {
        int current = (int) Math.floorMod(timeOfDay, FULL_DAY_TICKS);
        if (current < 1000) {
            return "dawn";
        }
        if (current < NIGHT_START_TICK) {
            return "day";
        }
        if (current < DAWN_TICK) {
            return "night";
        }
        return "late_night";
    }
}
