package dev.aicompanion.mod.gather;

import java.util.Locale;

final class AutoSlaughterDecider {
    int selectForSlaughter(String type, int current, int target) {
        return Math.max(0, current - Math.max(target, AnimalTaskController.MIN_KEEP));
    }

    boolean shouldSlaughter(String type, int current) {
        return current > HerdManager.MAX_HERD_SIZE;
    }

    String emitCode(String type, int count) {
        return "animal:slaughter:type=" + (type == null || type.isBlank() ? "animal" : type.toLowerCase(Locale.ROOT))
            + ":count=" + Math.max(0, count);
    }
}
