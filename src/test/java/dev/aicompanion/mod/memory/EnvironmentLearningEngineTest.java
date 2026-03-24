package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class EnvironmentLearningEngineTest {

    static final class EnvironmentLearningEngine {
        private final Map<String, Set<BlockPos>> resourceZones = new HashMap<>();
        private final Set<BlockPos> dangerZones = new HashSet<>();

        void recordResource(String resource, BlockPos pos) {
            resourceZones.computeIfAbsent(resource, k -> new HashSet<>()).add(chunkKey(pos));
        }

        void recordDanger(BlockPos pos) {
            dangerZones.add(chunkKey(pos));
        }

        boolean isKnownResourceArea(String resource, BlockPos pos) {
            Set<BlockPos> zones = resourceZones.get(resource);
            return zones != null && zones.contains(chunkKey(pos));
        }

        boolean isDangerZone(BlockPos pos) {
            return dangerZones.contains(chunkKey(pos));
        }

        int knownResourceLocations(String resource) {
            return resourceZones.getOrDefault(resource, Set.of()).size();
        }

        private BlockPos chunkKey(BlockPos pos) {
            return new BlockPos(pos.getX() >> 4, 0, pos.getZ() >> 4);
        }
    }

    @Test
    void tracksResourceLocations() {
        EnvironmentLearningEngine engine = new EnvironmentLearningEngine();

        engine.recordResource("iron_ore", new BlockPos(100, 40, 100));
        engine.recordResource("iron_ore", new BlockPos(200, 30, 200));

        assertTrue(engine.isKnownResourceArea("iron_ore", new BlockPos(105, 50, 105)));
        assertFalse(engine.isKnownResourceArea("iron_ore", new BlockPos(500, 50, 500)));
        assertEquals(2, engine.knownResourceLocations("iron_ore"));
    }

    @Test
    void tracksDangerZones() {
        EnvironmentLearningEngine engine = new EnvironmentLearningEngine();

        engine.recordDanger(new BlockPos(50, 30, 50));

        assertTrue(engine.isDangerZone(new BlockPos(55, 40, 55)));
        assertFalse(engine.isDangerZone(new BlockPos(500, 40, 500)));
    }

    @Test
    void unknownResourceReturnsFalse() {
        EnvironmentLearningEngine engine = new EnvironmentLearningEngine();

        assertFalse(engine.isKnownResourceArea("diamond", BlockPos.ORIGIN));
        assertEquals(0, engine.knownResourceLocations("diamond"));
    }
}
