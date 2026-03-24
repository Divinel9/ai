package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class AutoChestOrganizerTest {
    @Test
    void testItemsCategorized() {
        AutoChestOrganizer.OrganizationPlan plan = new AutoChestOrganizer().planOrganization(Map.of(
            "iron_ore", 12,
            "bread", 4,
            "stone_pickaxe", 1
        ));

        assertEquals(3, plan.categoryCount());
    }
}
