package dev.aicompanion.mod.combat.strategy;

import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;

public final class RangedCombatController {
    public static final double RANGED_OPTIMAL_DISTANCE = 12.0D;
    public static final double RANGED_MIN_DISTANCE = 5.0D;
    public static final int SHOOTING_POSITION_SEARCH_RADIUS = 5;
    public static final int LOW_AMMO_THRESHOLD = 10;

    private int lastAmmoCount;

    public boolean shouldUseRangedWeapon(double distanceToTarget, boolean hasAmmo) {
        return hasAmmo && distanceToTarget >= RANGED_MIN_DISTANCE;
    }

    public Vec3d calculateShootingPosition(Vec3d targetPos, Vec3d currentPos) {
        Vec3d target = targetPos == null ? Vec3d.ZERO : targetPos;
        Vec3d current = currentPos == null ? Vec3d.ZERO : currentPos;
        Vec3d rawFromTarget = current.subtract(target);
        Vec3d fromTarget = new Vec3d(rawFromTarget.x, 0.0D, rawFromTarget.z);
        if (fromTarget.lengthSquared() < 1.0E-6D) {
            fromTarget = new Vec3d(1.0D, 0.0D, 0.0D);
        } else {
            fromTarget = fromTarget.normalize();
        }
        return target.add(fromTarget.multiply(RANGED_OPTIMAL_DISTANCE));
    }

    public int getAmmoCount(List<ItemStack> inventory) {
        int count = 0;
        if (inventory != null) {
            for (ItemStack stack : inventory) {
                String name = stack == null ? "" : stack.getItem().toString().toLowerCase();
                if (name.contains("arrow") || name.contains("bolt")) {
                    count += Math.max(1, stack.getCount());
                }
            }
        }
        this.lastAmmoCount = count;
        return count;
    }

    public boolean isAmmoLow() {
        return this.lastAmmoCount > 0 && this.lastAmmoCount < LOW_AMMO_THRESHOLD;
    }
}
