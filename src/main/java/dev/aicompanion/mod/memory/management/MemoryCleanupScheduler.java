package dev.aicompanion.mod.memory.management;

public final class MemoryCleanupScheduler {
    public static final int CLEANUP_INTERVAL = 24000;
    public static final int CONSOLIDATION_INTERVAL = 24000;
    private long nextCleanupTick = Long.MIN_VALUE;
    private long lastCleanupTick = Long.MIN_VALUE;

    public void scheduleCleanup(int intervalTicks, long currentTick) {
        int effective = intervalTicks > 0 ? intervalTicks : CLEANUP_INTERVAL;
        this.nextCleanupTick = currentTick + effective;
    }

    public boolean runCleanup(long currentTick) {
        return this.nextCleanupTick != Long.MIN_VALUE && currentTick >= this.nextCleanupTick;
    }

    public boolean shouldCleanup(int memoryCount, long lastCleanupTick, long currentTick) {
        return Math.max(0, memoryCount) >= 128 || Math.max(0L, currentTick - lastCleanupTick) >= getCleanupInterval(memoryCount);
    }

    public long getCleanupInterval(int memoryCount) {
        int safeMemoryCount = Math.max(0, memoryCount);
        if (safeMemoryCount >= 256) {
            return CLEANUP_INTERVAL / 4L;
        }
        if (safeMemoryCount >= 128) {
            return CLEANUP_INTERVAL / 2L;
        }
        return CLEANUP_INTERVAL;
    }

    public java.util.List<Integer> selectForRemoval(int targetCount) {
        java.util.List<Integer> removals = new java.util.ArrayList<>();
        for (int i = 0; i < Math.max(0, targetCount); i++) {
            removals.add(i);
        }
        return java.util.List.copyOf(removals);
    }

    public String scheduledCleanup(long currentTick) {
        if (this.lastCleanupTick == Long.MIN_VALUE || currentTick - this.lastCleanupTick >= CLEANUP_INTERVAL) {
            this.lastCleanupTick = currentTick;
            this.nextCleanupTick = currentTick + CLEANUP_INTERVAL;
            return "memory:cleanup:run";
        }
        if (currentTick - this.lastCleanupTick >= CONSOLIDATION_INTERVAL) {
            return "memory:cleanup:consolidate";
        }
        return "memory:cleanup:wait";
    }
}
