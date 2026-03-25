package dev.aicompanion.mod.skill;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.util.math.BlockPos;

/**
 * Sealed interface for skill preconditions.
 * Basic checks that don't need SkillContext use BasicPrecondition.
 * Checks that need target position, dimension, etc. use ContextualPrecondition.
 */
public sealed interface Precondition permits BasicPrecondition, ContextualPrecondition {

    /**
     * Check if the precondition is met.
     * Returns null if satisfied, or a FailureCode describing the failure.
     */
    FailureCode check(CompanionEntity companion, SkillContext ctx);

    // --- BasicPrecondition static factories ---

    /**
     * Checks that the companion's inventory contains at least {@code count} of the given item.
     */
    static BasicPrecondition hasItem(String itemId, int count) {
        return (companion) -> {
            var inv = companion.getInventoryController();
            var counts = inv.snapshotStoredItemCounts();
            int held = counts.getOrDefault(itemId, 0);
            return held >= count ? null : FailureCode.NO_ITEM;
        };
    }

    /**
     * Checks that the companion has at least {@code count} free inventory slots.
     */
    static BasicPrecondition hasFreeSlots(int count) {
        return (companion) -> {
            int free = companion.getInventoryController().estimatedFreeCapacity();
            return free >= count ? null : FailureCode.INVENTORY_FULL;
        };
    }

    /**
     * Checks that the companion's health is above the given fraction (0.0 to 1.0) of max health.
     */
    static BasicPrecondition healthAbove(float fraction) {
        return (companion) -> {
            float maxHp = companion.getMaxHealth();
            if (maxHp <= 0f) return null;
            float ratio = companion.getHealth() / maxHp;
            return ratio > fraction ? null : FailureCode.PRECONDITION_FAILED;
        };
    }

    /**
     * Checks that the companion entity is alive and not removed (basic lifecycle readiness).
     * This is a placeholder until LifecycleManager is implemented in a later phase.
     */
    static BasicPrecondition lifecycleReady() {
        return (companion) -> companion.isAlive() ? null : FailureCode.LIFECYCLE_LOCKED;
    }

    // --- ContextualPrecondition static factories ---

    /**
     * Checks that the companion is within {@code blocks} distance of the target position in SkillContext.
     * If no target position is set, the check passes.
     */
    static ContextualPrecondition withinDistance(double blocks) {
        return (companion, ctx) -> {
            if (!ctx.hasTargetPos()) return null;
            BlockPos target = ctx.targetPos();
            double dist = companion.getBlockPos().getManhattanDistance(target);
            return dist <= blocks ? null : FailureCode.TARGET_TOO_FAR;
        };
    }

    /**
     * Checks that the companion and the target are in the same dimension.
     * If no target dimension is set in SkillContext, the check passes.
     */
    static ContextualPrecondition sameDimension() {
        return (companion, ctx) -> {
            String targetDim = ctx.targetDimension();
            if (targetDim == null || targetDim.isEmpty()) return null;
            String currentDim = companion.getWorld().getRegistryKey().getValue().toString();
            return currentDim.equals(targetDim) ? null : FailureCode.DIMENSION_MISMATCH;
        };
    }
}
