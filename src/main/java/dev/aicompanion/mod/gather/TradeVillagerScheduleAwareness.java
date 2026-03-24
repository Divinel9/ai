package dev.aicompanion.mod.gather;

final class TradeVillagerScheduleAwareness {
    static final long VILLAGER_SLEEP_START = 12000L;

    boolean isVillagerAvailable(long worldTime) {
        long normalized = Math.floorMod(worldTime, 24000L);
        return normalized < VILLAGER_SLEEP_START;
    }

    String emitCode(long worldTime) {
        return "trade:schedule:available=" + isVillagerAvailable(worldTime) + ":time=" + Math.floorMod(worldTime, 24000L);
    }
}
