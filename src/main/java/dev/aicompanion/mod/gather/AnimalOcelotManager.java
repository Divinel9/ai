package dev.aicompanion.mod.gather;

final class AnimalOcelotManager {
    String emitCode(int ocelots, int fish, boolean trusted) {
        return "animal:ocelot:ocelots=" + Math.max(0, ocelots)
            + ":fish=" + Math.max(0, fish)
            + ":trusted=" + trusted;
    }
}
