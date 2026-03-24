package dev.aicompanion.mod.gather;

import java.util.Locale;

final class AnimalSystemHealthCheck {
    static final String SYSTEM_STATUS_OK = "animal.system.ok";

    String grade(boolean feedSufficient, int securityScore, double weakestHealthPct) {
        if (!feedSufficient || securityScore < 70 || weakestHealthPct < 0.35D) {
            return "critical";
        }
        if (securityScore < 85 || weakestHealthPct < 0.65D) {
            return "watch";
        }
        return "stable";
    }

    String emitCode(String animalType, String grade) {
        return "animal:system_health:type=" + normalize(animalType) + ":grade=" + normalizeGrade(grade);
    }

    String generateSystemStatus(java.util.List<String> penIds) {
        int count = penIds == null ? 0 : penIds.size();
        String grade = count == 0 ? "watch" : "ok";
        return "animal:system_status:pens=" + count + ":state=" + (count == 0 ? "animal.system.watch" : SYSTEM_STATUS_OK) + ":grade=" + grade;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "animal" : value.toLowerCase(Locale.ROOT);
    }

    private String normalizeGrade(String grade) {
        return grade == null || grade.isBlank() ? "unknown" : grade.toLowerCase(Locale.ROOT);
    }
}
