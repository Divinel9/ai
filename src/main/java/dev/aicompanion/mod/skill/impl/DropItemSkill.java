package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;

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
        var inv = companion.getInventoryController();
        if (inv == null) {
            return SkillResult.failed("No inventory");
        }
        java.util.List<ItemStack> extracted = inv.extractMatchingStacks(item, count);
        if (extracted.isEmpty()) {
            return SkillResult.failed("Item not found: " + item);
        }
        ServerWorld serverWorld = (ServerWorld) companion.getWorld();
        for (ItemStack stack : extracted) {
            companion.dropStack(serverWorld, stack);
        }
        return SkillResult.success("Dropped " + count + "x " + item);
    }

    @Override
    public void cancel() {}
}
