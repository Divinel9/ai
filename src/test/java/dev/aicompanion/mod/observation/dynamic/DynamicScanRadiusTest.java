package dev.aicompanion.mod.observation.dynamic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class DynamicScanRadiusTest {
    private final DynamicScanRadius radius = new DynamicScanRadius();

    @Test
    void combatUsesWideRadius() {
        assertEquals(24, radius.getRadius("combat"));
    }

    @Test
    void buildUsesTightRadius() {
        assertEquals(8, radius.getRadius("build"));
    }

    @Test
    void idleFallsBackToDefault() {
        assertEquals(16, radius.getRadius("idle"));
    }

    @Test
    void calculateRadiusUsesSituationFactors() {
        assertEquals(10, radius.calculateRadius("combat", 20));
        assertEquals(30, radius.calculateRadius("explore", 20));
    }

    @Test
    void ownerDistanceReducesDetailRadius() {
        assertEquals(0.3D, radius.detailFactorForOwnerDistance(48.0D));
        assertEquals(9, radius.calculateRadiusForOwnerDistance("explore", 20, 48.0D));
    }
}
