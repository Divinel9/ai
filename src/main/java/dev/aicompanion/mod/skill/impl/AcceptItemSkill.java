package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.entity.ItemEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;

import java.util.List;

/**
 * Accepts an item from the owner player into companion inventory.
 * The companion moves toward the player and picks up nearby dropped items.
 */
public final class AcceptItemSkill implements Skill {
    private int ticksElapsed;
    private int pickedUpCount;
    private static final int TIMEOUT_TICKS = 200;
    private static final double PICKUP_RANGE = 2.5D;

    @Override
    public String name() { return "accept_item"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("accept_item")
            .controls(ControlLane.MOVE, ControlLane.LOOK)
            .timeoutTicks(200)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.INVENTORY_FULL, FailureCode.TARGET_GONE)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        return tick(companion, SkillContext.legacy());
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        ticksElapsed++;

        // Resolve target player from ctx or fall back to owner
        ServerPlayerEntity target = resolveTargetPlayer(companion, ctx);
        if (target == null) {
            return SkillResult.failed(FailureCode.TARGET_GONE, "Owner not found", true);
        }

        double distSq = companion.squaredDistanceTo(target);
        if (distSq > 9.0) {
            companion.getNavigation().startMovingTo(target, 1.0);
            companion.getLookControl().lookAt(target, 30.0F, 30.0F);
            return SkillResult.running("Moving to player", (float) ticksElapsed / TIMEOUT_TICKS);
        }

        var inv = companion.getInventoryController();
        if (inv != null && inv.estimatedFreeCapacity() <= 0) {
            return SkillResult.failed(FailureCode.INVENTORY_FULL, "Inventory full", true);
        }

        // Actively pick up nearby item entities
        if (companion.getWorld() instanceof ServerWorld serverWorld && inv != null) {
            Box pickupBox = companion.getBoundingBox().expand(PICKUP_RANGE);
            List<ItemEntity> items = serverWorld.getEntitiesByClass(
                ItemEntity.class, pickupBox, e -> e.isAlive() && !e.isRemoved());
            for (ItemEntity itemEntity : items) {
                // Check capacity before each pickup to avoid overflow
                if (inv.estimatedFreeCapacity() <= 0) {
                    break;
                }
                int countBefore = inv.totalItemCount();
                inv.add(itemEntity.getStack().copy());
                // Only discard the entity if the item was actually added
                if (inv.totalItemCount() > countBefore) {
                    itemEntity.discard();
                    pickedUpCount++;
                }
            }
        }

        // If we stopped because inventory is full, report it
        if (inv != null && inv.estimatedFreeCapacity() <= 0 && pickedUpCount > 0) {
            return SkillResult.success("Accepted " + pickedUpCount + " item(s), inventory now full");
        }

        if (pickedUpCount > 0 && ticksElapsed > 40) {
            return SkillResult.success("Accepted " + pickedUpCount + " item(s)");
        }

        if (ticksElapsed > TIMEOUT_TICKS) {
            if (pickedUpCount > 0) {
                return SkillResult.success("Accepted " + pickedUpCount + " item(s)");
            }
            return SkillResult.success("Accept item completed (no items dropped)");
        }
        return SkillResult.running("Waiting for item", (float) ticksElapsed / TIMEOUT_TICKS);
    }

    @Override
    public void cancel() {
        this.ticksElapsed = 0;
        this.pickedUpCount = 0;
    }

    private ServerPlayerEntity resolveTargetPlayer(CompanionEntity companion, SkillContext ctx) {
        if (ctx.hasTargetEntity() && companion.getWorld() instanceof ServerWorld sw) {
            var entity = sw.getEntity(ctx.targetEntityId());
            if (entity instanceof ServerPlayerEntity player) return player;
        }
        if (ctx.hasInitiator() && companion.getWorld() instanceof ServerWorld sw) {
            var entity = sw.getPlayerByUuid(ctx.initiatorPlayerId());
            if (entity instanceof ServerPlayerEntity sp) return sp;
        }
        return companion.getOwnerPlayer();
    }
}
