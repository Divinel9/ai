package dev.aicompanion.mod.combat.strategy;

import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;

public final class GroupFormationManager {
    public static final int FORMATION_UPDATE_INTERVAL = 10;
    public static final double TANK_OFFSET = 2.0D;
    public static final double SUPPORT_OFFSET = 3.0D;
    public static final double RANGED_OFFSET = 10.0D;
    public static final double HEAVY_ARMOR_THRESHOLD = 5.0D;
    public static final double DEFENSIVE_FORMATION_HEALTH_THRESHOLD = 0.4D;
    public static final int SCATTER_ENEMY_COUNT = 5;

    public CombatRole autoAssignRole(ItemStack mainHand, ItemStack offHand, ItemStack chestplate) {
        String mainName = itemName(mainHand);
        String offName = itemName(offHand);
        String chestName = itemName(chestplate);
        if (mainName.contains("bow") || mainName.contains("crossbow")) {
            return CombatRole.RANGED;
        }
        if (offName.contains("shield") || armorWeight(chestName) >= HEAVY_ARMOR_THRESHOLD) {
            return CombatRole.TANK;
        }
        return CombatRole.SUPPORT;
    }

    public Vec3d calculateRolePosition(CombatRole role, Vec3d targetPos, Vec3d playerPos) {
        Vec3d target = targetPos == null ? Vec3d.ZERO : targetPos;
        Vec3d player = playerPos == null ? Vec3d.ZERO : playerPos;
        Vec3d rawDirection = target.subtract(player);
        Vec3d direction = new Vec3d(rawDirection.x, 0.0D, rawDirection.z);
        if (direction.lengthSquared() < 1.0E-6D) {
            direction = new Vec3d(1.0D, 0.0D, 0.0D);
        } else {
            direction = direction.normalize();
        }
        Vec3d lateral = new Vec3d(-direction.z, 0.0D, direction.x);
        return switch (role == null ? CombatRole.SUPPORT : role) {
            case TANK -> target.subtract(direction.multiply(TANK_OFFSET));
            case SUPPORT -> player.add(lateral.multiply(SUPPORT_OFFSET));
            case RANGED -> target.subtract(direction.multiply(RANGED_OFFSET));
        };
    }

    public boolean shouldSwitchFormation(double companionHealthPct, int enemyCount) {
        return companionHealthPct <= DEFENSIVE_FORMATION_HEALTH_THRESHOLD || enemyCount >= SCATTER_ENEMY_COUNT;
    }

    private static String itemName(ItemStack stack) {
        return stack == null ? "" : stack.getItem().toString().toLowerCase();
    }

    private static double armorWeight(String chestName) {
        if (chestName.contains("netherite")) {
            return 8.0D;
        }
        if (chestName.contains("diamond")) {
            return 7.0D;
        }
        if (chestName.contains("iron")) {
            return 5.5D;
        }
        if (chestName.contains("chainmail")) {
            return 4.0D;
        }
        return 2.0D;
    }

    public enum CombatRole {
        TANK,
        SUPPORT,
        RANGED
    }
}
