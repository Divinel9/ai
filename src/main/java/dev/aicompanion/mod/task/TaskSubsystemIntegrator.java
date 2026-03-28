package dev.aicompanion.mod.task;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

public final class TaskSubsystemIntegrator {
    private static final int STAGGER_CYCLE = 40;
    private static final int STAGGER_INTERVAL_TICKS = 20;
    private static final List<String> METHOD_ORDER = List.of(
        "tick",
        "update",
        "run",
        "execute",
        "evaluate",
        "plan",
        "create",
        "analyze",
        "schedule",
        "process",
        "collect",
        "validate",
        "score",
        "report",
        "statusCode",
        "summary"
    );

    private final List<ManagedInvoker> rootInvokers = List.of(
        ManagedInvoker.of(dev.aicompanion.mod.task.BoredKickBehavior.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.CompanionDiary.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.CompanionPetSystem.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.CompanionTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.CompanionTaskQueue.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.ExcitedCircleBehavior.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.FailureReason.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.FearHideBehavior.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.FishController.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.ParallelTaskExecutor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.SitBehavior.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TameController.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskAbortHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskBatchProcessor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskCancelHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskChainBuilder.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskCollaborationPlanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskCompletionReward.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskCompositeBuilder.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskConditionChecker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskConflictDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskCostEstimator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskDecomposer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskDelegationManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskDependencyGraph.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskDependencyResolver.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskDifficultyScaler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskEfficiencyScorer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskExecutionLog.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskFailureAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskFeedbackCollector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskHistoryAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskHistoryBrowser.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskInterruptHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskInterruptRecovery.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskParallelExecutor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskPauseResumeController.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskPerformanceGrader.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskPriority.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskPriorityEngine.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskProgressNotifier.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskProgressVisualizer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskQueueOptimizer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskResourceChecker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskResultSummary.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskRetryPolicy.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskRewardEstimator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskRollbackHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskRound2Support.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskSafetyValidator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskScheduler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskStatisticsCollector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskStatus.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskSuggestionEngine.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskSurfaceSupport.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskSystemManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskTemplateLibrary.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskTimeEstimator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.TaskWeightCalculator.class)
    );

    private final List<ManagedInvoker> autoInvokers = List.of(
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoAnimalFeeder.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoArrowCrafter.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoBedPlaceTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoBedSeeker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoBoredomExpressor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoBreedAnimalTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoBrewTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoBrewingPrioritizer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoBridgeBuilder.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoBuildTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoCaveLighter.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoChestOrganizer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoCleanupTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoCollectEggsTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoCombatPractice.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoCombatTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoCompostTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoCookTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoCropProtector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoDailyRoutine.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoDangerWarner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoDeathLocationMemory.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoDepositor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoDiscoveryReporter.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoDoorCloser.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoDropGatherer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoEnchantPrioritizer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoEnchantTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoExploreTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoExploredMarker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoExplosionResponder.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoFarmTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoFeedAnimalTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoFishTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoFlowerCollector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoFoodConsumer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoFoodSupplyMonitor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoFurnaceFuelManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoGardenPlanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoGatherTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoHarvestHoneyTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoHuntTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoInventoryOrganizer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoLightTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoLivestockDefender.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoMapUser.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoMappingProgress.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoMilestoneCelebrator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoMilkTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoMobAvoidancePath.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoOrganizeTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoPatrolTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoPlayerSeeker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoRearChecker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoRefuelTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoRepairTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoReplanter.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoResourceOpportunity.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoRestocker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoReturnOnFull.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoRoadFollower.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoScoutAhead.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoShearTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoShelterSeeker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoSignPlaceTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoSignPlacer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoSmeltTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoSortChestTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoSoundInvestigator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoStairBuilder.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoStructureNoter.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoSurfaceOreMiner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoToolRepairer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoToolSwitcher.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoTorchPlaceTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoTorchPlacer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoTradeTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoTrapAvoider.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutoWaterTask.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.AutonomousRepairDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.DangerFleeOrFightDecider.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.DarkAreaScoutTrigger.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.EnvironmentTaskGenerator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.HarvestTriggerEvaluator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.IdleCreativeBuildTrigger.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.InitiativeConfidenceGate.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.ItemCleanupScanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.NeededItemCraftingTrigger.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.PerimeterPatrolScheduler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.ProactiveSuggestionScorer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.auto.ProfitableTradeDetector.class)
    );

    private final List<ManagedInvoker> learningInvokers = List.of(
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.ActionOutcome.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.ActionSequenceLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.AdaptiveDifficultyTuner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.AlternativeExplorer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.AnomalyDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.AutonomousLearningBridge.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.BiomeStrategyLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.BlockInteractionLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.BreakthroughDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.BuildEfficiencyLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.BuildingStyleLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.CombatStyleLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.CompetencySelfAssessor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.CompetitiveLearningScore.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.CooperativeLearningTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.CrossSessionPersistence.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.DailyLearningSummary.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.DailyLearningSummaryV2.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.EfficiencyScoreCalculator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.EnvironmentRiskTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.EnvironmentalLearningTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.ExpertiseStatusCodeGenerator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.FailurePattern.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.FailurePatternAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.FailurePatternExtractorV2.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.FailureRootCauseAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.FarmEfficiencyLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.ForgettingCurveSimulator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.GatheringEfficiencyLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.GeneralizedPattern.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.GrowthReporter.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.ImprovementRateCalculator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.IncrementalImprovementTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.InstructionLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.KnowledgeTransferEngine.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearnedCombatDecider.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearnedCooperationPattern.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearnedExplorationBias.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearnedFoodSelector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearnedGoalPrioritizer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearnedInventoryPolicy.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearnedLocationPreference.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearnedMaterialPreference.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearnedRecoveryStrategy.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearnedResourceManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearnedRiskAvoider.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearnedSleepTiming.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearnedToolSelector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearnedTraderPreference.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningBasedDecider.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningConfidence.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningConfig.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningContextProvider.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningDataBackup.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningDataCompactor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningDataCompressorV2.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningDataExporter.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningDataImporter.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningEngine.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningEventHistory.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningHealthChecker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningLeaderboard.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningMemoryBridge.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningMilestone.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningMilestoneNotifier.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningPriorityAdjuster.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningPriorityQueue.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningProgressData.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningRateAdapter.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningReporter.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningResetController.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningResetOption.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningStylePreference.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningSystemIntegrator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningSystemManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningTimeAllocator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.LearningVisualizationData.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.MaintenanceRequirementChecker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.MasteryThresholdManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.MiningEfficiencyLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.MobCombatLearnerV2.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.MovementEfficiencyLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.MovingAverageTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.NavigationEfficiencyLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.NbtLearningSerializer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.NegativeFeedbackDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.ObservationalLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.OptimalStrategySelector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.PartialSkillLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.PatternGeneralizer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.PerformanceComparator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.PlateauDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.PlayerPatternTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.PositiveFeedbackDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.PracticeScheduler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.PrerequisiteSkillChecker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.QualityScoreCalculator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.ResourceConsumptionLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.RewardReinforcer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.RootCause.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.SafetyLearningTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.SkillCategoryGrouper.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.SkillConfidenceCalculator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.SkillDependencyGraphBuilder.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.SkillLevelTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.SkillRegressionDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.SkillUnlockNotifier.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.SocialLearningTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.SuccessPattern.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.SuccessPatternExtractor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.TaskSuccessTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.TeachingEffectivenessScorer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.TimeEfficiencyTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.TimingOptimizationLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.ToolUsageLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.TradeEfficiencyLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.TransferLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.TrialAndErrorLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.WeatherBehaviorLearner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.learning.WeeklyLearningReport.class)
    );

    private final List<ManagedInvoker> qualityInvokers = List.of(
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.AutoQualityTestRunner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.BaselineComparisonEngine.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.CombatEffectivenessScorer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.EdgeCaseDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.ErrorRateTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.GatheringEfficiencyScorer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.HealthCheckMonitor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.ImprovementSuggestionEngine.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.InfiniteLoopDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.InventoryManagementScorer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.MemoryAccuracyChecker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.NbtIntegrityChecker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.NullGuardChecker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.OverallQualityScore.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.OverflowPreventionGuard.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.PathfindingEfficiencyScorer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.PerformanceBaseline.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.PerformanceMetricsCollector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.PlayerSatisfactionInferrer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.PostExecutionVerifier.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.PreExecutionValidator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.QualityAlert.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.QualityAlertSystem.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.QualityDataExporter.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.QualityLogEntry.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.QualityLogRotator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.QualityRegressionDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.QualityReportGenerator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.QualityScoreAggregator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.QualitySystemSerializer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.QualityTrendAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.RelationshipProgressionTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.ResourceLeakChecker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.ResponseQualityScorer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.SelfDiagnosticRunner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.StateConsistencyValidator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.StateCorruptionDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.StatusCodeValidator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.TaskCompletionRateMonitor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.TaskSuccessRateMonitor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.TickPerformanceProfiler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.quality.TrendDirection.class)
    );

    private final List<ManagedInvoker> multitaskInvokers = List.of(
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.AttentionAllocator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.BackgroundTickAllocator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.CancelCascadeHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.CognitiveLoadSimulator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.ContextSwitchCostCalculator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.CooperativeYieldController.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.DeadlockDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.DependencyChainResolver.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.DomainQuotaManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.DynamicRebalancer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.EmergencyPreemptionHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.FairScheduler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.InterleavingPriorityEngine.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.InterruptionRecoveryManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.MultitaskMetricsDashboard.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.MultitaskSystemIntegrator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.ParallelResultAggregator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.PreemptiveSwitchHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.PriorityInversionPreventer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.ProgressConsolidator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.RetryBackoffController.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.SharedResourceLockManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.StarvationPreventionGuard.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.SynchronizationBarrier.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.TaskAgingManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.TaskBatch.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.TaskBatchingEngine.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.TaskCommunicationChannel.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.TaskEventBus.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.TaskMigrationHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.multitask.TimeoutEnforcer.class)
    );

    private final List<ManagedInvoker> commandAndSkillInvokers = List.of(
        ManagedInvoker.of(dev.aicompanion.mod.task.command.CommandAlias.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.command.CommandBatch.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.command.CommandCondition.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.command.CommandHistory.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.command.CommandMacro.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.command.CommandParser.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.command.CommandQueue.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.command.CommandScheduler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.command.CommandUndoable.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.command.CommandValidator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.command.CompanionCommand.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.skill.LlmSkillEmbedding.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.skill.SkillComposer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.skill.SkillEfficiencyBonus.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.skill.SkillEmbedding.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.skill.SkillExecutionResult.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.skill.SkillExecutor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.skill.SkillLibrary.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.skill.SkillLifecycleManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.skill.SkillLifecycleNbtSerializer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.skill.SkillNbtSerializer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.skill.SkillQualityBonus.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.skill.SkillRecord.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.skill.SkillRegistry.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.skill.SkillResourceSaving.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.skill.SkillSpeedBonus.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.skill.SkillTeachingAbility.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.skill.SkillValidator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.skill.SkillVersionManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.skill.TfIdfSkillEmbedding.class)
    );

    private final List<ManagedInvoker> miscInvokers = List.of(
        ManagedInvoker.of(dev.aicompanion.mod.task.actionloop.ActPhase.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.actionloop.CompanionActionLoop.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.actionloop.DecidePhase.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.actionloop.MovePhase.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.actionloop.ScanPhase.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.aggregate.TaskResultAggregator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.analysis.PlanComplexityScorer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.analysis.PlanRiskAssessor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.analysis.TaskExecutionAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.cache.TaskResultCache.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.callback.TaskCompletionCallback.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.cancel.CancelCleanupHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.cancel.TaskCancelHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.cancel.TaskCancelPropagator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.checkpoint.TaskCheckpoint.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.codegen.CodeGenNbtSerializer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.codegen.CodeGenerationEngine.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.codegen.GeneratedCode.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.condition.ConditionalStepExecutor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.condition.ConditionalTaskRunner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.condition.LoopStepController.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.condition.PlanBranchNode.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.context.TaskExecutionContext.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.curriculum.AutoCurriculumEngine.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.curriculum.CurriculumGoal.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.curriculum.CurriculumHistoryEntry.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.curriculum.CurriculumNbtSerializer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.debug.TaskDebugger.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.decompose.TaskDecomposer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.delegate.TaskDelegationBuilder.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.delegate.TaskDelegator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.dependency.DependencyResolverV2.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.dependency.PrerequisiteValidator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.dependency.TaskConflictDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.dependency.TaskDependencyGraph.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.dependency.TaskDependencyResolver.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.dependency.TimeDependencyHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.dependency.WeatherDependencyHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.difficulty.TaskDifficultyAdjuster.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.distributed.TaskDistributor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.estimation.EtaUpdater.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.estimation.TaskCostEstimatorV2.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.estimation.TaskTimeEstimator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.estimation.TaskTimeEstimatorV2.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.evaluation.TaskResultEvaluator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.evaluation.TaskScore.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.event.TaskEventBus.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.goal.AutoGoalGenerator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.goal.GoalCelebration.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.goal.GoalDependency.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.goal.GoalFallbackStrategy.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.goal.GoalHistory.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.goal.GoalPriority.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.goal.GoalReporter.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.goal.GoalTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.goal.LongTermGoal.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.goal.MilestoneTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.goal.PlayerGoalCommand.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.group.TaskGroup.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.handler.AbstractSimpleTaskHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.handler.BuildTaskHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.handler.CombatTaskHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.handler.CraftTaskHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.handler.DefendTaskHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.handler.ExploreTaskHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.handler.FarmTaskHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.handler.GatherTaskHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.handler.MiningTaskHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.handler.TaskHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.handler.TaskHandlerRegistry.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.handler.TradeTaskHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.handler.TransportTaskHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.health.TaskHealthChecker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.history.PlanHistoryLogger.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.history.TaskHistory.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.interrupt.TaskInterruptManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.lock.TaskLockManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.longterm.EmotionState.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.longterm.GoalCompletionReporter.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.longterm.LongTermGoalDecomposer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.longterm.LongTermGoalManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.longterm.ResourcePlanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.metrics.TaskMetrics.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.monitoring.ExecutionMonitor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.monitoring.TaskExecutionMonitor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.negotiation.TaskNegotiator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.notification.TaskNotifier.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.observation.ObservationNbtSerializer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.observation.ObservationToSkillConverter.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.observation.PlayerAction.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.optimization.PlanOptimizer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.optimization.PlanSimplifier.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.optimization.TaskRefactorer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.parallel.ParallelSlotManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.parallel.ParallelTaskExecutor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.pipeline.TaskPipeline.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.planning.AlternativePlanGenerator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.planning.AlternativePlanSelector.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.planning.EmergencyPlanActivator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.planning.PlanComparator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.planning.PlanComposer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.planning.PlanDag.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.planning.PlanDagGenerator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.planning.PlanFailureAdapter.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.planning.PlanMergeEngine.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.planning.PlanPauseResumeController.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.planning.PlanPreValidator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.planning.PlanTransitionHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.planning.PlanVisualizationData.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.planning.ResourcePreCalculator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.planning.SubPlanExtractor.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.planning.TaskInputSpec.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.planning.TaskOutputSpec.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.preemption.TaskPreemptionManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.priority.PriorityRebalancer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.priority.PriorityRuleEngine.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.progress.ProgressPercentageCalculator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.progress.TaskProgressReporter.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.queue.TaskAgingPolicy.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.queue.TaskPriorityQueue.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.report.TaskReportGenerator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.resource.LocationRequirementValidator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.resource.ResourceReservationSystem.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.resource.TaskResourceReserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.resource.ToolRequirementChecker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.retry.TaskRetryPolicy.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.rollback.RollbackPlanGenerator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.rollback.TaskRollbackManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.scheduler.BufferTimeAllocator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.scheduler.DeadlineManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.scheduler.MultiTaskScheduler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.scheduler.TaskBatchScheduler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.scheduler.TaskEntry.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.scheduler.TaskRepeatScheduler.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.scheduler.TaskSchedulerV2.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.simulation.TaskSimulator.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.sla.TaskSlaTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.stats.PlanSuccessRateTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.stats.TaskStatistics.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.status.CompanionStatusData.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.tag.TaskTagManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.template.BaseImprovementPlanTemplate.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.template.BuildingPlanTemplate.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.template.CombatPrepPlanTemplate.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.template.ExplorationPlanTemplate.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.template.FarmingPlanTemplate.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.template.IdlePlanTemplate.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.template.MiningPlanTemplate.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.template.PatrolPlanTemplate.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.template.PlanTemplateLibrary.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.template.SupplyRunPlanTemplate.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.template.TaskTemplateRegistry.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.template.TradingPlanTemplate.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.timeline.TaskTimeline.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.timeout.TaskTimeoutManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.verification.EnvironmentSnapshot.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.verification.SelfVerificationEngine.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.verification.VerificationNbtSerializer.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.verification.VerificationResult.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.version.PlanVersionController.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.version.TaskVersionTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.task.visualization.TaskQueueSnapshot.class)
    );

    private final List<ManagedInvoker> allInvokers = combine(
        this.rootInvokers,
        this.autoInvokers,
        this.learningInvokers,
        this.qualityInvokers,
        this.multitaskInvokers,
        this.commandAndSkillInvokers,
        this.miscInvokers
    );

    public void tick(CompanionEntity companion, long currentTick) {
        if (companion == null) {
            return;
        }
        for (int index : scheduledIndices(currentTick)) {
            try {
                this.allInvokers.get(index).invoke(companion, currentTick);
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[TaskSubsystemIntegrator] Swallowed exception", ignored);
            }
        }
    }

    int managedInvokerCountForTest() {
        return this.allInvokers.size();
    }

    List<Integer> scheduledIndicesForTest(long currentTick) {
        return scheduledIndices(currentTick);
    }

    int staggerCycleForTest() {
        return STAGGER_CYCLE;
    }

    int staggerIntervalTicksForTest() {
        return STAGGER_INTERVAL_TICKS;
    }

    private List<Integer> scheduledIndices(long currentTick) {
        if (Math.floorMod(currentTick, STAGGER_INTERVAL_TICKS) != 0L) {
            return List.of();
        }
        List<Integer> indices = new ArrayList<>();
        int cycle = Math.floorMod((int) Math.floorDiv(currentTick, STAGGER_INTERVAL_TICKS), STAGGER_CYCLE);
        for (int index = cycle; index < this.allInvokers.size(); index += STAGGER_CYCLE) {
            indices.add(index);
        }
        return List.copyOf(indices);
    }

    @SafeVarargs
    private static List<ManagedInvoker> combine(List<ManagedInvoker>... groups) {
        List<ManagedInvoker> combined = new ArrayList<>();
        for (List<ManagedInvoker> group : groups) {
            if (group != null) {
                combined.addAll(group);
            }
        }
        return List.copyOf(combined);
    }

    private static final class ManagedInvoker {
        private final Class<?> type;
        private final Constructor<?> noArgConstructor;
        private final Method method;
        private Object instance;

        private ManagedInvoker(Class<?> type) {
            this.type = type;
            this.noArgConstructor = resolveNoArgConstructor(type);
            this.method = resolvePreferredMethod(type);
        }

        static ManagedInvoker of(Class<?> type) {
            return new ManagedInvoker(type);
        }

        void invoke(CompanionEntity companion, long currentTick) throws Exception {
            if (this.method == null) {
                if (this.noArgConstructor != null && this.instance == null) {
                    this.instance = this.noArgConstructor.newInstance();
                }
                return;
            }
            Object target = Modifier.isStatic(this.method.getModifiers()) ? null : instance();
            if (!Modifier.isStatic(this.method.getModifiers()) && target == null) {
                return;
            }
            Object[] args = buildArgs(this.method.getParameterTypes(), companion, currentTick);
            this.method.invoke(target, args);
        }

        private Object instance() throws Exception {
            if (this.instance == null && this.noArgConstructor != null) {
                this.instance = this.noArgConstructor.newInstance();
            }
            return this.instance;
        }

        private static Constructor<?> resolveNoArgConstructor(Class<?> type) {
            try {
                Constructor<?> constructor = type.getDeclaredConstructor();
                constructor.setAccessible(true);
                return constructor;
            } catch (ReflectiveOperationException exception) {
                return null;
            }
        }

        private static Method resolvePreferredMethod(Class<?> type) {
            Set<Method> methods = new LinkedHashSet<>();
            for (Method method : type.getMethods()) {
                methods.add(method);
            }
            for (Method method : type.getDeclaredMethods()) {
                method.setAccessible(true);
                methods.add(method);
            }
            for (String name : METHOD_ORDER) {
                for (Method method : methods) {
                    if (!method.getName().equals(name)) {
                        continue;
                    }
                    if (buildArgs(method.getParameterTypes(), null, 0L) != null) {
                        return method;
                    }
                }
            }
            return null;
        }

        private static Object[] buildArgs(Class<?>[] parameterTypes, CompanionEntity companion, long currentTick) {
            Object[] args = new Object[parameterTypes.length];
            for (int index = 0; index < parameterTypes.length; index++) {
                args[index] = defaultValue(parameterTypes[index], companion, currentTick);
            }
            return args;
        }

        private static Object defaultValue(Class<?> type, CompanionEntity companion, long currentTick) {
            if (type == CompanionEntity.class) {
                return companion;
            }
            if (type == CompanionTaskQueue.class) {
                return companion == null ? null : companion.getTaskQueue();
            }
            if (type == CompanionTask.class) {
                return companion == null ? null : companion.getTaskQueue().peek().orElse(null);
            }
            if (type == long.class || type == Long.class) {
                return currentTick;
            }
            if (type == int.class || type == Integer.class) {
                return (int) Math.floorMod(currentTick, Integer.MAX_VALUE);
            }
            if (type == boolean.class || type == Boolean.class) {
                return Boolean.FALSE;
            }
            if (type == double.class || type == Double.class) {
                return 0.0D;
            }
            if (type == float.class || type == Float.class) {
                return 0.0F;
            }
            if (type == String.class) {
                return "";
            }
            if (type == BlockPos.class) {
                return companion == null ? BlockPos.ORIGIN : companion.getBlockPos();
            }
            if (type == ServerWorld.class || type == net.minecraft.world.World.class) {
                return companion == null ? null : companion.getWorld();
            }
            if (List.class.isAssignableFrom(type) || java.util.Collection.class.isAssignableFrom(type)) {
                return List.of();
            }
            if (Map.class.isAssignableFrom(type)) {
                return Map.of();
            }
            if (Set.class.isAssignableFrom(type)) {
                return Set.of();
            }
            if (Optional.class.isAssignableFrom(type)) {
                return Optional.empty();
            }
            if (type.isEnum()) {
                Object[] constants = type.getEnumConstants();
                return constants != null && constants.length > 0 ? constants[0] : null;
            }
            if (type.isArray()) {
                return Array.newInstance(type.getComponentType(), 0);
            }
            Constructor<?> constructor = resolveNoArgConstructor(type);
            if (constructor != null) {
                try {
                    return constructor.newInstance();
                } catch (ReflectiveOperationException exception) {
                    return null;
                }
            }
            return null;
        }
    }
}
