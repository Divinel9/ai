package dev.aicompanion.mod.dialogue;

public final class AnnoyanceEscalator {
    static final int ANNOYANCE_MILD = 2;
    static final int ANNOYANCE_MODERATE = 3;
    static final int ANNOYANCE_SEVERE = 5;
    static final String STATUS_ANNOYANCE_PREFIX = "dialogue:annoyance:";
    static final String STATUS_ANNOYANCE_MILD = STATUS_ANNOYANCE_PREFIX + "mild";
    static final String STATUS_ANNOYANCE_MODERATE = STATUS_ANNOYANCE_PREFIX + "moderate";
    static final String STATUS_ANNOYANCE_SEVERE = STATUS_ANNOYANCE_PREFIX + "severe";
    static final String STATUS_ANNOYANCE_RESET = STATUS_ANNOYANCE_PREFIX + "reset";

    public String getAnnoyanceLevel(int repeatCount) {
        if (repeatCount >= ANNOYANCE_SEVERE) {
            return STATUS_ANNOYANCE_SEVERE;
        }
        if (repeatCount >= ANNOYANCE_MODERATE) {
            return STATUS_ANNOYANCE_MODERATE;
        }
        if (repeatCount >= ANNOYANCE_MILD) {
            return STATUS_ANNOYANCE_MILD;
        }
        return "";
    }

    public String escalate(int repeatCount, boolean playerAcknowledged) {
        if (playerAcknowledged) {
            return STATUS_ANNOYANCE_RESET;
        }
        return getAnnoyanceLevel(repeatCount);
    }
}
