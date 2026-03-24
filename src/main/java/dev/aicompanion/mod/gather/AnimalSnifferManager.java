package dev.aicompanion.mod.gather;

final class AnimalSnifferManager {
    String emitCode(int sniffers, int seedsFound, boolean digging) {
        return "animal:sniffer:sniffers=" + Math.max(0, sniffers)
            + ":seeds=" + Math.max(0, seedsFound)
            + ":digging=" + digging;
    }
}
