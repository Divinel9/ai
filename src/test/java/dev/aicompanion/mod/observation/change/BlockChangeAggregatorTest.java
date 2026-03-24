package dev.aicompanion.mod.observation.change;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class BlockChangeAggregatorTest {
    @Test
    void testExplosionPatternDetected() {
        BlockChangeAggregator.BlockChangeSummary summary = new BlockChangeAggregator().aggregate(
            List.of(
                new BlockChangeAggregator.BlockChangeEvent(new BlockPos(0, 64, 0), BlockChangeAggregator.ChangeType.BROKEN, 20),
                new BlockChangeAggregator.BlockChangeEvent(new BlockPos(1, 64, 0), BlockChangeAggregator.ChangeType.BROKEN, 30),
                new BlockChangeAggregator.BlockChangeEvent(new BlockPos(2, 64, 0), BlockChangeAggregator.ChangeType.BROKEN, 40)
            ),
            BlockChangeAggregator.AGGREGATION_WINDOW_TICKS
        );
        assertEquals("broken", summary.dominantType());
    }
}
