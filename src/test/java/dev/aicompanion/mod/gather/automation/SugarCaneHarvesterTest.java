package dev.aicompanion.mod.gather.automation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class SugarCaneHarvesterTest {
    @Test
    void harvestsUpperSugarCaneBlocksOnly() {
        BlockPos base = new BlockPos(0, 64, 0);
        List<BlockPos> targets = SugarCaneHarvester.harvestSugarCane(
            base,
            pos -> pos.getY() >= 64 && pos.getY() <= 66 ? Blocks.SUGAR_CANE.getDefaultState() : Blocks.SAND.getDefaultState()
        );

        assertEquals(List.of(base.up(), base.up(2)), targets);
    }
}
