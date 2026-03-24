package dev.aicompanion.mod.observation.scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class CaveMapperTest {
    @Test
    void testBranchingCaveMapped() {
        Map<BlockPos, Integer> connectivity = new LinkedHashMap<>();
        BlockPos branch = new BlockPos(0, 32, 0);
        BlockPos deadEnd = new BlockPos(1, 32, 0);
        connectivity.put(branch, 4);
        connectivity.put(deadEnd, 1);

        CaveMapper.CaveMap caveMap = CaveMapper.mapCave(connectivity, Set.of(branch));

        assertEquals(1, caveMap.branchPoints().size());
        assertEquals(1, caveMap.deadEnds().size());
        assertEquals(1, caveMap.hazardSpots().size());
    }
}
