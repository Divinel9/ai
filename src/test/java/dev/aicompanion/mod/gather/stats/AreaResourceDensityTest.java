package dev.aicompanion.mod.gather.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AreaResourceDensityTest {
    @Test
    void classifiesHighDensityWithinSameChunk() {
        AreaResourceDensity density = new AreaResourceDensity();
        BlockPos chunkPos = new BlockPos(8, 64, 8);

        for (int i = 0; i < 20; i++) {
            density.recordResource(chunkPos.add(i % 4, 0, i / 4), "iron");
        }

        assertEquals("high", density.getDensity(chunkPos, "iron"));
        assertEquals("high", density.getDensity(chunkPos));
    }
}
