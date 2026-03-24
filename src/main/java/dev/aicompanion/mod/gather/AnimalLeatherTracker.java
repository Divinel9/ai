package dev.aicompanion.mod.gather;

final class AnimalLeatherTracker {
    String emitCode(int cows, int hides) {
        return "animal:leather:cows=" + Math.max(0, cows)
            + ":hides=" + Math.max(0, hides)
            + ":rate=" + (cows <= 0 ? 0 : Math.max(0, hides) / Math.max(1, cows));
    }
}
