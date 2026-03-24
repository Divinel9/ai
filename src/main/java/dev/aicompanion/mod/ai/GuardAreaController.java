package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionFollowOwnerGoal;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

public final class GuardAreaController {
    public void tick(CompanionEntity companion) {
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.GUARD_AREA) {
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

        double radius = companion.getBehaviorSettings().getRequestedGuardRadius();
        if (!companion.getBlockPos().isWithinDistance(anchor, radius)) {
            companion.getNavigation().startMovingTo(
                anchor.getX() + 0.5D,
                anchor.getY(),
                anchor.getZ() + 0.5D,
                CompanionFollowOwnerGoal.runtimeMovementSpeedMultiplier(companion)
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("guard:returning");
            return;
        }

        companion.getNavigation().stop();
        companion.getLookControl().lookAt(owner, 20.0F, (float) companion.getMaxLookPitchChange());
        companion.getBehaviorSettings().setLastWorkCycleSummary("guard:holding");
    }
}
