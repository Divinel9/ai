package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Maintain personal space.
 * Don't stand too close to player. Don't block doorways. Polite positioning.
 */
public final class CompanionPersonalSpace {
    private static final double MIN_PLAYER_DISTANCE = 2.0;
    private static final double IDEAL_PLAYER_DISTANCE = 3.5;
    private static final double DOORWAY_CHECK_RADIUS = 1.5;
    private static final int REPOSITION_COOLDOWN = 20;

    private int cooldown;

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) {
                this.cooldown--;
                return;
            }

            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return;

            double distSq = companion.squaredDistanceTo(owner);

            if (distSq < MIN_PLAYER_DISTANCE * MIN_PLAYER_DISTANCE) {
                moveAwayFrom(companion, owner.getPos());
                this.cooldown = REPOSITION_COOLDOWN;
                return;
            }

            if (isBlockingDoorway(companion)) {
                Vec3d offset = companion.getPos().add(
                        (Math.random() - 0.5) * 2.0, 0, (Math.random() - 0.5) * 2.0);
                companion.getNavigation().startMovingTo(offset.x, offset.y, offset.z, 0.6);
                this.cooldown = REPOSITION_COOLDOWN;
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionPersonalSpace] Swallowed exception", ignored); // safety
        }
    }

    private void moveAwayFrom(CompanionEntity companion, Vec3d from) {
        Vec3d dir = companion.getPos().subtract(from).normalize();
        Vec3d target = companion.getPos().add(dir.multiply(IDEAL_PLAYER_DISTANCE - MIN_PLAYER_DISTANCE));
        companion.getNavigation().startMovingTo(target.x, target.y, target.z, 0.7);
    }

    private boolean isBlockingDoorway(CompanionEntity companion) {
        BlockPos pos = companion.getBlockPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos check = pos.add(dx, 0, dz);
                BlockState state = companion.getWorld().getBlockState(check);
                if (state.getBlock() instanceof DoorBlock) {
                    double dist = companion.getPos().distanceTo(Vec3d.ofCenter(check));
                    if (dist < DOORWAY_CHECK_RADIUS) return true;
                }
            }
        }
        return false;
    }

    public String statusCode() {
        return "personal_space:cooldown=" + this.cooldown;
    }
}
