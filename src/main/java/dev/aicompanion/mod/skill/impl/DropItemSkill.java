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

        var inv = companion.getInventoryController();
        if (inv == null) {
            return SkillResult.failed("No inventory");
        }
        List<ItemStack> extracted = inv.extractMatchingStacks(resolvedItem, resolvedCount);
        if (extracted.isEmpty()) {
            return SkillResult.failed("Item not found: " + resolvedItem);
        }
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed("not_server_world");
        }
        for (ItemStack stack : extracted) {
            companion.dropStack(serverWorld, stack);
        }
        return SkillResult.success("Dropped " + resolvedCount + "x " + resolvedItem);
    }

    @Override
    public void cancel() {}
}
