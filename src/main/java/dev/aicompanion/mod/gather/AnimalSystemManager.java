package dev.aicompanion.mod.gather;

final class AnimalSystemManager {
    String emitCode(String animalType, String health, String goal, String report, String eventBus) {
        return "animal:system:type=" + normalize(animalType)
            + ":health=" + extractValue(health, ":grade=")
            + ":goal=" + extractValue(goal, ":mode=")
            + ":report=" + extractValue(report, ":max_gap=")
            + ":events=" + extractValue(eventBus, ":latest=");
    }

    private String normalize(String animalType) {
        return animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(java.util.Locale.ROOT);
    }

    private String extractValue(String code, String marker) {
        if (code == null || code.isBlank()) {
            return "none";
        }
        int markerIndex = code.indexOf(marker);
        if (markerIndex >= 0) {
            return code.substring(markerIndex + 1);
        }
        int idx = code.lastIndexOf(':');
        return idx >= 0 && idx + 1 < code.length() ? code.substring(idx + 1) : code;
    }
}
