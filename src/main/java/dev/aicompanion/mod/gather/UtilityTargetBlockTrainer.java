package dev.aicompanion.mod.gather;

final class UtilityTargetBlockTrainer {
    static final int TARGET_BLOCK_MAX_SIGNAL = 15;

    String evaluateAccuracy(int hits, int attempts) {
        int safeAttempts = Math.max(1, attempts);
        int accuracy = (int) Math.round((Math.max(0, hits) * 100.0D) / safeAttempts);
        return "utility:target:accuracy=" + accuracy + ":attempts=" + safeAttempts;
    }

    String planPracticeSession(int targetScore) {
        int attempts = Math.max(1, (int) Math.ceil(Math.max(0, targetScore) / (double) TARGET_BLOCK_MAX_SIGNAL));
        return "utility:target_practice:score=" + Math.max(0, targetScore) + ":attempts=" + attempts;
    }
}
