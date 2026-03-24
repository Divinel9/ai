package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.GroupFormationManager;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

final class GroupFormationManagerTest {
    @Test
    void testRoleAssignment() {
        GroupFormationManager manager = new GroupFormationManager();
        assertEquals(
            GroupFormationManager.CombatRole.RANGED,
            manager.autoAssignRole(new ItemStack(Items.BOW), ItemStack.EMPTY, ItemStack.EMPTY)
        );
        assertEquals(
            GroupFormationManager.CombatRole.TANK,
            manager.autoAssignRole(new ItemStack(Items.IRON_SWORD), new ItemStack(Items.SHIELD), new ItemStack(Items.IRON_CHESTPLATE))
        );
    }

    @Test
    void testRolePositionCalculation() {
        GroupFormationManager manager = new GroupFormationManager();
        Vec3d tank = manager.calculateRolePosition(GroupFormationManager.CombatRole.TANK, new Vec3d(10.0D, 64.0D, 0.0D), Vec3d.ZERO);
        Vec3d ranged = manager.calculateRolePosition(GroupFormationManager.CombatRole.RANGED, new Vec3d(10.0D, 64.0D, 0.0D), Vec3d.ZERO);

        assertEquals(8.0D, tank.x, 1.0E-6D);
        assertEquals(0.0D, ranged.z, 1.0E-6D);
        assertTrue(ranged.x < tank.x);
    }

    @Test
    void testAutoRoleFromEquipment() {
        GroupFormationManager manager = new GroupFormationManager();
        assertEquals(
            GroupFormationManager.CombatRole.SUPPORT,
            manager.autoAssignRole(new ItemStack(Items.STONE_SWORD), ItemStack.EMPTY, new ItemStack(Items.LEATHER_CHESTPLATE))
        );
    }

    @Test
    void testFormationSwitchTrigger() {
        GroupFormationManager manager = new GroupFormationManager();
        assertTrue(manager.shouldSwitchFormation(0.3D, 1));
        assertTrue(manager.shouldSwitchFormation(0.9D, 5));
    }
}
