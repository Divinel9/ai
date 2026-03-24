package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class SpatialMemoryHeatmapTest {

    @Test
    void testSpatialEventRecording() {
        SpatialMemoryHeatmap heatmap = new SpatialMemoryHeatmap();
        heatmap.recordSpatialEvent(new BlockPos(3, 64, 3), "tag.gather");
        heatmap.recordSpatialEvent(new BlockPos(7, 64, 7), "tag.gather");
        heatmap.recordSpatialEvent(new BlockPos(10, 64, 10), "tag.gather");

        List<String> hotspots = heatmap.identifyHotspots("tag.gather", 2);

        assertEquals(1, hotspots.size());
        assertTrue(hotspots.getFirst().contains("tag.gather@cell=0,0:count=3"));
    }

    @Test
    void testHotspotIdentification() {
        SpatialMemoryHeatmap heatmap = new SpatialMemoryHeatmap();
        for (int i = 0; i < 3; i++) {
            heatmap.recordSpatialEvent(new BlockPos(32 + i, 64, 32 + i), "tag.danger");
        }
        for (int i = 0; i < 4; i++) {
            heatmap.recordSpatialEvent(new BlockPos(64 + i, 64, 64 + i), "tag.danger");
        }

        List<String> hotspots = heatmap.identifyHotspots("tag.danger", 2);

        assertEquals(2, hotspots.size());
        assertTrue(hotspots.getFirst().contains("count=4"));
    }
}
