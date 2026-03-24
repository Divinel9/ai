package dev.aicompanion.mod.gather;

final class UtilityObserverManager {
    String emitCode(String watchedBlock, int pulses) {
        return "utility:observer:block=" + GatherStringSupport.normalize(watchedBlock, "block")
            + ":pulses=" + Math.max(0, pulses);
    }
}
