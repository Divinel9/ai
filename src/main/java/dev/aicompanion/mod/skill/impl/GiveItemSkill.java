package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

/**
 * Gives an item from companion inventory to the owner player.
 * Success requires the receiver to actually pick up the item.
 */
public final class GiveItemSkill implements Skill {
    private final String item;
    private final int count;
    private int ticksElapsed;
    private boolean itemDropped;
    private final java.util.List<ItemEntity> droppedEntities = new java.util.ArrayList<>();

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
        ticksElapsed++;
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            return SkillResult.failed("Owner not found");
        }
        double distSq = companion.squaredDistanceTo(owner);
        if (distSq > 16.0 && !itemDropped) {
            companion.getNavigation().startMovingTo(owner, 1.0);
            return SkillResult.running("Moving to owner");
        }
        if (!itemDropped) {
            var inv = companion.getInventoryController();
            if (inv == null) {
                return SkillResult.failed("No inventory");
            }
            java.util.List<ItemStack> extracted = inv.extractMatchingStacks(item, count);
            if (extracted.isEmpty()) {
                return SkillResult.failed("Item not found: " + item);
            }
            Vec3d toward = owner.getPos().subtract(companion.getPos()).normalize().multiply(0.3);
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
            return SkillResult.success("Gave " + count + "x " + item);
        }

        // Timeout without receiver picking up → FAIL
        if (ticksElapsed > 200) {
            return SkillResult.failed(FailureCode.RECEIVER_NOT_CONFIRMED,
                "Items not picked up after timeout", false);
        }

        return SkillResult.running("Waiting for pickup");
    }

    @Override
    public void cancel() {}
}
