package dev.aicompanion.mod.gather;

import java.util.Locale;

final class AnimalPenSecurityChecker {
    static final int FENCE_GAP_CHECK_HEIGHT = 2;
    static final long LIGHT_CHECK_INTERVAL = 400L;
    static final boolean GATE_OPEN_WARNING = true;

    int score(boolean fenceIntact, boolean lit, boolean gateClosed) {
        return (fenceIntact ? 40 : 10) + (lit ? 35 : 15) + (gateClosed ? 25 : 5);
    }

    int checkSecurity(boolean hasFence, boolean hasGate, int fenceGaps, int lightLevel) {
        int score = 100;
        score -= hasFence ? 0 : 35;
        score -= hasGate ? 0 : 20;
        score -= Math.min(30, Math.max(0, fenceGaps) * 10);
        score -= Math.max(0, 8 - Math.max(0, lightLevel)) * 3;
        return Math.max(0, Math.min(100, score));
    }

    String getEscapeRisk(int gaps, int animalCount) {
        int riskScore = Math.max(0, gaps) * Math.max(1, animalCount);
        if (riskScore >= 8) {
            return "high";
        }
        if (riskScore >= 3) {
            return "medium";
        }
        return "low";
    }

    String getMobAttackRisk(int lightLevel, boolean isNight) {
        if (isNight && Math.max(0, lightLevel) < 8) {
            return "high";
        }
        if (isNight || Math.max(0, lightLevel) < 8) {
            return "medium";
        }
        return "low";
    }

    int estimateRepairCount(int gaps, boolean gateOpen, int torchesNeeded) {
        return Math.max(0, gaps) + (gateOpen && GATE_OPEN_WARNING ? 1 : 0) + Math.max(0, torchesNeeded);
    }

    String emitCode(String penId, int score) {
        return "animal:security:pen=" + normalize(penId) + ":score=" + Math.max(0, score);
    }

    String emitCode(int securityScore, String risk) {
        return "animal:security:score=" + Math.max(0, securityScore) + ":risk=" + normalize(risk);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "primary" : value.toLowerCase(Locale.ROOT);
    }
}
