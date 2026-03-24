package dev.aicompanion.mod.gather;

final class AnimalPandaManager {
    String emitCode(int pandas, int bamboo, boolean playful) {
        return "animal:panda:pandas=" + Math.max(0, pandas)
            + ":bamboo=" + Math.max(0, bamboo)
            + ":playful=" + playful;
    }
}
