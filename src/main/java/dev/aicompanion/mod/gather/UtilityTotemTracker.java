package dev.aicompanion.mod.gather;

final class UtilityTotemTracker {
    String emitCode(int totems, boolean equipped, boolean backup) {
        return "utility:totem:totems=" + Math.max(0, totems)
            + ":equipped=" + equipped
            + ":backup=" + backup;
    }
}
