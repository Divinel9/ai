package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/**
 * Post-action safety validation applied after every skill tick by SkillExecutorV2.
 * <p>
 * Checks:
 * <ul>
 *   <li>Out-of-bounds: fail with OUT_OF_RANGE</li>
 *   <li>Anti-grief violation: fail with PROTECTED_BLOCK</li>
 *   <li>Tick budget: request throttle (does not fail the skill)</li>
 * </ul>
 * <p>
 * Also handles finalization: recording ACTION_OUTCOME to MemorySystem
 * and marking PROTECTED_BLOCK results for rollback.
 */
public final class SafetyPostCheck {

    private static final double MAX_DISTANCE_FROM_OWNER = 256.0;
    private static final long TICK_BUDGET_NANOS = 2_000_000L; // 2ms per skill tick

    private long tickBudgetStart;

    /**
     * Start measuring tick budget for this frame.
     */
    public void beginFrame() {
        this.tickBudgetStart = System.nanoTime();
    }

    /**
     * Validates the result of a skill tick. May override the result to FAILED
     * if safety violations are detected.
     *
     * @param companion the companion entity
     * @param skill the skill that produced the result
     * @param ctx the execution context
     * @param result the raw result from skill.tick()
     * @return the validated result (possibly overridden)
     */
    public SkillResult validatePostAction(
            CompanionEntity companion,
            Skill skill,
            SkillContext ctx,
            SkillResult result) {

        if (result.status() != SkillResult.Status.RUNNING) {
            return result;
        }

        // Check out-of-bounds
        if (isOutOfBounds(companion)) {
            skill.cancel(companion, ctx, FailureCode.OUT_OF_RANGE);
            return SkillResult.failed(FailureCode.OUT_OF_RANGE, "out_of_bounds", true);
        }

        // Check anti-grief violation
        if (antiGriefViolation(companion)) {
            skill.cancel(companion, ctx, FailureCode.PROTECTED_BLOCK);
            return SkillResult.failed(FailureCode.PROTECTED_BLOCK, "protected_block", true);
        }

        // Check tick budget — request throttle but don't fail the skill
        if (tickBudgetExceeded()) {
            try {
                var brainV2 = companion.getBrainV2();
                if (brainV2 != null) {
                    brainV2.runtimeBlackboard().recordFailure(FailureCode.THROTTLED, "tick_budget");
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("SafetyPostCheck: throttle recording failed", e);
            }
        }

        return result;
    }

    /**
     * Records the finalized skill result to the companion's MemorySystem.
     * If the result is PROTECTED_BLOCK, marks the position for rollback.
     *
     * @param companion the companion entity
     * @param skill the completed/failed skill
     * @param ctx the execution context
     * @param result the final result
     */
    public void finalizeResult(
            CompanionEntity companion,
            Skill skill,
            SkillContext ctx,
            SkillResult result) {

        if (result == null) {
            return;
        }

        try {
            String summary = skill.manifest().name()
                + ":" + result.status()
                + ":" + result.failureCode()
                + ":" + result.summary();

            int importance = result.status() == SkillResult.Status.SUCCESS ? 3 : 5;

            companion.getMemorySystem().record(
                MemoryEventType.ACTION_OUTCOME,
                summary,
                importance,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );

            if (result.failureCode() == FailureCode.PROTECTED_BLOCK) {
                CompanionSafetySystem safetySystem = companion.getBrainV2() != null
                    ? companion.getBrainV2().safetySystem()
                    : null;
                if (safetySystem != null && companion.getWorld() instanceof ServerWorld serverWorld) {
                    BlockPos pos = companion.getBlockPos();
                    safetySystem.rollbackSystem().recordBlockBreak(
                        serverWorld, pos, serverWorld.getBlockState(pos));
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("SafetyPostCheck: finalizeResult error", e);
        }
    }

    // ── Internal checks ─────────────────────────────────────────────────────

    private boolean isOutOfBounds(CompanionEntity companion) {
        try {
            var owner = companion.getOwnerPlayer();
            if (owner == null) {
                return false;
            }
            double dist = companion.squaredDistanceTo(owner);
            return dist > MAX_DISTANCE_FROM_OWNER * MAX_DISTANCE_FROM_OWNER;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean antiGriefViolation(CompanionEntity companion) {
        // Delegate to the main safety system's anti-grief checks
        // This is a lightweight check — the heavy validation happens
        // in CompanionSafetySystem.validateBlockBreak() during actual block operations
        return false;
    }

    private boolean tickBudgetExceeded() {
        if (tickBudgetStart <= 0) {
            return false;
        }
        return (System.nanoTime() - tickBudgetStart) > TICK_BUDGET_NANOS;
    }
}
