package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UtilityShieldCustomizerTest {
    @Test
    void testPlanShieldDesign() {
        UtilityShieldCustomizer customizer = new UtilityShieldCustomizer();
        assertEquals("utility:shield:pattern=stripe:color=blue:durability=336", customizer.planShieldDesign("stripe", "blue"));
    }
}
