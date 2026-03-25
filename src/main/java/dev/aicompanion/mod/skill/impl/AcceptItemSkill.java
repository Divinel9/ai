package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Accepts an item from the owner player into companion inventory.
 * The companion moves toward the player and picks up nearby dropped items.
 */
public final class AcceptItemSkill implements Skill {
    private int ticksElapsed;
    private static final int TIMEOUT_TICKS = 200;

    @Override
    public String name() { return "accept_item"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("accept_item")
            .controls(ControlLane.MOVE, ControlLane.LOOK)
            .timeoutTicks(200)
            .preconditions(Precondition.lifecycleReady())
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        ticksElapsed++;
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            return SkillResult.failed("Owner not found");
        }
        double distSq = companion.squaredDistanceTo(owner);
        if (distSq > 9.0) {
            companion.getNavigation().startMovingTo(owner, 1.0);
            return SkillResult.running("Moving to owner");
        }
        var inv = companion.getInventoryController();
        if (inv != null && inv.estimatedFreeCapacity() <= 0) {
            return SkillResult.failed("Inventory full");
        }
        if (ticksElapsed > TIMEOUT_TICKS) {
            return SkillResult.success("Accept item completed");
        }
        return SkillResult.running("Waiting for item");
    }

    @Override
    public void cancel() {}
}
