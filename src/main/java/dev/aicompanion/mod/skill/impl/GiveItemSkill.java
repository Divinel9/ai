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
 * Gives an item from companion inventory to the owner player.
 * Success requires the receiver to actually pick up the item.
 */
public final class GiveItemSkill implements Skill {
    private final String item;
    private final int count;
    private int ticksElapsed;
    private boolean itemDropped;
    private boolean recoveryAttempted;
    private final List<ItemEntity> droppedEntities = new ArrayList<>();
    private static final int PICKUP_WAIT_TICKS = 100; // 5 seconds

    public GiveItemSkill(String item, int count) {
        this.item = item;
        this.count = Math.max(1, count);
    }

    @Override
    public String name() { return "give_item"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("give_item")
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

        // Resolve item/count from ctx.args if present, fallback to constructor fields
        String resolvedItem = this.item;
        int resolvedCount = this.count;
        JsonObject args = ctx.args();
        if (args != null) {
            if (args.has("item")) resolvedItem = args.get("item").getAsString();
            if (args.has("count")) resolvedCount = Math.max(1, args.get("count").getAsInt());
        }
        if (resolvedItem == null || resolvedItem.isEmpty()) {
            // Use constructor field if args didn't provide
            resolvedItem = this.item;
            resolvedCount = this.count;
        }

        // Resolve target player: from ctx or owner
        ServerPlayerEntity target = resolveTargetPlayer(companion, ctx);
        if (target == null) {
            return SkillResult.failed("Owner not found");
        }

        double distSq = companion.squaredDistanceTo(target);
        if (distSq > 16.0 && !itemDropped) {
            companion.getNavigation().startMovingTo(target, 1.0);
            companion.getLookControl().lookAt(target, 30.0F, 30.0F);
            return SkillResult.running("Moving to player");
        }

        if (!itemDropped) {
            var inv = companion.getInventoryController();
            if (inv == null) {
                return SkillResult.failed("No inventory");
            }
            List<ItemStack> extracted = inv.extractMatchingStacks(resolvedItem, resolvedCount);
            if (extracted.isEmpty()) {
                return SkillResult.failed("Item not found: " + resolvedItem);
            }
            Vec3d toward = target.getPos().subtract(companion.getPos()).normalize().multiply(0.3);
            ServerWorld serverWorld = (ServerWorld) companion.getWorld();
            for (ItemStack stack : extracted) {
                ItemEntity drop = companion.dropStack(serverWorld, stack);
                if (drop != null) {
                    drop.setVelocity(toward);
                    droppedEntities.add(drop);
                }
            }
            itemDropped = true;
        }

        // Receiver confirmation: check if ALL dropped items were picked up
        boolean allPickedUp = !droppedEntities.isEmpty()
            && droppedEntities.stream().allMatch(e -> e.isRemoved() || !e.isAlive());

        if (allPickedUp) {
            return SkillResult.success("Gave " + resolvedCount + "x " + resolvedItem);
        }

        // After PICKUP_WAIT_TICKS, try to recover items the player didn't pick up
        if (ticksElapsed > PICKUP_WAIT_TICKS && !recoveryAttempted) {
            recoveryAttempted = true;
            int recovered = 0;
            var inv = companion.getInventoryController();
            for (ItemEntity dropped : droppedEntities) {
                if (dropped.isAlive() && !dropped.isRemoved()) {
                    // Item still on the ground - try to pick it back up
                    double distToItem = companion.squaredDistanceTo(dropped);
                    if (distToItem < 16.0 && inv != null) {
                        ItemStack stack = dropped.getStack().copy();
                        inv.add(stack);
                        dropped.discard();
                        recovered++;
                    }
                }
            }
            if (recovered > 0) {
                return SkillResult.failed(FailureCode.RECEIVER_NOT_CONFIRMED,
                    "Player didn't pick up items. Recovered " + recovered + " item(s) back to inventory.", true);
            }
        }

        // Hard timeout: items may be out of reach
        if (ticksElapsed > 200) {
            // Count what's still alive on the ground
            long lost = droppedEntities.stream()
                .filter(e -> e.isAlive() && !e.isRemoved())
                .count();
            long pickedUp = droppedEntities.size() - lost;
            if (lost > 0) {
                return SkillResult.failed(FailureCode.RECEIVER_NOT_CONFIRMED,
                    "Items not picked up after timeout. " + pickedUp + " picked up, " + lost + " lost.", false);
            }
            return SkillResult.success("Gave " + resolvedCount + "x " + resolvedItem + " (delayed pickup)");
        }

        return SkillResult.running("Waiting for pickup (" + ticksElapsed + "/" + PICKUP_WAIT_TICKS + ")");
    }

    @Override
    public void cancel() {}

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
