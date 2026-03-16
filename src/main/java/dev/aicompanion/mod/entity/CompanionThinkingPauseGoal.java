package dev.aicompanion.mod.entity;

import java.util.EnumSet;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.MathHelper;

public final class CompanionThinkingPauseGoal extends Goal {
    private final CompanionEntity companion;
    private int pauseTicks;
    private float scanYaw;

    public CompanionThinkingPauseGoal(CompanionEntity companion) {
        this.companion = companion;
        this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    @Override
    public boolean canStart() {
        if (this.companion.isInFirstContactSequence() || this.companion.getPerceptionSnapshot().nearbyHostileCount() > 0) {
            return false;
        }

        ServerPlayerEntity owner = this.companion.getOwnerPlayer();
        return owner != null
            && this.companion.squaredDistanceTo(owner) <= 64.0D
            && this.companion.getNavigation().isIdle()
            && this.companion.getRandom().nextInt(120) == 0;
    }

    @Override
    public boolean shouldContinue() {
        return this.pauseTicks > 0;
    }

    @Override
    public void start() {
        this.pauseTicks = 20 + this.companion.getRandom().nextInt(25);
        this.scanYaw = this.companion.getYaw() + this.companion.getRandom().nextBetween(-55, 55);
        this.companion.getNavigation().stop();
    }

    @Override
    public void tick() {
        this.pauseTicks--;
        float targetYaw = this.scanYaw + MathHelper.sin(this.pauseTicks * 0.2F) * 20.0F;
        this.companion.setYaw(targetYaw);
        this.companion.setHeadYaw(targetYaw);
    }

    @Override
    public void stop() {
        this.pauseTicks = 0;
    }
}
