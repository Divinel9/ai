package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class AnimalSettings {
    private final Map<String, Integer> targetOverride = new HashMap<>();
    private boolean alertsEnabled = true;

    void setTarget(String animalType, int target) {
        this.targetOverride.put(normalize(animalType), Math.max(0, target));
    }

    int resolveTarget(String animalType, int fallback) {
        return this.targetOverride.getOrDefault(normalize(animalType), Math.max(0, fallback));
    }

    boolean alertsEnabled() {
        return this.alertsEnabled;
    }

    void setAlertsEnabled(boolean alertsEnabled) {
        this.alertsEnabled = alertsEnabled;
    }

    String emitCode(String animalType, int target) {
        return "animal:settings:type=" + normalize(animalType) + ":target=" + Math.max(0, target) + ":alerts=" + this.alertsEnabled;
    }

    private String normalize(String animalType) {
        return animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(Locale.ROOT);
    }
}
