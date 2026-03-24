package dev.aicompanion.mod.gather;

final class AnimalDeathNotifier {
    static final String DEATH_NOTIFY_STATUS = "animal.death.notify";

    String notifyDeath(String animalId, String cause, long tick) {
        String normalizedId = animalId == null || animalId.isBlank() ? "animal" : animalId.toLowerCase(java.util.Locale.ROOT);
        String normalizedCause = cause == null || cause.isBlank() ? "unknown" : cause.toLowerCase(java.util.Locale.ROOT);
        return DEATH_NOTIFY_STATUS + ":id=" + normalizedId + ":cause=" + normalizedCause + ":tick=" + Math.max(0L, tick);
    }
}
