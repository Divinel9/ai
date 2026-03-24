package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class AnimalPastureRotationTest {
    @Test
    void testPlanPastureRotation() {
        AnimalPastureRotation rotation = new AnimalPastureRotation();

        List<String> plan = rotation.planPastureRotation(List.of("north", "south"), 6);

        assertEquals(2, plan.size());
        assertEquals("animal:pasture_rotation:id=north:herd_chunk=3", plan.get(0));
    }
}
