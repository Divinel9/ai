package dev.aicompanion.mod.gather;

final class UtilityDaylightDetector {
    String emitCode(boolean powered, int inverted) {
        return "utility:daylight:powered=" + powered
            + ":inverted=" + Math.max(0, inverted);
    }
}
