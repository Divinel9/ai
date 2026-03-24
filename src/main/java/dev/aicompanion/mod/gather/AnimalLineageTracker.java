package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class AnimalLineageTracker {
    static final int LINEAGE_MAX_DEPTH = 5;
    static final int MAX_CHILDREN_TRACKED = 64;

    private final Map<String, List<String>> lineageByAnimal = new HashMap<>();

    void recordBreeding(String parentA, String parentB, String offspring) {
        if (offspring == null || offspring.isBlank()) {
            return;
        }
        List<String> lineage = new ArrayList<>();
        if (parentA != null && !parentA.isBlank()) {
            lineage.add(parentA.toLowerCase(java.util.Locale.ROOT));
        }
        if (parentB != null && !parentB.isBlank()) {
            lineage.add(parentB.toLowerCase(java.util.Locale.ROOT));
        }
        if (lineage.size() > LINEAGE_MAX_DEPTH) {
            lineage = new ArrayList<>(lineage.subList(0, LINEAGE_MAX_DEPTH));
        }
        if (lineageByAnimal.size() >= MAX_CHILDREN_TRACKED) {
            String oldest = lineageByAnimal.keySet().stream().findFirst().orElse(null);
            if (oldest != null) {
                lineageByAnimal.remove(oldest);
            }
        }
        lineageByAnimal.put(offspring.toLowerCase(java.util.Locale.ROOT), List.copyOf(lineage));
    }

    List<String> getLineage(String animalId) {
        if (animalId == null || animalId.isBlank()) {
            return List.of();
        }
        List<String> lineage = lineageByAnimal.getOrDefault(animalId.toLowerCase(java.util.Locale.ROOT), List.of());
        return lineage.size() <= LINEAGE_MAX_DEPTH ? lineage : lineage.subList(0, LINEAGE_MAX_DEPTH);
    }

    String emitCode(String animalId) {
        return "animal:lineage:id="
            + (animalId == null || animalId.isBlank() ? "animal" : animalId.toLowerCase(java.util.Locale.ROOT))
            + ":depth=" + getLineage(animalId).size();
    }
}
