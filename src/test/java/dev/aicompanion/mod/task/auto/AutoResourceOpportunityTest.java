package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AutoResourceOpportunityTest {
    @Test
    void testSurfaceOreDetected() {
        AutoResourceOpportunity detector = new AutoResourceOpportunity();
        AutoResourceOpportunity.ResourceOpportunity opportunity = detector.detectOpportunity(List.of(
            new AutoResourceOpportunity.ResourceSample("iron_ore", 3, BlockPos.ORIGIN)
        )).orElseThrow();

        assertEquals("iron_ore", opportunity.resourceId());
    }
}
