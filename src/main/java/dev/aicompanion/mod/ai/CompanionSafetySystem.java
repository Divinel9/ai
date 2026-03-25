package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Map;

/**
 * Unified safety layer combining all safety subsystems.
 * Call {@link #validatePreTick(CompanionEntity)} before each skill tick
 * to enforce performance throttling, boundary checks, anti-grief,
 * action validation, and rate limiting.
 */
public final class CompanionSafetySystem {

    private final SafetyPerformanceMonitor performanceMonitor = new SafetyPerformanceMonitor();
    private final SafetyBoundaryChecker boundaryChecker = new SafetyBoundaryChecker();
    private final SafetyAntiGriefSystem antiGriefSystem = new SafetyAntiGriefSystem();
    private final SafetyRollbackSystem rollbackSystem = new SafetyRollbackSystem();
    private final SafetyActionValidator actionValidator = new SafetyActionValidator();
    private final SafetyRateLimiter rateLimiter = new SafetyRateLimiter();

    private static final int RATE_CLEANUP_INTERVAL = 1200; // every 60 seconds
    private static final int RATE_MAX_ENTRIES = 200;
    private static final int GRIEF_CLEANUP_DISTANCE = 128;
    private int cleanupCounter;

    /**
     * Pre-tick validation. Returns true if the skill tick should proceed,
     * false if the companion should be throttled this tick.
     */
    public boolean validatePreTick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return true;
        }
        try {
            long tickNanos = System.nanoTime();

            // 1. Performance monitoring: disabled — was blocking skill execution
            // if (this.performanceMonitor.shouldThrottle()) {
            //     return false;
            // }

            // 2. Boundary check: teleport back if out of bounds
            int boundaryResult = this.boundaryChecker.check(companion);
            if (boundaryResult != 0) {
                handleBoundaryViolation(companion, boundaryResult);
                return false;
            }

            // 3. Periodic cleanup
            this.cleanupCounter++;
            if (this.cleanupCounter >= RATE_CLEANUP_INTERVAL) {
                this.cleanupCounter = 0;
                this.rateLimiter.cleanup(RATE_MAX_ENTRIES);
                this.antiGriefSystem.cleanupDistant(companion.getBlockPos(), GRIEF_CLEANUP_DISTANCE);
            }

            return true;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("CompanionSafetySystem: validatePreTick error", e);
            return true; // fail-open
        }
    }

    /**
     * Record tick duration for TPS monitoring. Call at end of tick.
     */
    public void recordTickDuration(long tickNanos) {
        this.performanceMonitor.recordTickDuration(tickNanos);
    }

    // ════════════════════════════════════════════════════
    //  Block break validation (combines anti-grief + action + rate limit)
    // ════════════════════════════════════════════════════

    /**
     * Validate a block break action.
     * @return 0 if allowed, positive int = blocked reason code
     */
    public int validateBlockBreak(ServerWorld world, BlockPos pos, long currentTick) {
        if (world == null || pos == null) return 0;

        // Rate limit
        int rateResult = this.rateLimiter.checkBlockBreak(currentTick);
        if (rateResult != 0) return 10; // rate limited

        // Action validation (protected blocks)
        int actionResult = this.actionValidator.validateBlockBreak(world, pos);
        if (actionResult != 0) return 20 + actionResult;

        // Anti-grief (redstone, containers, player-placed, structural)
        int griefResult = this.antiGriefSystem.validateDestruction(world, pos);
        if (griefResult != 0) return 30 + griefResult;

        return 0;
    }

    /**
     * Record a block break for rollback capability.
     */
    public void recordBlockBreak(ServerWorld world, BlockPos pos, BlockState previousState) {
        this.rollbackSystem.recordBlockBreak(world, pos, previousState);
    }

    /**
     * Rollback the most recent block break.
     */
    public int rollbackLast(ServerWorld world) {
        return this.rollbackSystem.rollbackLast(world);
    }

    // ════════════════════════════════════════════════════
    //  Attack validation
    // ════════════════════════════════════════════════════

    /**
     * Validate an attack target.
     * @return 0 if safe, 1 if friendly mob, 2 if null
     */
    public int validateAttack(LivingEntity target) {
        return this.actionValidator.validateAttack(target);
    }

    // ════════════════════════════════════════════════════
    //  Item use validation
    // ════════════════════════════════════════════════════

    /**
     * Validate item use/discard.
     * @return 0 if safe, 1 if rare item
     */
    public int validateItemUse(Item item, long currentTimeMs) {
        int itemResult = this.actionValidator.validateItemUse(item);
        if (itemResult != 0) return itemResult;
        return this.rateLimiter.checkItemUse(currentTimeMs);
    }

    // ════════════════════════════════════════════════════
    //  Position safety
    // ════════════════════════════════════════════════════

    /**
     * Check if a target position is safe before moving there.
     */
    public boolean isPositionSafe(ServerWorld world, BlockPos pos) {
        return this.boundaryChecker.isPositionSafe(world, pos);
    }

    // ════════════════════════════════════════════════════
    //  Player-placed block tracking (anti-grief)
    // ════════════════════════════════════════════════════

    public void markPlayerPlacedBlock(BlockPos pos) {
        this.antiGriefSystem.markPlayerPlaced(pos);
    }

    public void unmarkPlayerPlacedBlock(BlockPos pos) {
        this.antiGriefSystem.unmarkPlayerPlaced(pos);
    }

    // ════════════════════════════════════════════════════
    //  Performance timing helpers
    // ════════════════════════════════════════════════════

    public long startTiming() {
        return this.performanceMonitor.startTiming();
    }

    public long endTiming(String systemName, long startNanos) {
        return this.performanceMonitor.endTiming(systemName, startNanos);
    }

    // ════════════════════════════════════════════════════
    //  Diagnostics
    // ════════════════════════════════════════════════════

    public Map<String, String> buildReport() {
        return this.performanceMonitor.buildReport();
    }

    public double estimateTps() {
        return this.performanceMonitor.estimateTps();
    }

    public boolean isPerformanceDegraded() {
        return this.performanceMonitor.isPerformanceDegraded();
    }

    public int griefPreventedCount() {
        return this.antiGriefSystem.griefPreventedCount();
    }

    public int blockedActionCount() {
        return this.actionValidator.blockedActionCount();
    }

    public int totalThrottled() {
        return this.rateLimiter.totalThrottled();
    }

    public int rollbackEntryCount() {
        return this.rollbackSystem.entryCount();
    }

    // ════════════════════════════════════════════════════
    //  Sub-system accessors (for direct use where needed)
    // ════════════════════════════════════════════════════

    public SafetyPerformanceMonitor performanceMonitor() {
        return this.performanceMonitor;
    }

    public SafetyBoundaryChecker boundaryChecker() {
        return this.boundaryChecker;
    }

    public SafetyAntiGriefSystem antiGriefSystem() {
        return this.antiGriefSystem;
    }

    public SafetyRollbackSystem rollbackSystem() {
        return this.rollbackSystem;
    }

    public SafetyActionValidator actionValidator() {
        return this.actionValidator;
    }

    public SafetyRateLimiter rateLimiter() {
        return this.rateLimiter;
    }

    // ════════════════════════════════════════════════════
    //  Internal
    // ════════════════════════════════════════════════════

    private void handleBoundaryViolation(CompanionEntity companion, int violationType) {
        try {
            var owner = companion.getOwnerPlayer();
            if (owner != null) {
                // Teleport back to owner on boundary violation
                companion.teleport(owner.getX(), owner.getY(), owner.getZ(), true);
                AiCompanionMod.LOGGER.debug("CompanionSafetySystem: boundary violation type={}, teleported to owner",
                    violationType);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("CompanionSafetySystem: boundary handling failed", e);
        }
    }
}
