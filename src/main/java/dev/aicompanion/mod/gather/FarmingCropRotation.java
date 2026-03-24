package dev.aicompanion.mod.gather;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class FarmingCropRotation {
    static final int MAX_HISTORY = 4;
    static final int ROTATION_BREAK_BONUS = 20;
    static final int SOIL_FIT_BONUS = 12;
    static final int FAST_CYCLE_BONUS = 8;
    private static final List<String> ROTATION_ORDER = List.of("wheat", "carrot", "potato", "beetroot");

    record RotationPlan(String cropType, int score, String reason, int repeatedCount) {}

    private final FarmingCropRotationPlanner planner = new FarmingCropRotationPlanner();
    private final FarmingSoilQualityAnalyzer soilQualityAnalyzer = new FarmingSoilQualityAnalyzer();
    private final Map<String, Deque<String>> cropHistoryByField = new LinkedHashMap<>();

    void recordHarvest(String fieldId, String cropType) {
        String normalizedFieldId = normalizeFieldId(fieldId);
        String normalizedCrop = normalize(cropType);
        Deque<String> history = this.cropHistoryByField.computeIfAbsent(normalizedFieldId, ignored -> new ArrayDeque<>());
        history.addLast(normalizedCrop);
        while (history.size() > MAX_HISTORY) {
            history.removeFirst();
        }
    }

    RotationPlan plan(String fieldId, String currentCrop, FarmingSoilQualityAnalyzer.SoilQualityReport soilReport, Map<String, Long> projectedHarvestTicks, long currentTick) {
        return plan(history(fieldId), currentCrop, soilReport, projectedHarvestTicks, currentTick);
    }

    RotationPlan plan(List<String> cropHistory, String currentCrop, FarmingSoilQualityAnalyzer.SoilQualityReport soilReport, Map<String, Long> projectedHarvestTicks, long currentTick) {
        List<String> normalizedHistory = normalizeHistory(cropHistory);
        FarmingSoilQualityAnalyzer.SoilQualityReport resolvedSoil = soilReport == null
            ? this.soilQualityAnalyzer.analyze(0, 8, false, false, currentCrop)
            : soilReport;
        String preferredCrop = this.soilQualityAnalyzer.preferredCrop(currentCrop, resolvedSoil);
        String fastestCrop = fastestProjectedCrop(projectedHarvestTicks, currentTick);
        String repeatedCrop = repeatedCrop(normalizedHistory);
        int repeatedCount = repeatedCount(normalizedHistory);
        RotationPlan bestPlan = null;
        for (String candidate : ROTATION_ORDER) {
            int score = (int) Math.round(this.planner.scoreRotationChoice(candidate, normalizedHistory) * 100.0D);
            String reason = "diversity";
            if (!repeatedCrop.isBlank() && repeatedCrop.equals(candidate)) {
                score -= repeatedCount * ROTATION_BREAK_BONUS;
            } else if (repeatedCount >= 2 && !repeatedCrop.isBlank()) {
                score += ROTATION_BREAK_BONUS;
                reason = "rotation_break";
            }
            if (candidate.equals(preferredCrop)) {
                score += SOIL_FIT_BONUS;
                if (!"rotation_break".equals(reason)) {
                    reason = "soil_fit";
                }
            }
            if (!fastestCrop.isBlank() && candidate.equals(fastestCrop)) {
                score += FAST_CYCLE_BONUS;
                if ("diversity".equals(reason)) {
                    reason = "fast_cycle";
                }
            }
            RotationPlan candidatePlan = new RotationPlan(candidate, score, reason, repeatedCount);
            if (bestPlan == null || candidatePlan.score() > bestPlan.score()) {
                bestPlan = candidatePlan;
            }
        }
        if (bestPlan != null) {
            return bestPlan;
        }
        String fallback = this.planner.planRotation(normalizeFieldId(currentCrop), normalizedHistory);
        return new RotationPlan(fallback, 0, "fallback", repeatedCount);
    }

    List<String> history(String fieldId) {
        Deque<String> history = this.cropHistoryByField.get(normalizeFieldId(fieldId));
        if (history == null || history.isEmpty()) {
            return List.of();
        }
        return List.copyOf(history);
    }

    String emitCode(RotationPlan plan) {
        RotationPlan normalizedPlan = plan == null ? new RotationPlan("wheat", 0, "fallback", 0) : plan;
        return "farm:rotation_plan:crop=" + normalize(normalizedPlan.cropType())
            + ":reason=" + normalizeReason(normalizedPlan.reason())
            + ":score=" + normalizedPlan.score();
    }

    private String fastestProjectedCrop(Map<String, Long> projectedHarvestTicks, long currentTick) {
        if (projectedHarvestTicks == null || projectedHarvestTicks.isEmpty()) {
            return "";
        }
        String fastestCrop = "";
        long fastestRemaining = Long.MAX_VALUE;
        for (Map.Entry<String, Long> entry : projectedHarvestTicks.entrySet()) {
            long remaining = Math.max(0L, entry.getValue() - Math.max(0L, currentTick));
            if (remaining < fastestRemaining) {
                fastestRemaining = remaining;
                fastestCrop = normalize(entry.getKey());
            }
        }
        return fastestCrop;
    }

    private int repeatedCount(List<String> normalizedHistory) {
        if (normalizedHistory.isEmpty()) {
            return 0;
        }
        String last = normalizedHistory.getLast();
        int count = 0;
        for (int index = normalizedHistory.size() - 1; index >= 0; index--) {
            if (!last.equals(normalizedHistory.get(index))) {
                break;
            }
            count++;
        }
        return count;
    }

    private String repeatedCrop(List<String> normalizedHistory) {
        return normalizedHistory.isEmpty() ? "" : normalizedHistory.getLast();
    }

    private List<String> normalizeHistory(List<String> cropHistory) {
        if (cropHistory == null || cropHistory.isEmpty()) {
            return List.of();
        }
        List<String> normalized = new ArrayList<>(cropHistory.size());
        for (String cropType : cropHistory) {
            normalized.add(normalize(cropType));
        }
        return List.copyOf(normalized);
    }

    private String normalizeFieldId(String fieldId) {
        return fieldId == null || fieldId.isBlank() ? "field:unknown" : fieldId.toLowerCase(Locale.ROOT);
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "wheat" : cropType.toLowerCase(Locale.ROOT);
    }

    private String normalizeReason(String reason) {
        return reason == null || reason.isBlank() ? "fallback" : reason.toLowerCase(Locale.ROOT);
    }
}
