package dev.aicompanion.mod.skill.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Returns a specified item to the owner player.
 * Semantically identical to give_item but used when the player asked for something back.
 * Tracks dropped ItemEntity for receiver confirmation.
 */
public final class ReturnItemSkill implements Skill {
    private final String item;
    private final int count;
    private int ticksElapsed;
    private boolean itemDropped;
    private final List<ItemEntity> droppedEntities = new ArrayList<>();

    public ReturnItemSkill(String item, int count) {
        this.item = item;
        this.count = Math.max(1, count);
    }

    @Override
    public String name() { return "return_item"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("return_item")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(200)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM, FailureCode.TARGET_GONE, FailureCode.RECEIVER_NOT_CONFIRMED)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        return tick(companion, SkillContext.legacy());
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        ticksElapsed++;

        String resolvedItem = this.item;
        int resolvedCount = this.count;
        JsonObject args = ctx.args();
        if (args != null) {
            if (args.has("item")) resolvedItem = args.get("item").getAsString();
            if (args.has("count")) resolvedCount = Math.max(1, args.get("count").getAsInt());
        }
        if (resolvedItem == null || resolvedItem.isEmpty()) {
            resolvedItem = this.item;
            resolvedCount = this.count;
        }

        ServerPlayerEntity target = resolveTargetPlayer(companion, ctx);
        if (target == null) {
            return SkillResult.failed(FailureCode.TARGET_GONE, "Owner not found", true);
        }

        double distSq = companion.squaredDistanceTo(target);
        if (distSq > 16.0 && !itemDropped) {
            companion.getNavigation().startMovingTo(target, 1.0);
            companion.getLookControl().lookAt(target, 30.0F, 30.0F);
            return SkillResult.running("Moving to player", Math.max(0.01f, Math.min(0.99f, (float) ticksElapsed / 200.0f)));
        }

        if (!itemDropped) {
            var inv = companion.getInventoryController();
            if (inv == null) {
                return SkillResult.failed(FailureCode.NO_ITEM, "No inventory", true);
            }
            List<ItemStack> extracted = inv.extractMatchingStacks(resolvedItem, resolvedCount);
            if (extracted.isEmpty()) {
                return SkillResult.failed(FailureCode.NO_ITEM, "Item not found: " + resolvedItem, true);
            }
            Vec3d toward = target.getPos().subtract(companion.getPos()).normalize().multiply(0.3);
            if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
                return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
            }
            for (ItemStack stack : extracted) {
                ItemEntity drop = companion.dropStack(serverWorld, stack);
                if (drop != null) {
                    drop.setVelocity(toward);
                    if (droppedEntities.size() < 20) {
                        droppedEntities.add(drop);
                    }
                }
            }
            itemDropped = true;
        }

        // Receiver confirmation: check if ALL dropped items were picked up
        boolean allPickedUp = !droppedEntities.isEmpty()
            && droppedEntities.stream().allMatch(e -> e.isRemoved() || !e.isAlive());

        if (allPickedUp) {
            return SkillResult.success("Returned " + resolvedCount + "x " + resolvedItem);
        }

        if (ticksElapsed > 200) {
            return SkillResult.failed(FailureCode.RECEIVER_NOT_CONFIRMED,
                "Items not picked up after timeout", false);
        }

        return SkillResult.running("Waiting for pickup", Math.max(0.01f, Math.min(0.99f, (float) ticksElapsed / 200.0f)));
    }

    @Override
    public void cancel() {
        this.ticksElapsed = 0;
        this.itemDropped = false;
        this.droppedEntities.clear();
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
