package dev.aicompanion.mod.gather;

final class UtilityWolfArmorManager {
    String emitCode(int wolves, int armor, boolean repaired) {
        return "utility:wolf_armor:wolves=" + Math.max(0, wolves)
            + ":armor=" + Math.max(0, armor)
            + ":repaired=" + repaired;
    }
}
