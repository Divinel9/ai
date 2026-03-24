package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.observation.scanner.LightLevelMonitor;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class DarkAreaScoutTriggerTest {
    @Test
    void testDarkCaveFound() {
        LightLevelMonitor.LightReport report = new LightLevelMonitor.LightReport(List.of(new BlockPos(3, 20, 4)), 2);
        assertEquals(new BlockPos(3, 20, 4), new DarkAreaScoutTrigger().findDarkArea(report).orElseThrow());
    }
}
