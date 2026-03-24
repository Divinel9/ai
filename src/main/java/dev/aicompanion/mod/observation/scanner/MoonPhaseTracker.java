package dev.aicompanion.mod.observation.scanner;

import net.minecraft.server.world.ServerWorld;

public final class MoonPhaseTracker {
    public static final int FULL_MOON_PHASE = 0;
    private static final long DAY_TICKS = 24000L;
    private static final int MOON_PHASES = 8;

    public int getMoonPhase(ServerWorld world) {
        if (world == null) {
            return FULL_MOON_PHASE;
        }
        return getMoonPhase(world.getTimeOfDay());
    }

    static int getMoonPhase(long timeOfDay) {
        return (int) (((timeOfDay / DAY_TICKS) % MOON_PHASES + MOON_PHASES) % MOON_PHASES);
    }

    public boolean isFullMoon(ServerWorld world) {
        return getMoonPhase(world) == FULL_MOON_PHASE;
    }
}
