package dev.aicompanion.mod.skill;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Lane-based resource arbiter for concurrent skill execution.
 * <p>
 * Responsibilities:
 * <ul>
 *   <li>Grant / release lane ownership</li>
 *   <li>Priority-based preemption check</li>
 *   <li>Snapshot for HUD / debug</li>
 * </ul>
 * <p>
 * The arbiter NEVER calls cancel() on skills directly.
 * Preemption decisions are returned as executionId sets;
 * the caller (SkillExecutorV2) is responsible for lifecycle management.
 */
public final class ControlArbiter {

    // ── Priority ────────────────────────────────────────────────────────────

    public enum Priority {
        SAFETY(0),
        REACTIVE(1),
        PLAYER_CMD(2),
        TASK(3),
        IDLE(4),
        EMOTE(5);

        final int rank;

        Priority(int rank) { this.rank = rank; }

        /** Lower rank = higher priority. */
        public int rank() { return rank; }
    }

    // ── LaneClaim ───────────────────────────────────────────────────────────

    public record LaneClaim(UUID executionId, Skill skill, Priority priority, long startTick) {}

    // ── AcquireResult ───────────────────────────────────────────────────────

    public record AcquireResult(boolean success, Set<UUID> preemptedExecutionIds) {
        public static AcquireResult acquired(Set<UUID> preempted) {
            return new AcquireResult(true, Set.copyOf(preempted));
        }

        public static AcquireResult blocked() {
            return new AcquireResult(false, Set.of());
        }
    }

    // ── State ───────────────────────────────────────────────────────────────

    private final EnumMap<ControlLane, LaneClaim> claims = new EnumMap<>(ControlLane.class);

    // ── Query ───────────────────────────────────────────────────────────────

    /**
     * Checks whether the given skill at the given priority could acquire
     * all required lanes without actually modifying state.
     */
    public boolean canAcquire(Skill skill, Priority priority) {
        EnumSet<ControlLane> needed = skill.manifest().controls();
        for (ControlLane lane : needed) {
            LaneClaim existing = claims.get(lane);
            if (existing == null) {
                continue;
            }
            // Same skill instance re-acquiring its own lanes is fine
            if (existing.skill() == skill) {
                continue;
            }
            // NO_INTERRUPT skills block all acquisition attempts
            if (existing.skill().manifest().interruptPolicy() == InterruptPolicy.NO_INTERRUPT) {
                return false;
            }
            // Higher priority (strictly lower rank) existing claim blocks acquisition.
            // Equal priority: new request wins (player's latest command overrides previous)
            if (existing.priority().rank < priority.rank) {
                return false;
            }
        }
        return true;
    }

    // ── Acquire ─────────────────────────────────────────────────────────────

    /**
     * Attempts to acquire all lanes required by the skill.
     * On success, returns the set of executionIds that were preempted.
     * On failure (canAcquire==false), returns a blocked result.
     * <p>
     * The arbiter stamps every acquired lane with the given executionId.
     * The caller must handle preempted executions (cancel them).
     */
    public AcquireResult tryAcquire(UUID executionId, Skill skill, Priority priority, long currentTick) {
        if (!canAcquire(skill, priority)) {
            return AcquireResult.blocked();
        }

        EnumSet<ControlLane> needed = skill.manifest().controls();
        Set<UUID> preempted = new HashSet<>();

        // Collect preempted execution IDs
        for (ControlLane lane : needed) {
            LaneClaim existing = claims.get(lane);
            if (existing != null && existing.skill() != skill) {
                preempted.add(existing.executionId());
            }
        }

        // Stamp all lanes
        for (ControlLane lane : needed) {
            claims.put(lane, new LaneClaim(executionId, skill, priority, currentTick));
        }

        return AcquireResult.acquired(preempted);
    }

    // ── Release ─────────────────────────────────────────────────────────────

    /**
     * Releases all lanes held by the given executionId.
     */
    public void release(UUID executionId) {
        claims.entrySet().removeIf(entry -> entry.getValue().executionId().equals(executionId));
    }

    // ── Snapshot ─────────────────────────────────────────────────────────────

    /**
     * Returns an immutable snapshot of current lane claims for HUD / debug / diagnostics.
     */
    public Map<ControlLane, LaneClaim> snapshotClaims() {
        return Map.copyOf(claims);
    }

    // ── Lifecycle ───────────────────────────────────────────────────────────

    /**
     * Clears all lane claims. Used during lifecycle reset (death, respawn, dimension change).
     */
    public void clearAll() {
        claims.clear();
    }
}
