package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;

final class TradeSubsystemIntegrator extends AbstractSubsystemIntegrator {
    private static final int CYCLE_COUNT = 10;

    private final TradeArrowCycler tradeArrowCycler = new TradeArrowCycler();
    private final TradeBatchOptimizer tradeBatchOptimizer = new TradeBatchOptimizer();
    private final TradeBookCycler tradeBookCycler = new TradeBookCycler();
    private final TradeClericEmeraldFarm tradeClericEmeraldFarm = new TradeClericEmeraldFarm();
    private final TradeCooldownTracker tradeCooldownTracker = new TradeCooldownTracker();
    private final TradeCropCycler tradeCropCycler = new TradeCropCycler();
    private final TradeDiamondCycler tradeDiamondCycler = new TradeDiamondCycler();
    private final TradeEmeraldPlanner tradeEmeraldPlanner = new TradeEmeraldPlanner();
    private final TradeEmeraldOptimizer tradeEmeraldOptimizer = new TradeEmeraldOptimizer();
    private final TradeEnchantedBookTracker tradeEnchantedBookTracker = new TradeEnchantedBookTracker();
    private final TradeFarmerOptimizer tradeFarmerOptimizer = new TradeFarmerOptimizer();
    private final TradeFishCycler tradeFishCycler = new TradeFishCycler();
    private final TradeFleshCycler tradeFleshCycler = new TradeFleshCycler();
    private final TradeGlassCycler tradeGlassCycler = new TradeGlassCycler();
    private final TradeGoldCycler tradeGoldCycler = new TradeGoldCycler();
    private final TradeHeroOfVillageTracker tradeHeroOfVillageTracker = new TradeHeroOfVillageTracker();
    private final TradeIronCycler tradeIronCycler = new TradeIronCycler();
    private final TradeLibrarianOptimizer tradeLibrarianOptimizer = new TradeLibrarianOptimizer();
    private final TradeMapCollector tradeMapCollector = new TradeMapCollector();
    private final TradeGoalManager tradeGoalManager = new TradeGoalManager();
    private final TradeInventoryOptimizer tradeInventoryOptimizer = new TradeInventoryOptimizer();
    private final TradeInventoryTracker tradeInventoryTracker = new TradeInventoryTracker();
    private final TradeItemPriceTracker tradeItemPriceTracker = new TradeItemPriceTracker();
    private final TradeOfferAnalyzer tradeOfferAnalyzer = new TradeOfferAnalyzer();
    private final TradePaperCycler tradePaperCycler = new TradePaperCycler();
    private final TradePiglinBarter tradePiglinBarter = new TradePiglinBarter();
    private final TradePriceTrendAnalyzer tradePriceTrendAnalyzer = new TradePriceTrendAnalyzer();
    private final TradeReliabilityTracker tradeReliabilityTracker = new TradeReliabilityTracker();
    private final TradeRiskManager tradeRiskManager = new TradeRiskManager();
    private final TradeRoutePlanner tradeRoutePlanner = new TradeRoutePlanner();
    private final TradeStatsCollector tradeStatsCollector = new TradeStatsCollector();
    private final TradeStoneCycler tradeStoneCycler = new TradeStoneCycler();
    private final TradeSupplyDemandAnalyzer tradeSupplyDemandAnalyzer = new TradeSupplyDemandAnalyzer();
    private final TradeSystemManager tradeSystemManager = new TradeSystemManager();
    private final TradeTerracottaCycler tradeTerracottaCycler = new TradeTerracottaCycler();
    private final TradeTimingOptimizer tradeTimingOptimizer = new TradeTimingOptimizer();
    private final TradeVillagerLevelTracker tradeVillagerLevelTracker = new TradeVillagerLevelTracker();
    private final TradeVillagerProfessionOptimizer tradeVillagerProfessionOptimizer = new TradeVillagerProfessionOptimizer();
    private final TradeWanderingTraderMonitor tradeWanderingTraderMonitor = new TradeWanderingTraderMonitor();
    private final TradeWoolCycler tradeWoolCycler = new TradeWoolCycler();
    private final TradeCoalCycler tradeCoalCycler = new TradeCoalCycler();
    // --- wired orphans ---
    private final TradeAchievements tradeAchievements = new TradeAchievements();
    private final TradeAutoSellDetector tradeAutoSellDetector = new TradeAutoSellDetector();
    private final TradeBulkOrderManager tradeBulkOrderManager = new TradeBulkOrderManager();
    private final TradeCrossDimensionPlanner tradeCrossDimensionPlanner = new TradeCrossDimensionPlanner();
    private final TradeDiversificationPlanner tradeDiversificationPlanner = new TradeDiversificationPlanner();
    private final TradeEconomicMilestones tradeEconomicMilestones = new TradeEconomicMilestones();
    private final TradeEconomicNotifier tradeEconomicNotifier = new TradeEconomicNotifier();
    private final TradeEconomyDashboard tradeEconomyDashboard = new TradeEconomyDashboard();
    private final TradeEconomyForecaster tradeEconomyForecaster = new TradeEconomyForecaster();
    private final TradeEmeraldBalanceTracker tradeEmeraldBalanceTracker = new TradeEmeraldBalanceTracker();
    private final TradeEmeraldFarmCycle tradeEmeraldFarmCycle = new TradeEmeraldFarmCycle();
    private final TradeEnchantmentSeeker tradeEnchantmentSeeker = new TradeEnchantmentSeeker();
    private final TradeExpeditionPlanner tradeExpeditionPlanner = new TradeExpeditionPlanner();
    private final TradeHistoryLogger tradeHistoryLogger = new TradeHistoryLogger();
    private final TradeInflationSimulator tradeInflationSimulator = new TradeInflationSimulator();
    private final TradeInterruptHandler tradeInterruptHandler = new TradeInterruptHandler();
    private final TradeLogisticsPlanner tradeLogisticsPlanner = new TradeLogisticsPlanner();
    private final TradeMapTrader tradeMapTrader = new TradeMapTrader();
    private final TradeMarketCrashResponse tradeMarketCrashResponse = new TradeMarketCrashResponse();
    private final TradeNegotiationSimulator tradeNegotiationSimulator = new TradeNegotiationSimulator();
    private final TradeNegotiationStrategy tradeNegotiationStrategy = new TradeNegotiationStrategy();
    private final TradeOfferCache tradeOfferCache = new TradeOfferCache();
    private final TradePartnerRanker tradePartnerRanker = new TradePartnerRanker();
    private final TradePriorityQueue tradePriorityQueue = new TradePriorityQueue();
    private final TradeRareItemDetector tradeRareItemDetector = new TradeRareItemDetector();
    private final TradeRouteOptimizer tradeRouteOptimizer = new TradeRouteOptimizer();
    private final TradeValueHoldList tradeValueHoldList = new TradeValueHoldList();
    private final TradeVillagerBreedingPlanner tradeVillagerBreedingPlanner = new TradeVillagerBreedingPlanner();
    private final TradeVillagerJobAssigner tradeVillagerJobAssigner = new TradeVillagerJobAssigner();
    private final TradeVillagerReputation tradeVillagerReputation = new TradeVillagerReputation();
    private final TradeVillagerScheduleAwareness tradeVillagerScheduleAwareness = new TradeVillagerScheduleAwareness();
    private final TradeWorkstationPlacer tradeWorkstationPlacer = new TradeWorkstationPlacer();

    private final List<IntegrationSlot> slots = List.of(
        slot(0, this.tradeArrowCycler, CYCLE_COUNT),
        slot(1, this.tradeBatchOptimizer, CYCLE_COUNT),
        slot(2, this.tradeBookCycler, CYCLE_COUNT),
        slot(3, this.tradeClericEmeraldFarm, CYCLE_COUNT),
        slot(4, this.tradeCooldownTracker, CYCLE_COUNT),
        slot(5, this.tradeCropCycler, CYCLE_COUNT),
        slot(6, this.tradeDiamondCycler, CYCLE_COUNT),
        slot(7, this.tradeEmeraldPlanner, CYCLE_COUNT),
        slot(8, this.tradeEmeraldOptimizer, CYCLE_COUNT),
        slot(9, this.tradeEnchantedBookTracker, CYCLE_COUNT),
        slot(10, this.tradeFarmerOptimizer, CYCLE_COUNT),
        slot(11, this.tradeFishCycler, CYCLE_COUNT),
        slot(12, this.tradeFleshCycler, CYCLE_COUNT),
        slot(13, this.tradeGlassCycler, CYCLE_COUNT),
        slot(14, this.tradeGoldCycler, CYCLE_COUNT),
        slot(15, this.tradeHeroOfVillageTracker, CYCLE_COUNT),
        slot(16, this.tradeIronCycler, CYCLE_COUNT),
        slot(17, this.tradeLibrarianOptimizer, CYCLE_COUNT),
        slot(18, this.tradeMapCollector, CYCLE_COUNT),
        slot(19, this.tradeGoalManager, CYCLE_COUNT),
        slot(20, this.tradeInventoryOptimizer, CYCLE_COUNT),
        slot(21, this.tradeInventoryTracker, CYCLE_COUNT),
        slot(22, this.tradeItemPriceTracker, CYCLE_COUNT),
        slot(23, this.tradeOfferAnalyzer, CYCLE_COUNT),
        slot(24, this.tradePaperCycler, CYCLE_COUNT),
        slot(25, this.tradePiglinBarter, CYCLE_COUNT),
        slot(26, this.tradePriceTrendAnalyzer, CYCLE_COUNT),
        slot(27, this.tradeReliabilityTracker, CYCLE_COUNT),
        slot(28, this.tradeRiskManager, CYCLE_COUNT),
        slot(29, this.tradeRoutePlanner, CYCLE_COUNT),
        slot(30, this.tradeStatsCollector, CYCLE_COUNT),
        slot(31, this.tradeStoneCycler, CYCLE_COUNT),
        slot(32, this.tradeSupplyDemandAnalyzer, CYCLE_COUNT),
        slot(33, this.tradeSystemManager, CYCLE_COUNT),
        slot(34, this.tradeTerracottaCycler, CYCLE_COUNT),
        slot(35, this.tradeTimingOptimizer, CYCLE_COUNT),
        slot(36, this.tradeVillagerLevelTracker, CYCLE_COUNT),
        slot(37, this.tradeVillagerProfessionOptimizer, CYCLE_COUNT),
        slot(38, this.tradeWanderingTraderMonitor, CYCLE_COUNT),
        slot(39, this.tradeWoolCycler, CYCLE_COUNT),
        slot(40, this.tradeCoalCycler, CYCLE_COUNT),
        // --- wired orphans ---
        slot(41, this.tradeAchievements, CYCLE_COUNT),
        slot(42, this.tradeAutoSellDetector, CYCLE_COUNT),
        slot(43, this.tradeBulkOrderManager, CYCLE_COUNT),
        slot(44, this.tradeCrossDimensionPlanner, CYCLE_COUNT),
        slot(45, this.tradeDiversificationPlanner, CYCLE_COUNT),
        slot(46, this.tradeEconomicMilestones, CYCLE_COUNT),
        slot(47, this.tradeEconomicNotifier, CYCLE_COUNT),
        slot(48, this.tradeEconomyDashboard, CYCLE_COUNT),
        slot(49, this.tradeEconomyForecaster, CYCLE_COUNT),
        slot(50, this.tradeEmeraldBalanceTracker, CYCLE_COUNT),
        slot(51, this.tradeEmeraldFarmCycle, CYCLE_COUNT),
        slot(52, this.tradeEnchantmentSeeker, CYCLE_COUNT),
        slot(53, this.tradeExpeditionPlanner, CYCLE_COUNT),
        slot(54, this.tradeHistoryLogger, CYCLE_COUNT),
        slot(55, this.tradeInflationSimulator, CYCLE_COUNT),
        slot(56, this.tradeInterruptHandler, CYCLE_COUNT),
        slot(57, this.tradeLogisticsPlanner, CYCLE_COUNT),
        slot(58, this.tradeMapTrader, CYCLE_COUNT),
        slot(59, this.tradeMarketCrashResponse, CYCLE_COUNT),
        slot(60, this.tradeNegotiationSimulator, CYCLE_COUNT),
        slot(61, this.tradeNegotiationStrategy, CYCLE_COUNT),
        slot(62, this.tradeOfferCache, CYCLE_COUNT),
        slot(63, this.tradePartnerRanker, CYCLE_COUNT),
        slot(64, this.tradePriorityQueue, CYCLE_COUNT),
        slot(65, this.tradeRareItemDetector, CYCLE_COUNT),
        slot(66, this.tradeRouteOptimizer, CYCLE_COUNT),
        slot(67, this.tradeValueHoldList, CYCLE_COUNT),
        slot(68, this.tradeVillagerBreedingPlanner, CYCLE_COUNT),
        slot(69, this.tradeVillagerJobAssigner, CYCLE_COUNT),
        slot(70, this.tradeVillagerReputation, CYCLE_COUNT),
        slot(71, this.tradeVillagerScheduleAwareness, CYCLE_COUNT),
        slot(72, this.tradeWorkstationPlacer, CYCLE_COUNT)
    );

    void tick(CompanionEntity companion, long currentTick) {
        tickSlots(this.slots, companion, currentTick, CYCLE_COUNT);
    }
}
