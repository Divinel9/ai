package dev.aicompanion.mod.gather;

import java.util.Locale;

final class AnimalMountPreparation {
    static final int TAME_ATTEMPTS_MAX = 20;
    private static final int TAME_READY_PROGRESS = 100;
    private static final int SADDLE_READY_PROGRESS = 50;
    private static final int ARMOR_READY_PROGRESS = 75;

    record MountPlan(boolean tameReady, boolean saddleReady, boolean armorReady, int attemptsRemaining) {}

    MountPlan prepareMounting(String horseId, int tameProgress) {
        int normalizedProgress = Math.max(0, Math.min(TAME_READY_PROGRESS, tameProgress));
        int attemptsUsed = Math.min(TAME_ATTEMPTS_MAX, normalizedProgress / 5);
        return new MountPlan(
            normalizedProgress >= TAME_READY_PROGRESS,
            normalizedProgress >= SADDLE_READY_PROGRESS,
            normalizedProgress >= ARMOR_READY_PROGRESS,
            Math.max(0, TAME_ATTEMPTS_MAX - attemptsUsed)
        );
    }

    String emitCode(String horseId, MountPlan plan) {
        MountPlan safePlan = plan == null ? new MountPlan(false, false, false, TAME_ATTEMPTS_MAX) : plan;
        return "animal:mount:id=" + normalize(horseId)
            + ":tame_ready=" + safePlan.tameReady()
            + ":saddle_ready=" + safePlan.saddleReady()
            + ":armor_ready=" + safePlan.armorReady()
            + ":attempts_remaining=" + safePlan.attemptsRemaining();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "horse" : value.toLowerCase(Locale.ROOT);
    }
}
