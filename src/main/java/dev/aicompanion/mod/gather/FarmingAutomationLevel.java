package dev.aicompanion.mod.gather;

final class FarmingAutomationLevel {
    static final int AUTOMATION_LEVEL_MAX = 5;

    int calculateAutomationLevel(boolean hasIrrigation, boolean hasFence, boolean hasStorage) {
        int level = 1;
        if (hasIrrigation) {
            level += 2;
        }
        if (hasFence) {
            level += 1;
        }
        if (hasStorage) {
            level += 1;
        }
        return Math.min(AUTOMATION_LEVEL_MAX, Math.max(0, level));
    }

    String emitCode(int level) {
        return "farm:automation:level=" + Math.max(0, Math.min(AUTOMATION_LEVEL_MAX, level));
    }
}
