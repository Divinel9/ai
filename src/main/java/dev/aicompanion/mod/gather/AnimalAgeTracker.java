package dev.aicompanion.mod.gather;

import java.util.Locale;

final class AnimalAgeTracker {
    static final long BABY_GROWTH_TICKS = 24000L;

    record AgeStatus(long ageTicks, boolean baby) {}

    AgeStatus trackAge(String animalId, long bornTick, long currentTick) {
        long ageTicks = Math.max(0L, currentTick - Math.max(0L, bornTick));
        return new AgeStatus(ageTicks, ageTicks < BABY_GROWTH_TICKS);
    }

    String emitCode(String animalId, AgeStatus status) {
        AgeStatus safeStatus = status == null ? new AgeStatus(0L, true) : status;
        return "animal:age:id=" + normalize(animalId)
            + ":ticks=" + safeStatus.ageTicks()
            + ":stage=" + (safeStatus.baby() ? "baby" : "adult");
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "animal" : value.toLowerCase(Locale.ROOT);
    }
}
