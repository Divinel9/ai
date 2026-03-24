package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class UtilityCampfireCookingTest {
    @Test
    void testPlanCampfireCooking() {
        UtilityCampfireCooking cooking = new UtilityCampfireCooking();

        assertEquals("utility:campfire:slots=4:foods=3:first=beef", cooking.planCampfireCooking(List.of("beef", "salmon", "potato"), 4));
    }
}
