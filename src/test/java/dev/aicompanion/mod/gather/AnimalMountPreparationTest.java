package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AnimalMountPreparationTest {
    @Test
    void testPrepareMounting() {
        AnimalMountPreparation preparation = new AnimalMountPreparation();

        AnimalMountPreparation.MountPlan plan = preparation.prepareMounting("horse:1", 80);

        assertFalse(plan.tameReady());
        assertTrue(plan.saddleReady());
        assertTrue(plan.armorReady());
    }
}
