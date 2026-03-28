package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.AiCompanionMod;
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

public final class ObservationSubsystemIntegrator {
    private static final int STAGGER_CYCLE = 30;
    private static final int STAGGER_INTERVAL_TICKS = 20;
    private static final List<String> METHOD_ORDER = List.of(
        "tick",
        "update",
        "observe",
        "detect",
        "analyze",
        "scan",
        "track",
        "forecast",
        "report",
        "record",
        "collect",
        "statusCode",
        "summary"
    );

    private final List<ManagedInvoker> rootInvokers = List.of(
        ManagedInvoker.of(dev.aicompanion.mod.observation.AcousticEnvironmentAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.AncientCityAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.AnimalBehaviorObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.AnimalCuriosityBehavior.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.AnimalObserverImpl.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.AnimalPenMapper.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.AuroraDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.BastionAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.BiomeAnalysisReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.BiomeFaunaAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.BiomeFloraAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.BiomeTransitionDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.BlockChangeDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.BrewingStandObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.BuildProgressObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.BuildingFootprintMapper.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.CaveSystemMapper.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.ChestContentScanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.ChunkActivityHeatmap.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.CliffHesitation.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.CombatStyleObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.CropFieldMapper.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.CropMaturityObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.DangerLevelAssessment.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.DangerZoneHeatmap.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.DaylightCycleTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.DesertTempleAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.DungeonAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.EchoLocator.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.ElevationProfiler.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.EnchantmentTableObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.EndCityAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.EntityClassificationReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.EntityMovementTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.EnvironmentChangeLogger.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.FarmingEfficiencyObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.FogDensityMeasurer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.FurnaceStatusObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.GatheringPatternObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.GravityAnomalyDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.GroundCompositionAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.HeightMapGenerator.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.IglooAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.JungleTempleAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.LavaFlowAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.LightDeficiencyMapper.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.LightLevelReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.LightObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.LightObserverImpl.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.MagneticFieldSimulator.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.MineshaftAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.MobBehaviorLogger.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.MobDensityHeatmap.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.MobPopulationReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.NavigationTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.NetherFortressAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.ObservationAdapterSupport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.ObservationManager.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.ObservationReportHandler.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.ObservationRound2Support.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.ObservationStabilityScorer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.ObservationTrendAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.ObserverHub.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.OceanMonumentAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.OreExposureDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.PathNetworkMapper.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.PillagerOutpostAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.PlantGrowthObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.PlayerActionRecognizer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.PlayerActivityHeatmap.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.PlayerBuildStyleAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.PlayerDeathObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.PlayerProgressObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.PortalObserverImpl.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.PortalStatusObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.RareItemDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.RedstoneCircuitDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.ResourceDensityHeatmap.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.ResourceObserverImpl.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.ResourceScanReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.RuinDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.RuinedPortalAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.SeasonalChangeDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.SecretLocationDiscovery.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.ShipwreckAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.SkyConditionObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.SoundDetectionSystem.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.SoundSourceLocator.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.SpawnableAreaDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.SpawnerDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.StarMapObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.StrongholdTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.StructureDetectionReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.StructureObserverImpl.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.TerrainAnalysisReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.ThermalScanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.TideSimulator.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.TimeObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.TrailRuinAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.VegetationDensityScanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.VillageDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.VisibilityRangeEstimator.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.WaterBodyDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.WaterFlowAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.WaterSourceMapper.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.WeatherForecastReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.WeatherObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.WeatherTransitionObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.WindDirectionEstimator.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.ThreatObserverImpl.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.WoodlandMansionAnalyzer.class)
    );

    private final List<ManagedInvoker> autonomyInvokers = List.of(
        ManagedInvoker.of(dev.aicompanion.mod.observation.autonomy.AnimalOvercrowdingDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.autonomy.CreeperDistanceKeeper.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.autonomy.DangerWarningProposer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.autonomy.FallPreventionChecker.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.autonomy.HarvestDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.autonomy.InventoryFullDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.autonomy.ItemDiscoveryReporter.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.autonomy.LavaAvoidancePlanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.autonomy.LowHealthWarner.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.autonomy.StructureDiscoveryReporter.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.autonomy.ThreatRetreatDecider.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.autonomy.ToolDurabilityWarner.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.autonomy.VillagerDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.autonomy.WaterEscapePlanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.autonomy.WeatherPreparationSuggester.class)
    );

    private final List<ManagedInvoker> changeInvokers = List.of(
        ManagedInvoker.of(dev.aicompanion.mod.observation.change.BlockChangeAggregator.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.change.BlockChangeDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.change.ChestChangeDetector.class)
    );

    private final List<ManagedInvoker> supportInvokers = List.of(
        ManagedInvoker.of(dev.aicompanion.mod.observation.config.ObservationConfig.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.curiosity.CuriosityDriver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.dynamic.DynamicScanRadius.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.fatigue.ObservationFatigue.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.filter.ObservationFilter.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.log.ObservationLogger.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.pathfinding.ObservationPathRecommender.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.priority.ObservationPrioritizer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.queue.ObservationEventQueue.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.reporting.ReportFrequencyController.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.sharing.ObservationSharer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.stats.KillCounter.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.stats.ObservationStats.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.visibility.LineOfSightChecker.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.visibility.NightVisionLimiter.class)
    );

    private final List<ManagedInvoker> hazardInvokers = List.of(
        ManagedInvoker.of(dev.aicompanion.mod.observation.hazard.DangerCorridorMapper.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.hazard.EnvironmentRiskMap.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.hazard.ExplosionDamageAssessor.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.hazard.ExplosionDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.hazard.FallingBlockRiskDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.hazard.FireDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.hazard.FireSpreadMonitor.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.hazard.FloodRiskAssessor.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.hazard.FluidFlowTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.hazard.LightningStrikeRisk.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.hazard.NetherHazardDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.hazard.SafePathFinder.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.hazard.SafeZoneDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.hazard.SafeZoneIdentifier.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.hazard.TrapDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.hazard.WeatherRiskAssessor.class)
    );

    private final List<ManagedInvoker> historyAndPlayerInvokers = List.of(
        ManagedInvoker.of(dev.aicompanion.mod.observation.history.ObservationHistoryAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.history.WeatherHistoryRecorder.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.player.EntityMovementAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.player.FoodLevelObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.player.NearbyPlayerDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.player.PlayerActionPredictor.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.player.PlayerBehaviorAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.player.PlayerFatigueInferrer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.player.PlayerHealthDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.player.PlayerHungerDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.player.PlayerInventoryTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.player.XpLevelTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.resource.CropGrowthObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.resource.OreDensityEstimator.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.resource.ResourceDepletionPredictor.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.resource.ResourceScarcityDetector.class)
    );

    private final List<ManagedInvoker> reportInvokers = List.of(
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.BuildingCompletionReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.BuildingReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.CombatPerformanceReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.CombatReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.CompanionSelfReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.CompanionStatusReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.DailyActivityReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.DailyReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.EmotionReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.EnvironmentReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.EnvironmentReporter.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.EnvironmentSafetyReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.ExplorationDiscoveryReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.ExplorationReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.FarmingReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.GatheringReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.HealthReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.IncidentReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.InventoryReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.ObservationReportSupport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.PerformanceReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.ProgressReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.RelationshipProgressReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.RelationshipReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.ResourceGatheringReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.ResourceReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.SafetyReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.SkillProgressionReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.SkillReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.SummaryReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.TradingReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.WeeklyProgressReport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.report.WeeklyReport.class)
    );

    private final List<ManagedInvoker> scannerInvokers = List.of(
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.AltitudeScanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.AnimalPenCounter.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.BaseSecurityScanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.BiomeBoundaryDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.BiomeEntryDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.BiomeScanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.BlockScanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.BossMobDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.CaveMapper.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.ChestContentScanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.ChunkScanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.DayNightDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.DeepslateDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.DepthEstimator.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.DepthScanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.EndermanGazeDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.EntityScanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.ExperienceOrbDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.FullScanController.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.GameDayTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.HumidityScanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.LightLevelAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.LightLevelMonitor.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.LightScanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.MobFarmObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.MoonPhaseTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.NightfallCountdown.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.OreDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.PassiveMobMigrationTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.PortalDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.PortalProximityMonitor.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.RareMobDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.RedstoneActivityMonitor.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.RedstoneSignalDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.ScannerSurfaceSupport.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.SkyExposureCalculator.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.StructureClassifier.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.StructureDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.StructureEntranceDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.StructureScanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.SurfaceDistanceCalculator.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.TemperatureScanner.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.TerrainProfiler.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.TraversabilityAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.VillagerActivityMonitor.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.WeatherChangeDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.WeatherForecast.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.scanner.WeatherImpactAnalyzer.class)
    );

    private final List<ManagedInvoker> soundStatusThreatInvokers = List.of(
        ManagedInvoker.of(dev.aicompanion.mod.observation.sound.AmbientNoiseLevel.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.sound.SoundDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.sound.SoundSourceTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.status.ArmorDamageMonitor.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.status.EnchantmentDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.status.PotionEffectMonitor.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.status.StatusEffectDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.status.ToolDurabilityObserver.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.threat.ChunkDangerRater.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.threat.CombatThreatScorer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.threat.HostileClusterDetector.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.threat.HostilePatrolAnalyzer.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.threat.MobSpawnDensityTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.threat.PhantomSpawnRiskCalculator.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.threat.RaidWarningSystem.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.threat.SpawnerTracker.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.threat.ThreatPredictor.class),
        ManagedInvoker.of(dev.aicompanion.mod.observation.threat.WardenProximityAlert.class)
    );

    private final List<ManagedInvoker> allInvokers = combine(
        this.rootInvokers,
        this.autonomyInvokers,
        this.changeInvokers,
        this.supportInvokers,
        this.hazardInvokers,
        this.historyAndPlayerInvokers,
        this.reportInvokers,
        this.scannerInvokers,
        this.soundStatusThreatInvokers
    );

    public void tick(CompanionEntity companion, long currentTick) {
        if (companion == null) {
            return;
        }
        for (int index : scheduledIndices(currentTick)) {
            try {
                this.allInvokers.get(index).invoke(companion, currentTick);
            } catch (Exception ex) {
                AiCompanionMod.LOGGER.debug("ObservationSubsystem tick failed for invoker at index {}: {}", index, ex.getMessage(), ex);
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
            if (args == null) {
                return;
            }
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
                AiCompanionMod.LOGGER.debug("No no-arg constructor for {}: {}", type.getSimpleName(), exception.getMessage());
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
                if (companion != null && companion.getWorld() instanceof ServerWorld serverWorld) {
                    return serverWorld;
                }
                return null;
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
                    AiCompanionMod.LOGGER.debug("Failed to create default value for {}: {}", type.getSimpleName(), exception.getMessage());
                    return null;
                }
            }
            return null;
        }
    }
}
