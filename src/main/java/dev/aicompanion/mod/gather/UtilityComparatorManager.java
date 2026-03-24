package dev.aicompanion.mod.gather;

final class UtilityComparatorManager {
    String emitCode(int inputSignal, int sideSignal, boolean subtractMode) {
        return "utility:comparator:input=" + Math.max(0, inputSignal)
            + ":side=" + Math.max(0, sideSignal)
            + ":subtract=" + subtractMode;
    }
}
