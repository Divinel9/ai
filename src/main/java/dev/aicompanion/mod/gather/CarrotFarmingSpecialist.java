package dev.aicompanion.mod.gather;

final class CarrotFarmingSpecialist {
    static final int FEED_RESERVE_TARGET = 16;

    String emitCode(int carrotCount) {
        return "farm:carrot:feed_reserve=" + Math.max(0, carrotCount);
    }

    boolean needsReserve(int carrotCount) {
        return carrotCount < FEED_RESERVE_TARGET;
    }
}
