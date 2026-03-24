package dev.aicompanion.mod.gather;

final class AnimalVetCheck {
    static final double VET_CHECK_HEALTHY_THRESHOLD = 0.8D;

    record VetResult(String animalId, String status, int healthScore, int age, boolean isFed) {}

    private final AnimalHealthTracker healthTracker = new AnimalHealthTracker();

    VetResult performVetCheck(String animalId, double health, int age, boolean isFed) {
        int score = healthTracker.calculateHealthScore(animalId, health, Math.max(health, 20.0D), isFed);
        double normalizedRatio = Math.max(0.0D, Math.min(1.0D, health / Math.max(1.0D, 20.0D)));
        String status = normalizedRatio >= VET_CHECK_HEALTHY_THRESHOLD ? "healthy" : (isFed ? "monitor" : "feed_required");
        return new VetResult(
            animalId == null || animalId.isBlank() ? "animal" : animalId.toLowerCase(java.util.Locale.ROOT),
            status,
            score,
            Math.max(0, age),
            isFed
        );
    }

    String emitCode(VetResult result) {
        VetResult normalized = result == null ? new VetResult("animal", "healthy", 0, 0, false) : result;
        return "animal:vet_check:id=" + normalized.animalId()
            + ":status=" + normalized.status()
            + ":score=" + normalized.healthScore();
    }
}
