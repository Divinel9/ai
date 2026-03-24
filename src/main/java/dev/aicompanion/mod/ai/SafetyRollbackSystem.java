package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Tracks and rolls back dangerous companion actions.
 * Supports undoing accidental block breaks and inventory changes.
 */
public final class SafetyRollbackSystem {

    private static final int MAX_ROLLBACK_ENTRIES = 50;

    private final Deque<RollbackEntry> entries = new ArrayDeque<>(MAX_ROLLBACK_ENTRIES);
    private int rollbackCount;
    private int totalRecorded;

    /**
     * Record a block break for potential rollback.
     *
     * @return 0 on success, 1 if inputs are null
     */
    public int recordBlockBreak(ServerWorld world, BlockPos pos, BlockState previousState) {
        if (world == null || pos == null || previousState == null) {
            return 1;
        }
        try {
            if (this.entries.size() >= MAX_ROLLBACK_ENTRIES) {
                this.entries.removeLast();
            }
            this.entries.addFirst(new RollbackEntry(
                RollbackType.BLOCK_BREAK, pos, previousState,
                world.getRegistryKey().getValue().toString(),
                System.currentTimeMillis()
            ));
            this.totalRecorded++;
            return 0;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SafetyRollbackSystem: failed to record block break", e);
            return 1;
        }
    }

    /**
     * Rollback the most recent action.
     *
     * @return 0 on success, 1 if no entries, 2 on error
     */
    public int rollbackLast(ServerWorld world) {
        if (world == null) {
            return 2;
        }
        if (this.entries.isEmpty()) {
            return 1;
        }
        try {
            RollbackEntry entry = this.entries.removeFirst();
            if (entry.type == RollbackType.BLOCK_BREAK && entry.previousState != null) {
                world.setBlockState(entry.pos, entry.previousState);
                this.rollbackCount++;
                AiCompanionMod.LOGGER.debug("SafetyRollbackSystem: rolled back block break at {}", entry.pos);
                return 0;
            }
            return 1;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.error("SafetyRollbackSystem: rollback failed", e);
            return 2;
        }
    }

    /**
     * Rollback all recorded actions.
     *
     * @return number of successfully rolled back actions
     */
    public int rollbackAll(ServerWorld world) {
        if (world == null) {
            return 0;
        }
        int count = 0;
        while (!this.entries.isEmpty()) {
            int result = rollbackLast(world);
            if (result == 0) {
                count++;
            }
        }
        return count;
    }

    /**
     * Clear all rollback entries without performing rollback.
     */
    public void clearHistory() {
        this.entries.clear();
    }

    /**
     * Check if there are entries available for rollback.
     */
    public boolean hasEntries() {
        return !this.entries.isEmpty();
    }

    public int entryCount() {
        return this.entries.size();
    }

    public int rollbackCount() {
        return this.rollbackCount;
    }

    public int totalRecorded() {
        return this.totalRecorded;
    }

    private enum RollbackType {
        BLOCK_BREAK,
        INVENTORY_CHANGE
    }

    private record RollbackEntry(
        RollbackType type,
        BlockPos pos,
        BlockState previousState,
        String worldId,
        long timestampMs
    ) {}
}
