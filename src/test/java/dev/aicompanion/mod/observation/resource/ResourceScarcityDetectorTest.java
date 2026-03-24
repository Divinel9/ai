package dev.aicompanion.mod.observation.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class ResourceScarcityDetectorTest {
    @Test
    void testDepletedIronOre() {
        Map<String, ResourceScarcityDetector.ScarcityLevel> scarcity = ResourceScarcityDetector.detectScarcityFromCounts(
            Map.of("iron", 0, "coal", 15)
        );
        assertEquals(ResourceScarcityDetector.ScarcityLevel.DEPLETED, scarcity.get("iron"));
        assertEquals(ResourceScarcityDetector.ScarcityLevel.NORMAL, scarcity.get("coal"));
    }
}
