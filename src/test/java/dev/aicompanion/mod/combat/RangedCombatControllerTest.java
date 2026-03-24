package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.RangedCombatController;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

final class RangedCombatControllerTest {
    @Test
    void testRangedWeaponDecision() {
        RangedCombatController controller = new RangedCombatController();
        assertTrue(controller.shouldUseRangedWeapon(12.0D, true));
        assertFalse(controller.shouldUseRangedWeapon(3.0D, true));
    }

    @Test
    void testShootingPositionCalculation() {
        RangedCombatController controller = new RangedCombatController();
        Vec3d position = controller.calculateShootingPosition(new Vec3d(10.0D, 64.0D, 0.0D), Vec3d.ZERO);
        assertEquals(-2.0D, position.x, 1.0E-6D);
    }

    @Test
    void testAmmoManagement() {
        RangedCombatController controller = new RangedCombatController();
        int ammoCount = controller.getAmmoCount(List.of(
            new ItemStack(Items.ARROW, 4),
            new ItemStack(Items.SPECTRAL_ARROW, 5)
        ));
        assertEquals(9, ammoCount);
        assertTrue(controller.isAmmoLow());
    }
}
