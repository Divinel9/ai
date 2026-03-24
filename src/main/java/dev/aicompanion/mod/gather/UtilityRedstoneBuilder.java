package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilityRedstoneBuilder {
    static final int MAX_SIGNAL_DISTANCE = 15;
    static final int SIGNAL_TEST_DELAY_TICKS = 20;

    String planCircuit(String circuitType, int length) {
        String normalized = normalize(circuitType);
        return "utility:redstone_plan:type="
            + normalized
            + ":length="
            + Math.max(0, length)
            + ":materials="
            + getMaterialsNeeded(normalized, length);
    }

    int getMaterialsNeeded(String type, int length) {
        int safeLength = Math.max(0, length);
        String normalized = normalize(type);
        if ("clock".equals(normalized)) {
            return safeLength * 2 + 2;
        }
        if ("toggle".equals(normalized)) {
            return safeLength + 3;
        }
        return safeLength + 1;
    }

    int getMaxSignalDistance() {
        return MAX_SIGNAL_DISTANCE;
    }

    String emitCode(String type, int length) {
        return "utility:redstone:type="
            + normalize(type)
            + ":length="
            + Math.max(0, length)
            + ":delay="
            + SIGNAL_TEST_DELAY_TICKS;
    }

    String emitCode(int repeaters, int dust, int outputs) {
        return "utility:redstone_build:repeaters=" + Math.max(0, repeaters)
            + ":dust=" + Math.max(0, dust)
            + ":outputs=" + Math.max(0, outputs);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "pulse" : value.toLowerCase(Locale.ROOT);
    }
}
