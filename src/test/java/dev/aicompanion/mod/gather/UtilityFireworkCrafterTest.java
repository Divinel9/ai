package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class UtilityFireworkCrafterTest {
    @Test
    void testPlanFirework() {
        UtilityFireworkCrafter crafter = new UtilityFireworkCrafter();
        assertEquals("utility:firework:flight=3:color=red:shape=star", crafter.planFirework(3, List.of("red", "blue"), "star"));
    }
}
