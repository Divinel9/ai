package dev.aicompanion.mod.gather;

final class UtilitySmokestoneManager {
    String emitCode(int logs, int charcoal, boolean airflow) {
        return "utility:smokestone:logs=" + Math.max(0, logs)
            + ":charcoal=" + Math.max(0, charcoal)
            + ":airflow=" + airflow;
    }
}
