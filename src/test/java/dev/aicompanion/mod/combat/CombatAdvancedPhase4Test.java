package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class CombatAdvancedPhase4Test {
    @Test
    void lootPrioritySortsHighestFirst() {
        CombatLootPriority priority = new CombatLootPriority();
        List<CombatLootPriority.LootPick> sorted = priority.prioritize(List.of(
            new CombatLootPriority.LootPick("bone", 1, 1),
            new CombatLootPriority.LootPick("totem", 1, 5)
        ));
        assertEquals("totem", sorted.getFirst().itemId());
    }

    @Test
    void netherSpecialistPrefersFireSafePlan() {
        CombatNetherSpecialist specialist = new CombatNetherSpecialist();
        assertEquals("fire_safe", specialist.plan(true, true, false, false).style());
    }

    @Test
    void phantomCounterIncreasesUrgencyWithSwarm() {
        CombatPhantomCounter counter = new CombatPhantomCounter();
        assertTrue(counter.plan(3, 4, true, true).urgency() >= 5);
    }
}
