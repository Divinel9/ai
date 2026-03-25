package dev.aicompanion.mod.entity;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.item.DataChipItem;
import dev.aicompanion.mod.skill.FailureCode;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;

/**
 * Manages the companion lifecycle: NORMAL -> DOWNED -> RESPAWNING -> RECOVERING -> NORMAL.
 * <p>
 * Death is detected via authoritative death hook, not prediction.
 * Runtime state (active skills, arbiter claims, pending plans, pending speech,
 * observer transient, blackboard transient) is cleared on transitions that require it.
 * Persistent state (memory, relationship, personality) is preserved through DataChip.
 * <p>
 * Maintenance is driven by an internal cadence scheduler, not raw worldTick modulo.
 */
public final class CompanionLifecycleManager {

    private LifecycleState state = LifecycleState.NORMAL;
    private long stateEntryTick;
    private long nextMaintenanceTick;

    private static final int RECOVERY_DURATION_TICKS = 200;
    private static final int BASE_MAINTENANCE_INTERVAL = 20;

    // ── Public query ────────────────────────────────────────────────────────

    /**
     * Returns true if the companion can execute skills.
     * Only NORMAL and RECOVERING allow skill execution.
     */
    public boolean canRunSkills() {
        return state == LifecycleState.NORMAL || state == LifecycleState.RECOVERING;
    }

    /**
     * Returns the current lifecycle state.
     */
    public LifecycleState state() {
        return state;
    }

    /**
     * Guard check for BrainV2: returns false when lifecycle-locked,
     * causing BrainV2 to skip skill execution for this tick.
     */
    public boolean guardTick() {
        return canRunSkills();
    }

    // ── Death hook ──────────────────────────────────────────────────────────

    /**
     * Called from CompanionEntity.onDeath(). Transitions to DOWNED,
     * creates a DataChip snapshot, and clears all runtime state.
     */
    public void onDeathConfirmed(CompanionEntity companion, DamageSource source) {
        transitionTo(LifecycleState.DOWNED, companion);
        createDataChipSnapshot(companion, source);
        clearRuntime(companion);
    }

    // ── Respawn via DataChip ────────────────────────────────────────────────

    /**
     * Called when a DataChip is used on a new companion entity.
     * Transitions DOWNED -> RESPAWNING -> restores persistent state -> RECOVERING.
     */
    public void onDataChipUsed(CompanionEntity newEntity, ItemStack chipStack) {
        transitionTo(LifecycleState.RESPAWNING, newEntity);
        restorePersistentState(newEntity, chipStack);
        clearRuntime(newEntity);
        transitionTo(LifecycleState.RECOVERING, newEntity);
    }

    // ── Tick-based maintenance ──────────────────────────────────────────────

    /**
     * Internal cadence-based maintenance tick. Called every tick from BrainV2,
     * but only performs work when the internal cadence timer fires.
     * Handles RECOVERING -> NORMAL transition after RECOVERY_DURATION_TICKS.
     */
    public void tickMaintenanceIfDue(CompanionEntity companion) {
        long worldTick = companion.getWorld().getTime();
        if (worldTick < nextMaintenanceTick) {
            return;
        }
        nextMaintenanceTick = worldTick + BASE_MAINTENANCE_INTERVAL + deterministicJitter(companion.getUuid());

        long elapsed = worldTick - stateEntryTick;
        if (state == LifecycleState.RECOVERING && elapsed > RECOVERY_DURATION_TICKS) {
            transitionTo(LifecycleState.NORMAL, companion);
        }
    }

    /**
     * Tick called when lifecycle is locked (DOWNED or RESPAWNING).
     * Allows lifecycle-specific processing even when skills cannot run.
     */
    public void tick(CompanionEntity companion) {
        tickMaintenanceIfDue(companion);
    }

    // ── Internal ────────────────────────────────────────────────────────────

    private void transitionTo(LifecycleState newState, CompanionEntity companion) {
        LifecycleState oldState = this.state;
        this.state = newState;
        this.stateEntryTick = companion.getWorld().getTime();
        AiCompanionMod.LOGGER.info("[Lifecycle] {} -> {} for companion {}", oldState, newState, companion.getUuid());
    }

    /**
     * Clears all transient runtime state:
     * - Cancel all active skill executions
     * - Clear arbiter lane claims
     * - Cancel pending planner requests
     * - Clear pending speech queue
     * - Reset blackboard transient state
     * - Clear observer transient cache
     */
    private void clearRuntime(CompanionEntity companion) {
        try {
            var brainV2 = companion.getBrainV2();
            if (brainV2 == null) {
                return;
            }
            brainV2.skillExecutor().cancelAll(companion, FailureCode.LIFECYCLE_LOCKED, "lifecycle_reset");
            brainV2.controlArbiter().clearAll();
            brainV2.taskPlanner().cancelPending();
            brainV2.dialogueGenerator().clearAll();
            brainV2.runtimeBlackboard().resetTransient();
            brainV2.observerHub().clearTransient();
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("CompanionLifecycleManager: clearRuntime error", e);
        }
    }

    /**
     * Creates a DataChip item containing the companion's persistent state
     * and drops it in the world.
     */
    private void createDataChipSnapshot(CompanionEntity companion, DamageSource source) {
        try {
            if (companion.getWorld() instanceof ServerWorld serverWorld) {
                ItemStack chip = DataChipItem.createFromCompanion(companion, source);
                if (!chip.isEmpty()) {
                    companion.dropStack(serverWorld, chip);
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("CompanionLifecycleManager: createDataChipSnapshot error", e);
        }
    }

    /**
     * Restores persistent state (memory, relationship, personality, etc.)
     * from a DataChip onto the new companion entity.
     */
    private void restorePersistentState(CompanionEntity newEntity, ItemStack chipStack) {
        try {
            DataChipItem.applyToCompanion(newEntity, chipStack);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("CompanionLifecycleManager: restorePersistentState error", e);
        }
    }

    /**
     * Produces a small deterministic jitter (0-3 ticks) based on UUID
     * to spread maintenance across companions and avoid tick spikes.
     */
    private static int deterministicJitter(java.util.UUID uuid) {
        return Math.abs(uuid.hashCode() % 4);
    }
}
