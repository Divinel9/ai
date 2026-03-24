package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class FarmingCropRotationPlannerTest {
    @Test
    void testPlanRotation() {
        FarmingCropRotationPlanner planner = new FarmingCropRotationPlanner();

        assertEquals("wheat", planner.planRotation("field_a", List.of()));
        assertEquals("potato", planner.planRotation("field_a", List.of("wheat", "wheat", "wheat", "wheat")));
        assertEquals("beetroot", planner.planRotation("field_b", List.of("wheat", "potato", "carrot")));
    }
}
