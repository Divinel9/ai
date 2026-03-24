package dev.aicompanion.mod.combat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class CombatLootPriority {
    public List<LootPick> prioritize(List<LootPick> loot) {
        if (loot == null || loot.isEmpty()) {
            return List.of();
        }
        List<LootPick> sorted = new ArrayList<>(loot);
        sorted.sort(Comparator.comparingInt(LootPick::priority).reversed().thenComparing(LootPick::itemId));
        return List.copyOf(sorted);
    }

    public record LootPick(String itemId, int count, int priority) {
    }
}
