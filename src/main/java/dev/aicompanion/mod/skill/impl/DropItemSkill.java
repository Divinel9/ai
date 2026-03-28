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
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;

import java.util.List;

/**
 * Drops an item on the ground at the companion's current position.
 */
public final class DropItemSkill implements Skill {
    private final String item;
    private final int count;

    public DropItemSkill(String item, int count) {
        this.item = item;
        this.count = Math.max(1, count);
    }

    @Override
    public String name() { return "drop_item"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("drop_item")
            .controls(ControlLane.HAND)
            .timeoutTicks(60)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        return tick(companion, SkillContext.legacy());
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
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

        // Server world check BEFORE extraction to avoid losing items
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        var inv = companion.getInventoryController();
        if (inv == null) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "No inventory", false);
        }

        // Pre-check: does the inventory contain the requested item?
        if (resolvedItem != null && !resolvedItem.isEmpty() && inv.countMatchingTarget(resolvedItem) <= 0) {
            return SkillResult.failed(FailureCode.NO_ITEM, "Item not found: " + resolvedItem, true);
        }

        List<ItemStack> extracted = inv.extractMatchingStacks(resolvedItem, resolvedCount);
        if (extracted.isEmpty()) {
            return SkillResult.failed(FailureCode.NO_ITEM, "Item not found: " + resolvedItem, true);
        }

        // Drop items and verify they spawned
        int droppedCount = 0;
        for (ItemStack stack : extracted) {
            net.minecraft.entity.ItemEntity dropped = companion.dropStack(serverWorld, stack);
            if (dropped != null) {
                droppedCount += stack.getCount();
            } else {
                // Failed to spawn entity — return items to inventory
                inv.add(stack);
            }
        }
        if (droppedCount <= 0) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "drop_failed", false);
        }
        return SkillResult.success("Dropped " + droppedCount + "x " + resolvedItem);
    }

    @Override
    public void cancel() {
        // item and count are final constructor args; no mutable state to reset
    }
}
