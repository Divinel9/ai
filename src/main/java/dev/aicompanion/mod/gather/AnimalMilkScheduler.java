package dev.aicompanion.mod.gather;

final class AnimalMilkScheduler {
    static final long MILK_COOLDOWN_TICKS = 6000L;

    record MilkSchedule(boolean ready, int cowCount, long nextCollectionTick) {}

    MilkSchedule scheduleMilkCollection(int cowCount, long lastMilkTick, long currentTick) {
        int normalizedCount = Math.max(0, cowCount);
        long nextTick = Math.max(0L, lastMilkTick) + MILK_COOLDOWN_TICKS;
        boolean ready = normalizedCount > 0 && currentTick >= nextTick;
        return new MilkSchedule(ready, normalizedCount, ready ? currentTick : nextTick);
    }

    String emitCode(MilkSchedule schedule) {
        MilkSchedule normalized = schedule == null ? new MilkSchedule(false, 0, 0L) : schedule;
        return "animal:milk_schedule:ready=" + normalized.ready()
            + ":cows=" + normalized.cowCount()
            + ":next=" + normalized.nextCollectionTick();
    }
}
