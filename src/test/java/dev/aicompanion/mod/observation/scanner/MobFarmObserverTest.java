package dev.aicompanion.mod.observation.scanner;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MobFarmObserverTest {
    @Test
    void testSpawnerFarmDetected() {
        assertTrue(MobFarmObserver.detectFromCounts(1, 2, 3, BlockPos.ORIGIN).isPresent());
    }
}
