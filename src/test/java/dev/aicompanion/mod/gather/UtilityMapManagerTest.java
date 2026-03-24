package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityMapManagerTest {
    @Test
    void testTrackExploration() {
        UtilityMapManager manager = new UtilityMapManager();

        manager.trackExploration(new BlockPos(0, 64, 0), 1);
        manager.trackExploration(new BlockPos(140, 64, 0), 1);

        assertEquals("utility:map_track:id=1:percent=8", manager.emitExplorationCode(1));
    }
}
