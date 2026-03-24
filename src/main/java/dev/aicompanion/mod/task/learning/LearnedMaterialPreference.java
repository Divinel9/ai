package dev.aicompanion.mod.task.learning;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

public final class LearnedMaterialPreference {
    private final Map<String, int[]> efficiencyByMaterial = new HashMap<>();
    private final Map<String, String> categoryPreference = new HashMap<>();

    public String choose(Map<String, Double> scores) {
        if (scores == null || scores.isEmpty()) {
            return "";
        }
        return scores.entrySet().stream().max(Comparator.comparingDouble(Map.Entry::getValue)).map(Map.Entry::getKey).orElse("");
    }

    public void recordUsage(String material, boolean wasEfficient) {
        if (material == null || material.isBlank()) {
            return;
        }
        int[] stats = this.efficiencyByMaterial.computeIfAbsent(material, ignored -> new int[2]);
        stats[0]++;
        if (wasEfficient) {
            stats[1]++;
        }
        this.categoryPreference.put("default", choosePreferredMaterial());
    }

    public String getPreferredMaterial(String category) {
        return this.categoryPreference.getOrDefault(category == null ? "default" : category, choosePreferredMaterial());
    }

    public double getEfficiency(String material) {
        int[] stats = this.efficiencyByMaterial.get(material);
        if (stats == null || stats[0] <= 0) {
            return 0.0D;
        }
        return stats[1] / (double) stats[0];
    }

    private String choosePreferredMaterial() {
        return this.efficiencyByMaterial.entrySet().stream()
            .max(Comparator.comparingDouble(entry -> getEfficiency(entry.getKey())))
            .map(Map.Entry::getKey)
            .orElse("");
    }
}
