package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class PoiNetworkGraphTest {

    @Test
    void testPoiDistanceCalculation() {
        PoiNetworkGraph graph = new PoiNetworkGraph();
        graph.addPoi("home", BlockPos.ORIGIN, PoiNetworkGraph.POI_TYPE_HOME);
        graph.addPoi("mine", new BlockPos(3, 64, 4), PoiNetworkGraph.POI_TYPE_MINE);

        assertEquals(5.0D, graph.calculateDistance("home", "mine"), 0.0001D);
    }

    @Test
    void testNearestPoiSearch() {
        PoiNetworkGraph graph = new PoiNetworkGraph();
        graph.addPoi("farm-a", new BlockPos(20, 64, 20), PoiNetworkGraph.POI_TYPE_FARM);
        graph.addPoi("farm-b", new BlockPos(5, 64, 5), PoiNetworkGraph.POI_TYPE_FARM);

        assertEquals("farm-b", graph.findNearestPoi(BlockPos.ORIGIN, PoiNetworkGraph.POI_TYPE_FARM).orElseThrow());
    }
}
