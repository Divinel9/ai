package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Use compass: point toward spawn/lodestone, report direction to important locations,
 * navigate using compass direction.
 */
public final class CompassController {
    private static final int CHECK_INTERVAL = 400;

    private int cooldown;

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) { this.cooldown--; return; }
            this.cooldown = CHECK_INTERVAL;

            if (companion.getWorld().isClient()) return;

            ItemStack mainHand = companion.getMainHandStack();
            if (!mainHand.isOf(Items.COMPASS)) return;

            BlockPos spawnPos = companion.getWorld().getSpawnPos();
            BlockPos currentPos = companion.getBlockPos();

            double dx = spawnPos.getX() - currentPos.getX();
            double dz = spawnPos.getZ() - currentPos.getZ();
            double distance = Math.sqrt(dx * dx + dz * dz);
            String direction = computeDirection(dx, dz);

            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "compass:spawn_direction:" + direction + ":distance=" + (int) distance);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[CompassController] Swallowed exception", e); // Silently recover
        }
    }

    public String execute(CompanionEntity companion) {
        try {
            if (companion.getWorld().isClient()) return "error:client_side";

            BlockPos spawnPos = companion.getWorld().getSpawnPos();
            BlockPos currentPos = companion.getBlockPos();
            double dx = spawnPos.getX() - currentPos.getX();
            double dz = spawnPos.getZ() - currentPos.getZ();
            double distance = Math.sqrt(dx * dx + dz * dz);
            String direction = computeDirection(dx, dz);

            return "compass:spawn:" + direction + ":distance=" + (int) distance;
        } catch (Exception e) {
            return "error:compass_failed";
        }
    }

    private String computeDirection(double dx, double dz) {
        double angle = Math.toDegrees(Math.atan2(dz, dx));
        if (angle < 0) angle += 360;

        if (angle < 22.5 || angle >= 337.5) return "east";
        if (angle < 67.5) return "southeast";
        if (angle < 112.5) return "south";
        if (angle < 157.5) return "southwest";
        if (angle < 202.5) return "west";
        if (angle < 247.5) return "northwest";
        if (angle < 292.5) return "north";
        return "northeast";
    }
}
