package dev.aicompanion.mod.skill.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.CompanionBrainV2;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.runtime.MemoryFacade;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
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
            return SkillResult.failed(FailureCode.TARGET_GONE, "Owner not found", true);
        }

        double distSq = companion.squaredDistanceTo(target);
        if (distSq > 16.0 && !itemDropped) {
            companion.getNavigation().startMovingTo(target, 1.0);
            companion.getLookControl().lookAt(target, 30.0F, 30.0F);
            return SkillResult.running("Moving to player", 0.2f);
        }

        if (!itemDropped) {
            var inv = companion.getInventoryController();
            if (inv == null) {
                return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "No inventory", false);
            }
            List<ItemStack> extracted = inv.extractMatchingStacks(resolvedItem, resolvedCount);
            if (extracted.isEmpty()) {
                return SkillResult.failed(FailureCode.NO_ITEM, "Item not found: " + resolvedItem, true);
            }
            Vec3d toward = target.getPos().subtract(companion.getPos()).normalize().multiply(0.3);
            if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
                return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "Not on server world", false);
            }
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
            // Verify the player's inventory actually contains the item
            int playerHas = countPlayerItem(target, resolvedItem);
            if (playerHas <= 0) {
                // Items disappeared but player doesn't have them (e.g., despawned, fell in lava)
                String failMsg = "Items vanished but not in player inventory for " + resolvedItem;
                recordGiveResult(companion, resolvedItem, resolvedCount, false, failMsg);
                return SkillResult.failed(FailureCode.RECEIVER_NOT_CONFIRMED, failMsg, false);
            }
            // Confirmed: player has the item - record delivery
            String successMsg = "Gave " + resolvedCount + "x " + resolvedItem;
            recordGiveResult(companion, resolvedItem, resolvedCount, true, successMsg);
            return SkillResult.success(successMsg);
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
                String failMsg = "Player didn't pick up items. Recovered " + recovered + " item(s) back to inventory.";
                recordGiveResult(companion, resolvedItem, resolvedCount, false, failMsg);
                return SkillResult.failed(FailureCode.RECEIVER_NOT_CONFIRMED, failMsg, true);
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
                String failMsg = "Items not picked up after timeout. " + pickedUp + " picked up, " + lost + " lost.";
                recordGiveResult(companion, resolvedItem, resolvedCount, false, failMsg);
                return SkillResult.failed(FailureCode.RECEIVER_NOT_CONFIRMED, failMsg, false);
            }
            // Delayed pickup - verify player actually has the item
            int playerHas = countPlayerItem(target, resolvedItem);
            if (playerHas <= 0) {
                String failMsg = "Items disappeared but not confirmed in player inventory for " + resolvedItem;
                recordGiveResult(companion, resolvedItem, resolvedCount, false, failMsg);
                return SkillResult.failed(FailureCode.RECEIVER_NOT_CONFIRMED, failMsg, false);
            }
            String successMsg = "Gave " + resolvedCount + "x " + resolvedItem + " (delayed pickup)";
            recordGiveResult(companion, resolvedItem, resolvedCount, true, successMsg);
            return SkillResult.success(successMsg);
        }

        return SkillResult.running("Waiting for pickup (" + ticksElapsed + "/" + PICKUP_WAIT_TICKS + ")", (float) ticksElapsed / PICKUP_WAIT_TICKS);
    }

    @Override
    public void cancel() {
        this.ticksElapsed = 0;
        this.itemDropped = false;
        this.recoveryAttempted = false;
        this.droppedEntities.clear();
    }

    /**
     * Count how many of the given item the player currently holds in their inventory.
     * Uses registry ID substring matching (e.g., "oak_log" matches "minecraft:oak_log").
     */
    private int countPlayerItem(ServerPlayerEntity player, String itemName) {
        if (player == null || itemName == null) return 0;
        String lowerItem = itemName.toLowerCase(java.util.Locale.ROOT);
        int total = 0;
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (stack.isEmpty()) continue;
            Identifier id = Registries.ITEM.getId(stack.getItem());
            if (id.toString().contains(lowerItem) || id.getPath().contains(lowerItem)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    /**
     * Records give result to MemoryFacade (item ledger) and RuntimeBlackboard (lastGiveResult).
     */
    private void recordGiveResult(CompanionEntity companion, String itemName, int count,
                                  boolean success, String summary) {
        try {
            CompanionBrainV2 brain = companion.getBrainV2();
            if (brain == null) return;

            // Record to MemoryFacade item ledger
            if (success) {
                MemoryFacade facade = brain.memoryFacade();
                if (facade != null) {
                    long tick = companion.getWorld().getTime();
                    facade.recordDelivered(itemName, count, tick);
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("[GiveItemSkill] Failed to record give result", e);
        }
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
