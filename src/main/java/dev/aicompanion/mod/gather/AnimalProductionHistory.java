package dev.aicompanion.mod.gather;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

final class AnimalProductionHistory {
    static final int PRODUCTION_HISTORY_MAX = 100;

    record ProductionEntry(String productType, int amount, long tick) {}

    private final java.util.Map<String, Deque<ProductionEntry>> historyByAnimal = new java.util.HashMap<>();

    void recordProduction(String animalId, String productType, int amount, long tick) {
        String normalizedId = normalize(animalId);
        Deque<ProductionEntry> history = historyByAnimal.computeIfAbsent(normalizedId, ignored -> new ArrayDeque<>());
        history.addFirst(new ProductionEntry(normalize(productType), Math.max(0, amount), Math.max(0L, tick)));
        while (history.size() > PRODUCTION_HISTORY_MAX) {
            history.removeLast();
        }
    }

    List<ProductionEntry> getProductionHistory(String animalId) {
        return new ArrayList<>(historyByAnimal.getOrDefault(normalize(animalId), new ArrayDeque<>()));
    }

    String emitCode(String animalId) {
        List<ProductionEntry> history = getProductionHistory(animalId);
        ProductionEntry latest = history.isEmpty() ? null : history.getFirst();
        return "animal:production_history:id=" + normalize(animalId)
            + ":entries=" + history.size()
            + ":latest=" + (latest == null ? "none" : latest.productType() + "," + latest.amount());
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "animal" : value.toLowerCase(Locale.ROOT);
    }
}
