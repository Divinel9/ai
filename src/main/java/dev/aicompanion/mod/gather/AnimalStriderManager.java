package dev.aicompanion.mod.gather;

final class AnimalStriderManager {
    String emitCode(int striders, int fungus, boolean saddleReady) {
        return "animal:strider:striders=" + Math.max(0, striders)
            + ":fungus=" + Math.max(0, fungus)
            + ":saddle=" + saddleReady;
    }
}
