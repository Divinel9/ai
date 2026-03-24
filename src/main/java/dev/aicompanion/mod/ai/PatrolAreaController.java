package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionFollowOwnerGoal;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

public final class PatrolAreaController {
    public void tick(CompanionEntity companion) {
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.PATROL_AREA) {
            return;
        }

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null || companion.isInFirstContactSequence()) {
            return;
        }

        BlockPos anchor = companion.getBehaviorSettings().getRequestedGuardAnchor();
        if (anchor == null) {
            anchor = companion.getBlockPos().toImmutable();
            companion.getBehaviorSettings().setRequestedGuardAnchor(anchor);
        }

        double radius = Math.max(4.0D, companion.getBehaviorSettings().getRequestedGuardRadius());
        if (!companion.getBlockPos().isWithinDistance(anchor, radius * 1.35D)) {
            companion.getNavigation().startMovingTo(
                anchor.getX() + 0.5D,
                anchor.getY(),
                anchor.getZ() + 0.5D,
                CompanionFollowOwnerGoal.runtimeMovementSpeedMultiplier(companion)
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("patrol:returning");
            return;
        }

        BlockPos waypoint = waypointFor(companion.getWorld().getTime(), anchor, radius);
        if (companion.getBlockPos().isWithinDistance(waypoint, 1.6D)) {
            companion.getNavigation().stop();
            companion.getLookControl().lookAt(owner, 20.0F, (float) companion.getMaxLookPitchChange());
            companion.getBehaviorSettings().setLastWorkCycleSummary("patrol:holding");
            return;
        }

        companion.getNavigation().startMovingTo(
            waypoint.getX() + 0.5D,
            waypoint.getY(),
            waypoint.getZ() + 0.5D,
            CompanionFollowOwnerGoal.runtimeMovementSpeedMultiplier(companion)
        );
        companion.getBehaviorSettings().setLastWorkCycleSummary("patrol:moving");
    }

    private BlockPos waypointFor(long worldTime, BlockPos anchor, double radius) {
        int step = (int) ((worldTime / 80L) % 4L);
        int offset = Math.max(2, (int) Math.round(Math.min(6.0D, radius * 0.6D)));
        return switch (step) {
            case 0 -> anchor.add(offset, 0, 0);
            case 1 -> anchor.add(0, 0, offset);
            case 2 -> anchor.add(-offset, 0, 0);
            default -> anchor.add(0, 0, -offset);
        };
    }
}
