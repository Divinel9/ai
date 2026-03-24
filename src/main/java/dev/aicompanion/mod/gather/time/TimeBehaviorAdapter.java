package dev.aicompanion.mod.gather.time;

public final class TimeBehaviorAdapter {
    public static final long DUSK_TICK = 11000L;
    public static final long DAWN_TICK = 500L;

    private TimeBehaviorAdapter() {
    }

    public static String adaptToTime(long dayTick, boolean hasShelter, int hostileNearby) {
        long cycle = Math.floorMod(dayTick, 24000L);
        if (cycle >= DUSK_TICK || cycle < DAWN_TICK) {
            return hasShelter ? "env:time:night:action=indoor" : hostileNearby > 0 ? "env:time:night:action=alert" : "env:time:night:action=seek_shelter";
        }
        return "env:time:day:action=outdoor";
    }
}
