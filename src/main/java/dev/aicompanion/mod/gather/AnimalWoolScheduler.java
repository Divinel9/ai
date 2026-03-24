package dev.aicompanion.mod.gather;

final class AnimalWoolScheduler {
    static final long WOOL_REGROWTH_TICKS = 6000L;

    record WoolSchedule(boolean ready, int sheepCount, long nextCollectionTick) {}

    WoolSchedule scheduleWoolCollection(int sheepCount, long lastShearTick, long currentTick) {
        int normalizedSheep = Math.max(0, sheepCount);
        long earliest = Math.max(0L, lastShearTick) + WOOL_REGROWTH_TICKS;
        boolean ready = normalizedSheep > 0 && currentTick >= earliest;
        return new WoolSchedule(ready, normalizedSheep, ready ? currentTick : earliest);
    }

    String emitCode(WoolSchedule schedule) {
        WoolSchedule normalized = schedule == null ? new WoolSchedule(false, 0, 0L) : schedule;
        return "animal:wool_schedule:ready=" + normalized.ready()
            + ":sheep=" + normalized.sheepCount()
            + ":next=" + normalized.nextCollectionTick();
    }
}
