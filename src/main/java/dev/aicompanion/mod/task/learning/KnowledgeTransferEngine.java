package dev.aicompanion.mod.task.learning;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class KnowledgeTransferEngine {
    public static final double TRANSFER_SIMILARITY_THRESHOLD = 0.5D;
    public static final double TRANSFER_RATE = 0.3D;
    public static final int MAX_TRANSFER_PER_TICK = 5;
    public static final double MAX_TRANSFER_BONUS = 0.3D;
    private final SkillCategoryGrouper categoryGrouper = new SkillCategoryGrouper();

    public float calculateTransferBonus(String sourceSkill, String targetSkill) {
        double similarity = getSimilarity(sourceSkill, targetSkill);
        if (similarity >= 0.8D) {
            return (float) MAX_TRANSFER_BONUS;
        }
        return (float) Math.min(MAX_TRANSFER_BONUS, similarity * TRANSFER_RATE);
    }

    public boolean canTransfer(String sourceSkill, String targetSkill) {
        return getSimilarity(sourceSkill, targetSkill) >= TRANSFER_SIMILARITY_THRESHOLD;
    }

    public double transfer(String sourceSkill, String targetSkill, double sourceAccuracy) {
        if (!canTransfer(sourceSkill, targetSkill)) {
            return 0.0D;
        }
        return Math.max(0.0D, Math.min(1.0D, sourceAccuracy * TRANSFER_RATE));
    }

    public Map<String, Double> transferableTargets(String sourceSkill, List<String> candidates) {
        if (sourceSkill == null || sourceSkill.isBlank() || candidates == null || candidates.isEmpty()) {
            return Map.of();
        }
        Map<String, Double> scores = new LinkedHashMap<>();
        for (String candidate : candidates) {
            double similarity = getSimilarity(sourceSkill, candidate);
            if (similarity >= TRANSFER_SIMILARITY_THRESHOLD) {
                scores.put(candidate, Math.min(1.0D, similarity * TRANSFER_RATE));
            }
        }
        return Map.copyOf(scores);
    }

    public double getSimilarity(String skillA, String skillB) {
        if (skillA == null || skillB == null || skillA.isBlank() || skillB.isBlank()) {
            return 0.0D;
        }
        if (skillA.equalsIgnoreCase(skillB)) {
            return 1.0D;
        }
        Map<String, List<String>> grouped = this.categoryGrouper.groupByCategory(List.of(skillA, skillB));
        if (grouped.values().stream().anyMatch(values -> values.size() >= 2)) {
            return 0.8D;
        }
        String categoryA = category(skillA);
        String categoryB = category(skillB);
        return sharedPrefix(categoryA, categoryB) ? 0.6D : 0.0D;
    }

    private String category(String skill) {
        return skill == null ? "" : skill.trim().toLowerCase(java.util.Locale.ROOT).split("_")[0];
    }

    private boolean sharedPrefix(String left, String right) {
        return !left.isBlank() && !right.isBlank() && (left.startsWith(right) || right.startsWith(left));
    }
}
