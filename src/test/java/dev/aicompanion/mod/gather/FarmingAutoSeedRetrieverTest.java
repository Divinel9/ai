package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingAutoSeedRetrieverTest {
    @Test
    void testRetrieveSeedsFromStorage() {
        FarmingAutoSeedRetriever retriever = new FarmingAutoSeedRetriever();

        FarmingAutoSeedRetriever.SeedRetrievalPlan plan = retriever.retrieveSeedsFromStorage("wheat", 48, new BlockPos(3, 64, 7));

        assertEquals("wheat", plan.cropType());
        assertEquals(48, plan.needed());
        assertEquals(32, plan.retrieved());
        assertEquals(2, plan.batches());
    }
}
