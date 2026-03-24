package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class FarmingToolManagerTest {
    @Test
    void testSelectBestTool() {
        FarmingToolManager manager = new FarmingToolManager();

        assertEquals("diamond_hoe@87", manager.selectBestTool("till_farmland", List.of("iron_shovel@40", "diamond_hoe@87")));
        assertEquals(18, manager.checkToolDurability("diamond_hoe@18"));
    }
}
