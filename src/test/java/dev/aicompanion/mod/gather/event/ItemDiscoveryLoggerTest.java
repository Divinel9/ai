package dev.aicompanion.mod.gather.event;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ItemDiscoveryLoggerTest {
    @Test
    void returnsLatestDiscoveriesInReverseTimeOrder() {
        ItemDiscoveryLogger logger = new ItemDiscoveryLogger();
        for (int i = 0; i < 5; i++) {
            logger.logDiscovery("iron", new BlockPos(i, 64, i), i);
        }

        List<ItemDiscoveryLogger.Discovery> discoveries = logger.getDiscoveries(5);
        assertEquals(5, discoveries.size());
        assertEquals(4L, discoveries.getFirst().tick());
    }
}
