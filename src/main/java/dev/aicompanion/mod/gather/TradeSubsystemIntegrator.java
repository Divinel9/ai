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
        slot(40, this.tradeCoalCycler, CYCLE_COUNT)
    );

    void tick(CompanionEntity companion, long currentTick) {
        tickSlots(this.slots, companion, currentTick, CYCLE_COUNT);
    }
}
