package dev.aicompanion.mod.gather;

final class AnimalAllayManager {
    String emitCode(int allays, int tasks, boolean noteBlockLinked) {
        return "animal:allay:allays=" + Math.max(0, allays)
            + ":tasks=" + Math.max(0, tasks)
            + ":noteblock=" + noteBlockLinked;
    }
}
