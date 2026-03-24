package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class UtilityWorkstationUpgradePathTest {
    @Test
    void testPlanUpgradePath() {
        UtilityWorkstationUpgradePath path = new UtilityWorkstationUpgradePath();
        assertEquals("utility:upgrade_path:current=anvil:next=smithing_table:stages=4", path.planUpgradePath("anvil", List.of("iron_ingot", "planks")));
    }
}
