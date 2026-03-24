package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityFurnaceManagerTest {
    @Test
    void testBalanceLoad() {
        UtilityFurnaceManager manager = new UtilityFurnaceManager();

        assertEquals(
            "utility:furnace_balance:furnaces=2:items=3",
            manager.emitBalanceCode(manager.balanceLoad(List.of(BlockPos.ORIGIN, new BlockPos(1, 64, 0)), List.of("iron_ore", "gold_ore", "sand")))
        );
    }
}
