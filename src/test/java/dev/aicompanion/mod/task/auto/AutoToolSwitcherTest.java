package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import java.util.Optional;
import net.minecraft.block.Blocks;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoToolSwitcherTest {
    @Test
    void testPickaxeForStone() {
        InventoryController inventory = Mockito.mock(InventoryController.class);
        Mockito.when(inventory.countMatchingTarget("pickaxe")).thenReturn(1);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getInventoryController()).thenReturn(inventory);

        assertEquals(Optional.of(0), new AutoToolSwitcher().selectBestTool(companion, Blocks.STONE));
    }
}
