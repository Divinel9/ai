package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.action.ActionRegistry;
import dev.aicompanion.mod.build.BuildController;
import dev.aicompanion.mod.build.DigController;
import dev.aicompanion.mod.combat.CombatController;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.AnimalTaskController;
import dev.aicompanion.mod.gather.CraftingTaskController;
import dev.aicompanion.mod.gather.FarmingTaskController;
import dev.aicompanion.mod.gather.GatherController;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.gather.InventoryTaskController;
import dev.aicompanion.mod.gather.TradeTaskController;
import dev.aicompanion.mod.gather.UtilityTaskController;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.planner.PlannerLoop;
import net.minecraft.server.network.ServerPlayerEntity;

public final class CompanionBrain {
    private static final double DANGER_SMOOTHING = 0.35D;
    private final CompanionPerceptionSystem perceptionSystem = new CompanionPerceptionSystem();
    private final DangerAnalyzer dangerAnalyzer = new DangerAnalyzer();
    private final InventoryController inventoryController = new InventoryController();
    private final ActionRegistry actionRegistry = new ActionRegistry();
    private final AutonomousActivityController autonomousActivityController = new AutonomousActivityController(this.inventoryController, this.actionRegistry);
    private final PlannerLoop plannerLoop = new PlannerLoop(this.actionRegistry, this.autonomousActivityController);
    private final StuckRecoveryController stuckRecoveryController = new StuckRecoveryController();
    private final SurvivalController survivalController = new SurvivalController();
    private final ExplorationController explorationController = new ExplorationController(this.inventoryController);
    private final GuardAreaController guardAreaController = new GuardAreaController();
    private final PatrolAreaController patrolAreaController = new PatrolAreaController();
    private final CombatController combatController = new CombatController();
    private final GatherController gatherController = new GatherController(this.inventoryController);
    private final InventoryTaskController inventoryTaskController = new InventoryTaskController(this.inventoryController);
    private final CraftingTaskController craftingTaskController = new CraftingTaskController(this.inventoryController);
    private final FarmingTaskController farmingTaskController = new FarmingTaskController(this.inventoryController);
    private final AnimalTaskController animalTaskController = new AnimalTaskController(this.inventoryController);
    private final TradeTaskController tradeTaskController = new TradeTaskController();
    private final UtilityTaskController utilityTaskController = new UtilityTaskController(this.inventoryController);
    private final BuildController buildController = new BuildController(this.inventoryController);
    private final DigController digController = new DigController(this.inventoryController);
    private int lastHazardLevel;
    private long lastObservationTick;

    public void tickServer(CompanionEntity companion) {
        companion.setPerceptionSnapshot(this.perceptionSystem.capture(companion));
        double rawDanger = this.dangerAnalyzer.assess(companion.getPerceptionSnapshot()).score();
        double previousDanger = companion.getBehaviorSettings().getLastDangerScore();
        double smoothedDanger = previousDanger <= 0.0D ? rawDanger : previousDanger + (rawDanger - previousDanger) * DANGER_SMOOTHING;
        companion.getBehaviorSettings().setLastDangerScore(smoothedDanger);
        String inventorySummary = this.inventoryController.summary();
        companion.getBehaviorSettings().setLastInventorySummary(inventorySummary);
        companion.getBehaviorSettings().captureRuntimeInventoryBaseline(inventorySummary);
        rememberWorldAnchors(companion);
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (companion.getBehaviorSettings().isStandbyMode()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("standby");
            if (owner != null) {
                companion.getHabitAnalyzer().tick(owner);
            }
            return;
        }

        this.plannerLoop.tick(companion);
        this.stuckRecoveryController.tick(companion);
        this.survivalController.tick(companion);
        this.guardAreaController.tick(companion);
        this.patrolAreaController.tick(companion);
        this.explorationController.tick(companion);
        this.combatController.tick(companion);
        this.gatherController.tick(companion);
        this.inventoryTaskController.tick(companion);
        this.craftingTaskController.tick(companion);
        this.farmingTaskController.tick(companion);
        this.animalTaskController.tick(companion);
        this.tradeTaskController.tick(companion);
        this.utilityTaskController.tick(companion);
        this.buildController.tick(companion);
        this.digController.tick(companion);
        if (owner != null) {
            companion.getHabitAnalyzer().tick(owner);
        }

        int hazardLevel = companion.getPerceptionSnapshot().nearbyHazardBlocks() + companion.getPerceptionSnapshot().nearbyHostileCount();
        if (hazardLevel > 0 && hazardLevel != this.lastHazardLevel) {
            companion.getMemorySystem().record(
                MemoryEventType.HAZARD,
                "Nearby danger increased around the companion",
                Math.min(10, 3 + hazardLevel),
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
        }
        this.lastHazardLevel = hazardLevel;

        if (companion.getWorld().getTime() - this.lastObservationTick >= 200 && owner != null) {
            this.lastObservationTick = companion.getWorld().getTime();
            companion.getMemorySystem().record(
                MemoryEventType.PLAYER_ACTION,
                companion.getHabitAnalyzer().snapshot().explorationStyle().equals("mobile")
                    ? "Player tends to move quickly and explore actively"
                    : "Player tends to move steadily and inspect nearby areas",
                2,
                companion.getWorld().getTime(),
                owner.getBlockPos()
            );
        }
    }

    private void rememberWorldAnchors(CompanionEntity companion) {
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        long gameTime = companion.getWorld().getTime();
        snapshot.nearestContainerPos().ifPresent(pos ->
            companion.getMemorySystem().rememberPointOfInterest("container", blockLabel(companion, pos), pos, gameTime)
        );
        snapshot.nearestWorkstationPos().ifPresent(pos ->
            companion.getMemorySystem().rememberPointOfInterest("workstation", blockLabel(companion, pos), pos, gameTime)
        );
        snapshot.nearestCropPos().ifPresent(pos ->
            companion.getMemorySystem().rememberPointOfInterest("farm", "crop patch", pos, gameTime)
        );
        snapshot.nearestHazardPos().ifPresent(pos ->
            companion.getMemorySystem().rememberPointOfInterest("hazard_edge", "hazard edge", pos, gameTime)
        );
        snapshot.nearestDroppedItemPos().ifPresent(pos ->
            companion.getMemorySystem().rememberPointOfInterest("drop", "recent dropped item", pos, gameTime)
        );
    }

    public PlannerLoop plannerLoop() {
        return this.plannerLoop;
    }

    private String blockLabel(CompanionEntity companion, net.minecraft.util.math.BlockPos pos) {
        return companion.getWorld().getBlockState(pos).getBlock().getName().getString();
    }
}

