package dev.aicompanion.mod.gather;

final class AnimalHealthDashboard {
    private final AnimalHealthTracker animalHealthTracker = new AnimalHealthTracker();

    String emitCode(String animalType, double weakestHealthPct, boolean fed) {
        AnimalHealthTracker.HealthStatus status = this.animalHealthTracker.checkHealth(weakestHealthPct);
        int score = this.animalHealthTracker.calculateHealthScore(animalType, weakestHealthPct * 20.0D, 20.0D, fed);
        return "animal:health_dashboard:type=" + (animalType == null || animalType.isBlank() ? "animal" : animalType)
            + ":status=" + status.name().toLowerCase(java.util.Locale.ROOT)
            + ":score=" + score;
    }
}
