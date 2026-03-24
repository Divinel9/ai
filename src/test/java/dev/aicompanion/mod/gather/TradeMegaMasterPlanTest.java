package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.village.TradedItem;
import net.minecraft.village.TradeOffer;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

final class TradeMegaMasterPlanTest {
    @Test
    void priceTrackingAndBatchHelpersStayStable() {
        TradeTaskController controller = new TradeTaskController();
        TradeBatchOptimizer batchOptimizer = new TradeBatchOptimizer();
        TradeOfferScanner offerScanner = new TradeOfferScanner();

        controller.recordPrice("merchant_a", "bread", 6);
        controller.recordPrice("merchant_b", "bread", 4);
        assertEquals(4, controller.getBestPrice("bread").map(TradeTaskController.TradePriceRecord::cost).orElseThrow());

        TradeOffer cheapBread = new TradeOffer(new TradedItem(Items.EMERALD, 1), java.util.Optional.empty(), new ItemStack(Items.BREAD, 3), 0, 12, 1, 0.05F);
        TradeOffer wheatDeal = new TradeOffer(new TradedItem(Items.WHEAT, 20), java.util.Optional.empty(), new ItemStack(Items.EMERALD, 1), 0, 16, 1, 0.05F);
        List<TradeOffer> optimized = batchOptimizer.optimizeBatch(List.of(wheatDeal, cheapBread), 5);
        assertEquals(1, optimized.size());
        assertEquals(Items.BREAD, optimized.getFirst().getSellItem().getItem());
        assertEquals("trade:batch:offers=1:budget=5", batchOptimizer.emitCode(optimized.size(), 5));
        assertEquals("trade:scan:merchant=merchant_a:offers=2", offerScanner.emitCode("merchant_a", offerScanner.scanOffers("merchant_a", List.of(cheapBread, wheatDeal)).size()));
    }

    @Test
    void failureCooldownEmeraldAndPriorityHelpersStayStable() {
        TradeFailureAnalyzer failureAnalyzer = new TradeFailureAnalyzer();
        TradeCooldownTracker cooldownTracker = new TradeCooldownTracker();
        TradeEmeraldPlanner emeraldPlanner = new TradeEmeraldPlanner();
        TradeItemPrioritizer prioritizer = new TradeItemPrioritizer();

        assertEquals(
            "trade:failed:reason=no_stock:merchant=merchant_a:item=bread",
            failureAnalyzer.emitCode(failureAnalyzer.analyze(true, false, false, false, false), "merchant_a", "bread")
        );

        cooldownTracker.markCooldown("merchant_a", 100L);
        assertEquals(6000, cooldownTracker.getCooldownRemaining("merchant_a", 100L));
        assertEquals("trade:cooldown:merchant=merchant_a:remaining=5950", cooldownTracker.emitCode("merchant_a", 150L));

        TradeEmeraldPlanner.EmeraldPlan plan = emeraldPlanner.plan(4, 10, true);
        assertEquals("trade:emerald_plan:current=4:projected=10:action=farm", emeraldPlanner.emitCode(plan));

        List<String> priority = prioritizer.getPurchasePriority(java.util.Map.of("enchanted_book", 3, "bread", 1, "diamond_sword", 2));
        assertEquals(List.of("enchanted_book", "diamond_sword", "bread"), priority);
        assertEquals("trade:priority:item=enchanted_book:rank=1", prioritizer.emitCode(priority.getFirst(), 1));
    }

    @Test
    void tradeControllerUtilityMethodsStayStable() {
        assertTrue(TradeTaskController.hasMerchantMoved(new BlockPos(0, 64, 0), new BlockPos(6, 64, 0), 5));
        assertFalse(TradeTaskController.hasMerchantMoved(new BlockPos(0, 64, 0), new BlockPos(3, 64, 1), 5));
        assertEquals("trade:emerald_plan:bread:need=12:have=4", TradeTaskController.emeraldPlanStatusCode("bread", 12, 4));
        assertEquals("trade:priority:bread:2", TradeTaskController.tradeItemPriorityStatusCode("bread", 2));
    }

    @Test
    void inventorySpecialStatsGoalReliabilityAndNetworkHelpersStayStable() {
        TradeInventoryOptimizer inventoryOptimizer = new TradeInventoryOptimizer();
        TradeSpecialOfferDetector specialOfferDetector = new TradeSpecialOfferDetector();
        TradeStatsCollector statsCollector = new TradeStatsCollector();
        TradeGoalManager goalManager = new TradeGoalManager();
        TradeReliabilityTracker reliabilityTracker = new TradeReliabilityTracker();
        TradeNetworkManager networkManager = new TradeNetworkManager();
        TradeAutomationLoop loop = new TradeAutomationLoop();
        TradeProfitReport profitReport = new TradeProfitReport();
        MarketAnalyzer marketAnalyzer = new MarketAnalyzer();

        TradeInventoryOptimizer.InventoryPlan inventoryPlan = inventoryOptimizer.plan(
            Map.of("glass_bottle", 4, "bread", 2, "rotten_flesh", 1),
            TradeTaskController.TRADE_JUNK_ITEMS
        );
        assertEquals("trade:inventory:junk=5:keep_slots=3:cleanup=true", inventoryOptimizer.emitCode(inventoryPlan));

        assertTrue(specialOfferDetector.isSpecial("enchanted_book_sharpness"));
        assertEquals("trade:special:item=enchanted_book_sharpness:price=19", specialOfferDetector.emitCode("enchanted_book_sharpness", 19));

        TradeStatsCollector.TradeStats stats = statsCollector.summarize(List.of(
            new TradeProfitReport.TradeRecord("bread", 1, 3, 100L),
            new TradeProfitReport.TradeRecord("diamond_sword", 12, 16, 200L)
        ), 6);
        assertEquals("trade:stats:total=2:profit=6:best_deal=diamond_sword", statsCollector.emitCode(stats));

        assertEquals("trade:goal:type=emerald_income:progress=12/30", goalManager.emitCode("emerald_income", 12, 30));

        reliabilityTracker.record("merchant_a", true);
        reliabilityTracker.record("merchant_a", false);
        reliabilityTracker.record("merchant_a", true);
        assertEquals(0.67F, reliabilityTracker.getReliability("merchant_a"), 0.01F);
        assertEquals("trade:reliability:merchant=merchant_a:value=0.67", reliabilityTracker.emitCode("merchant_a"));

        List<TradeTaskController.MarketTradeOffer> offers = List.of(
            new TradeTaskController.MarketTradeOffer("bread", 1, 0, "merchant_a"),
            new TradeTaskController.MarketTradeOffer("bread", 0, 3, "merchant_b")
        );
        assertEquals("trade:network:steps=2:entry=merchant_a", networkManager.emitCode(networkManager.findArbitrage(offers).orElseThrow()));

        TradeAutomationLoop.TradeLoop tradeLoop = loop.incrementCycle(loop.createLoop("wheat", "emerald", "merchant_a"));
        assertEquals("trade:loop:merchant=merchant_a:cycle=1", loop.loopStatusCode(tradeLoop));

        TradeProfitReport.ProfitReport report = profitReport.generateReport(List.of(
            new TradeProfitReport.TradeRecord("bread", 1, 3, 100L),
            new TradeProfitReport.TradeRecord("wheat", 20, 24, 120L)
        ), 24000L);
        assertEquals("trade:report:profit=6:roi=0.29:trades=2", profitReport.toStatusCode(report));

        assertEquals("trade:trend:item=bread:value=falling", marketAnalyzer.trendStatusCode(
            "bread",
            marketAnalyzer.analyzeTrend("bread", List.of(new MarketAnalyzer.PricePoint(5, 1L), new MarketAnalyzer.PricePoint(3, 2L)))
        ));
    }

    @Test
    void professionReservationSavingsRestockBulkJournalAndCurrencyHelpersStayStable() {
        TradeProfessionCatalog professionCatalog = new TradeProfessionCatalog();
        TradeMerchantLevelTracker levelTracker = new TradeMerchantLevelTracker();
        TradeReservationSystem reservationSystem = new TradeReservationSystem();
        TradeEmeraldSavings savings = new TradeEmeraldSavings();
        TradeLocationRegistry locationRegistry = new TradeLocationRegistry();
        TradeRestockPredictor restockPredictor = new TradeRestockPredictor();
        TradeEfficiencyComparator efficiencyComparator = new TradeEfficiencyComparator();
        TradeBulkStrategy bulkStrategy = new TradeBulkStrategy();
        TradeJournal journal = new TradeJournal();
        TradeCurrencyManager currencyManager = new TradeCurrencyManager();
        TradeProfitCalculator profitCalculator = new TradeProfitCalculator();

        assertEquals("trade:profession:type=farmer:items=4", professionCatalog.emitCode("farmer"));

        assertTrue(levelTracker.record("merchant_a", 2));
        assertFalse(levelTracker.record("merchant_a", 2));
        assertEquals("trade:merchant_level:merchant=merchant_a:level=2", levelTracker.emitCode("merchant_a"));

        reservationSystem.reserve("merchant_a", "bread", 12);
        assertEquals("trade:reservation:merchant=merchant_a:item=bread:count=12", reservationSystem.emitCode("merchant_a"));

        assertEquals("trade:savings:target=64:current=20:budget=6", savings.emitCode(20));

        locationRegistry.registerTradePost(new BlockPos(10, 64, 20), "village_alpha");
        assertEquals("trade:post:village=village_alpha:pos=10,64,20", locationRegistry.emitCode("village_alpha"));

        restockPredictor.record("merchant_a", 100L);
        assertEquals("trade:restock:merchant=merchant_a:eta=5900", restockPredictor.emitCode("merchant_a", 200L));

        assertEquals("trade:efficiency_compare:merchant=merchant_a:score=13.00", efficiencyComparator.emitCode("merchant_a", efficiencyComparator.score(5, 4, true)));

        assertEquals("trade:bulk:steps=2:count=40", bulkStrategy.emitCode(bulkStrategy.planBulkTrade("bread", 40, "merchant_a")));

        journal.logTrade("merchant_a", "bread", 5, true);
        journal.logTrade("merchant_a", "emerald", 1, true);
        assertEquals("trade:journal:entries=2:last=merchant_a_emerald_true", journal.emitCode());

        assertEquals("trade:currency:net_worth=21", currencyManager.emitCode(currencyManager.getNetWorth(10, Map.of("bread", 2, "diamond", 1), profitCalculator)));
    }

    @Test
    void professionStrategiesStayStable() {
        TradeTaskController controller = new TradeTaskController();

        assertEquals("trade:profession:type=cleric:items=3", new TradeProfessionCatalog().emitCode("cleric"));
        assertEquals(
            "trade:strategy:farmer:focus=bread:budget=6",
            controller.currentProfessionStrategyStatus("farmer", List.of("bread", "wheat"), 6)
        );
        assertEquals(
            "trade:strategy:librarian:focus=enchanted_book:budget=24",
            controller.currentProfessionStrategyStatus("librarian", List.of("enchanted_book", "bookshelf"), 24)
        );
        assertEquals(
            "trade:strategy:toolsmith:focus=diamond_pickaxe:budget=20",
            controller.currentProfessionStrategyStatus("toolsmith", List.of("diamond_pickaxe", "iron_pickaxe"), 20)
        );
        assertEquals(
            "trade:strategy:weaponsmith:focus=iron_sword:budget=8",
            controller.currentProfessionStrategyStatus("weaponsmith", List.of("iron_sword", "stone_sword"), 8)
        );
        assertEquals(
            "trade:strategy:armorer:focus=diamond_chestplate:budget=28",
            controller.currentProfessionStrategyStatus("armorer", List.of("diamond_chestplate", "iron_boots"), 28)
        );
        assertEquals(
            "trade:strategy:cleric:focus=ender_pearl:budget=18",
            controller.currentProfessionStrategyStatus("cleric", List.of("ender_pearl", "redstone"), 18)
        );
        assertEquals(
            "trade:strategy:butcher:focus=cooked_chicken:budget=4",
            controller.currentProfessionStrategyStatus("butcher", List.of("cooked_chicken", "rabbit_stew"), 4)
        );
        assertEquals(
            "trade:strategy:leatherworker:focus=saddle:budget=18",
            controller.currentProfessionStrategyStatus("leatherworker", List.of("saddle", "item_frame"), 18)
        );
        assertEquals(
            "trade:strategy:shepherd:focus=white_wool:budget=11",
            controller.currentProfessionStrategyStatus("shepherd", List.of("white_wool", "painting"), 11)
        );
        assertEquals(
            "trade:strategy:fletcher:focus=arrow:budget=6",
            controller.currentProfessionStrategyStatus("fletcher", List.of("arrow", "bow"), 6)
        );
    }

    @Test
    void tradeRecoveryProtectionCompletionAndTimingHelpersStayStable() {
        TradeFailureRecovery failureRecovery = new TradeFailureRecovery();
        TradeMerchantProtector merchantProtector = new TradeMerchantProtector();
        TradeCompletionDetector completionDetector = new TradeCompletionDetector();
        TradeTimingOptimizer timingOptimizer = new TradeTimingOptimizer();
        TradeAlertSystem alertSystem = new TradeAlertSystem();

        assertEquals(
            "trade:recovery:action=seek_other_merchant:target=merchant_a",
            failureRecovery.emitCode(failureRecovery.recover(TradeFailureAnalyzer.TradeFailureReason.MERCHANT_GONE, "merchant_a", "bread"))
        );
        assertEquals(
            "trade:merchant_protect:merchant=merchant_a:risk=guard:hostiles=1",
            merchantProtector.emitCode(merchantProtector.assess("merchant_a", 1, true))
        );
        assertTrue(completionDetector.isComplete("emerald_income", 30, 30));
        assertEquals("trade:goal_complete:type=emerald_income:achieved=30", completionDetector.emitCode("emerald_income", 30));
        assertEquals(
            "trade:timing:action=switch_task:eta=240",
            timingOptimizer.emitCode(timingOptimizer.choose(0, 240L, true))
        );
        assertEquals(
            "trade:alert:new_merchant:profession=farmer:pos=4,64,8",
            alertSystem.emitNewMerchantCode("farmer", new BlockPos(4, 64, 8))
        );
    }

    @Test
    void tradeUtilityHelpersStayStable() {
        TradePriceSnapshotCodec priceSnapshotCodec = new TradePriceSnapshotCodec();
        TradeMerchantIdRegistry merchantIdRegistry = new TradeMerchantIdRegistry();
        TradeLogCompressor logCompressor = new TradeLogCompressor();
        TradeAlertThrottle alertThrottle = new TradeAlertThrottle();
        TradeSafetyInspector safetyInspector = new TradeSafetyInspector();
        TradeEmeraldReserveVault reserveVault = new TradeEmeraldReserveVault();
        TradeStatsVisualization statsVisualization = new TradeStatsVisualization();
        TradeSystemHealthCheck systemHealthCheck = new TradeSystemHealthCheck();
        TradeSettings tradeSettings = new TradeSettings();
        TradeFailureReport failureReport = new TradeFailureReport();

        Map<String, TradeTaskController.TradePriceRecord> snapshot = Map.of(
            "bread", new TradeTaskController.TradePriceRecord(BlockPos.ORIGIN, "bread", 4),
            "diamond_sword", new TradeTaskController.TradePriceRecord(BlockPos.ORIGIN, "diamond_sword", 16)
        );
        assertEquals(
            "trade:price_snapshot:items=2:data=bread=4;diamond_sword=16",
            priceSnapshotCodec.emitCode(snapshot)
        );
        assertEquals("trade:merchant_id:value=farmer_2_64_3", merchantIdRegistry.emitCode(merchantIdRegistry.idFor("farmer", new BlockPos(2, 64, 3))));
        assertEquals(
            "trade:log:entries=3:unique_items=2",
            logCompressor.emitCode(logCompressor.compress(List.of(
                new TradeProfitReport.TradeRecord("bread", 1, 3, 10L),
                new TradeProfitReport.TradeRecord("bread", 1, 3, 20L),
                new TradeProfitReport.TradeRecord("emerald", 0, 1, 30L)
            )))
        );
        assertTrue(alertThrottle.shouldEmit("merchant_a", 100L, 40L));
        assertFalse(alertThrottle.shouldEmit("merchant_a", 120L, 40L));
        assertEquals(
            "trade:safety:risk=suspicious:ratio=-0.80:disabled=false",
            safetyInspector.emitCode(safetyInspector.inspect("diamond", 1, "bread", 1, false, new TradeProfitCalculator()))
        );
        assertEquals("trade:reserve:carried=16:reserve=24:remote=0", reserveVault.emitCode(reserveVault.distribute(40)));
        assertEquals(
            "trade:viz:bars=3:profit=8:focus=diamond_sword",
            statsVisualization.emitCode(new TradeStatsCollector.TradeStats(3, 8, "diamond_sword"))
        );
        assertEquals("trade:health:state=degraded:reason=low_reliability", systemHealthCheck.assess(0.2F, 4, 10));
        assertEquals("trade:settings:mode=expand:reserve=true:alerts=true", tradeSettings.emitCode(tradeSettings.current(30, true)));
        assertEquals(
            "trade:failure_report:reason=no_stock:recovery=seek_backup_stock:cost=12.50",
            failureReport.emitCode("no_stock", "seek_backup_stock", 12.5D)
        );
    }

    @Test
    void tradeAdvancedHelpersStayStable() {
        TradeDecisionEngine decisionEngine = new TradeDecisionEngine();
        TradeMerchantRelationship merchantRelationship = new TradeMerchantRelationship();
        TradeVillageEconomySimulator villageEconomySimulator = new TradeVillageEconomySimulator();
        TradeCalendar tradeCalendar = new TradeCalendar();
        TradeValueAssessor tradeValueAssessor = new TradeValueAssessor();
        TradeRoutePlanner tradeRoutePlanner = new TradeRoutePlanner();
        TradeQuestGenerator tradeQuestGenerator = new TradeQuestGenerator();
        TradeLearningShare tradeLearningShare = new TradeLearningShare();
        TradeCompetitionAnalyzer tradeCompetitionAnalyzer = new TradeCompetitionAnalyzer();
        TradeSystemManager tradeSystemManager = new TradeSystemManager();

        assertEquals(
            "trade:decision:action=buy_rare:confidence=0.92",
            decisionEngine.emitCode(decisionEngine.decide(true, true, 20, 0))
        );
        merchantRelationship.record("merchant_a", true);
        merchantRelationship.record("merchant_a", true);
        assertEquals("trade:relationship:merchant=merchant_a:affinity=4", merchantRelationship.emitCode("merchant_a"));
        assertEquals("trade:economy:village=farmer:phase=growth:offers=5", villageEconomySimulator.emitCode("farmer", 20, 5));
        assertEquals("trade:calendar:window=morning:restock_eta=120", tradeCalendar.emitCode(1000L, 120L));
        assertEquals("trade:value:item=diamond_sword:score=8.0", tradeValueAssessor.emitCode("diamond_sword", tradeValueAssessor.assess("diamond_sword", 1, new TradeProfitCalculator())));
        assertEquals("trade:route:stops=2:entry=merchant_a", tradeRoutePlanner.emitCode(List.of("merchant_a", "merchant_b")));
        assertEquals("trade:quest:target=emerald:remaining=12", tradeQuestGenerator.emitCode("emerald", 12));
        assertEquals("trade:learning:item=bread:observations=3", tradeLearningShare.emitCode("bread", 3));
        assertEquals("trade:competition:item=bread:intensity=medium:reliability=0.65", tradeCompetitionAnalyzer.emitCode("bread", 4, 0.65F));
        assertEquals("trade:system:decision=trade_now:health=healthy:merchants=3", tradeSystemManager.emitCode("trade_now", "healthy", 3));
    }

    @Test
    void economyScanBalanceDemandProfitAndBookPriorityHelpersStayStable() {
        TradeOfferScanner scanner = new TradeOfferScanner();
        TradeEmeraldBalanceTracker balanceTracker = new TradeEmeraldBalanceTracker();
        TradeSupplyDemandTracker supplyDemandTracker = new TradeSupplyDemandTracker();
        TradeProfitCalculator profitCalculator = new TradeProfitCalculator();
        TradeEnchantedBookPriority bookPriority = new TradeEnchantedBookPriority();
        ServerWorld world = Mockito.mock(ServerWorld.class);
        VillagerEntity villager = Mockito.mock(VillagerEntity.class);
        net.minecraft.village.VillagerData villagerData = Mockito.mock(net.minecraft.village.VillagerData.class);
        TradeOffer offer = new TradeOffer(new TradedItem(Items.EMERALD, 1), java.util.Optional.empty(), new ItemStack(Items.BREAD, 3), 0, 12, 1, 0.05F);

        Mockito.when(world.getSpawnPos()).thenReturn(BlockPos.ORIGIN);
        Mockito.when(world.getTime()).thenReturn(100L);
        Mockito.when(world.getEntitiesByClass(
            ArgumentMatchers.eq(VillagerEntity.class),
            ArgumentMatchers.any(Box.class),
            ArgumentMatchers.any()
        )).thenReturn(List.of(villager));
        Mockito.when(villager.isAlive()).thenReturn(true);
        Mockito.when(villager.getUuidAsString()).thenReturn("villager-1");
        Mockito.when(villager.getName()).thenReturn(Text.of("villager-1"));
        Mockito.when(villager.getVillagerData()).thenReturn(villagerData);
        Mockito.when(villagerData.getProfession()).thenReturn(net.minecraft.village.VillagerProfession.FARMER);
        Mockito.when(villager.getOffers()).thenReturn(makeOffers(offer));

        balanceTracker.trackBalance(4);
        balanceTracker.trackBalance(12);
        supplyDemandTracker.trackSupply("bread", 12);
        supplyDemandTracker.trackDemand("bread", 7);

        assertEquals("trade:scan:merchant=villager-1:offers=1", scanner.emitCode("villager-1", scanner.scanVillagerOffers("villager-1", world).size()));
        assertEquals("trade:balance:entries=2:latest=12", balanceTracker.emitCode());
        assertEquals("trade:supply_demand:item=bread:supply=12:demand=7", supplyDemandTracker.emitCode("bread"));
        assertEquals(List.of("enchanted_book:0.80", "bread:0.35"), profitCalculator.identifyProfitableTrades(List.of("bread:0.35", "stick:0.10", "enchanted_book:0.80")));
        assertEquals(List.of("mending", "sharpness", "efficiency"), bookPriority.prioritizeEnchantedBooks(List.of("efficiency", "mending", "sharpness")));
    }

    @Test
    void watchlistBulkReputationPriceMemoryAndRelationshipMapHelpersStayStable() {
        TradeRareItemWatchlist watchlist = new TradeRareItemWatchlist();
        TradeBatchOptimizer batchOptimizer = new TradeBatchOptimizer();
        TradeMerchantRelationship relationship = new TradeMerchantRelationship();
        TradeMarketPriceMemory priceMemory = new TradeMarketPriceMemory();

        watchlist.addToWatchlist("mending");
        watchlist.addToWatchlist("elytra");
        relationship.recordReputation("merchant_a", 85);
        relationship.recordReputation("merchant_b", 40);
        priceMemory.recordPrice("bread", 3, 100L);
        priceMemory.recordPrice("bread", 5, 200L);

        assertEquals(List.of("mending", "elytra"), watchlist.checkWatchlist(List.of("bread", "mending", "elytra")));
        assertEquals("trade:bulk_calc:item=bread:quantity=32:total=62:discount=2", batchOptimizer.emitBulkCode(batchOptimizer.calculateBulkTrade("bread", 32, 2)));
        assertEquals("trade:reputation:merchant=merchant_a:value=85", relationship.emitReputationCode("merchant_a"));
        assertEquals(Map.of("merchant_a", "trusted", "merchant_b", "known"), relationship.buildRelationshipMap(List.of("merchant_a", "merchant_b")));
        assertEquals("trade:price_memory:item=bread:avg=4.00:entries=2", priceMemory.emitCode("bread"));
    }

    @Test
    void reserveGoalRouteNegotiationAndProfessionHelpersStayStable() {
        TradeCurrencyManager currencyManager = new TradeCurrencyManager();
        TradeGoalSetter goalSetter = new TradeGoalSetter();
        TradeRoutePlanner routePlanner = new TradeRoutePlanner();
        TradeNegotiationSimulator negotiationSimulator = new TradeNegotiationSimulator();
        TradeProfessionCatalog professionCatalog = new TradeProfessionCatalog();

        assertEquals("trade:reserve_check:current=6:min=10:low=true", currencyManager.checkReserve(6));
        assertEquals(
            "trade:economic_goal:type=emerald:target=64:deadline=24000:priority=1",
            goalSetter.emitEconomicCode(goalSetter.setEconomicGoal("emerald", 64, 24000L))
        );
        List<BlockPos> route = routePlanner.planTradeRoute(List.of(new BlockPos(10, 64, 10), new BlockPos(2, 64, 2)), BlockPos.ORIGIN);
        assertEquals("trade:route_plan:stops=2:first=2,64,2", routePlanner.emitRouteCode(route));
        assertEquals("trade:negotiation:villager=hero:item=mending:price=14", negotiationSimulator.emitCode("hero", "mending", negotiationSimulator.simulateNegotiation("hero", "mending", 20)));
        assertEquals(List.of("farmer", "librarian", "toolsmith"), professionCatalog.rankProfessions(List.of("toolsmith", "librarian", "farmer")));
    }

    @Test
    void restockInventoryEmeraldFarmBreedingLibrarianAndRiskLoopHelpersStayStable() {
        TradeRestockPredictor restockPredictor = new TradeRestockPredictor();
        TradeInventoryTracker inventoryTracker = new TradeInventoryTracker();
        TradeEmeraldPlanner emeraldPlanner = new TradeEmeraldPlanner();
        TradeVillagerBreedingPlanner breedingPlanner = new TradeVillagerBreedingPlanner();
        TradeStrategyLibrarian librarian = new TradeStrategyLibrarian();
        TradeEfficiencyComparator comparator = new TradeEfficiencyComparator();
        TradeHistoryRecorder historyRecorder = new TradeHistoryRecorder();
        TradeProfitLossTracker profitLossTracker = new TradeProfitLossTracker();
        TradeRiskManager riskManager = new TradeRiskManager();
        TradeBulkStrategy bulkStrategy = new TradeBulkStrategy();

        assertEquals(23000L, restockPredictor.predictRestock("merchant_a", 1000L, 2000L));
        assertEquals(
            "trade:inventory_prep:target=bread:quantity=128:slots=2",
            inventoryTracker.emitPrepCode(inventoryTracker.prepareInventory("bread", 128))
        );
        assertEquals(
            "trade:emerald_farm:crop=wheat:batches=2:trade=farmer_trade",
            emeraldPlanner.emitFarmCode(emeraldPlanner.planEmeraldFarming(Map.of("wheat", 48, "carrot", 12), List.of("farmer_trade")))
        );
        assertEquals(
            "trade:villager_breeding:current=3:target=6:needed=3:beds=3",
            breedingPlanner.emitCode(breedingPlanner.planVillagerBreeding(3, 6))
        );
        assertEquals(
            "trade:librarian_hunt:focus=mending:attempts=8:reset=true",
            librarian.emitHuntCode(librarian.huntLibrarian(List.of("mending", "efficiency")))
        );
        assertEquals(
            "trade:compare:item=bread:best=merchant_b:price=3",
            comparator.comparePrices("bread", List.of("merchant_a:5", "merchant_b:3", "merchant_c:4"))
        );
        historyRecorder.logTrade("merchant_a", "bread", 4, 2, 100L);
        assertEquals("trade:history:count=1:profit=2.0", historyRecorder.emitCode());
        profitLossTracker.recordTransaction("sell", 20);
        profitLossTracker.recordTransaction("buy", 8);
        assertEquals("trade:profit_loss:income=20:expense=8:net=12", profitLossTracker.emitCode());
        assertEquals("trade:risk_assess:type=rare_buy:ratio=0.60:level=high", riskManager.assessRisk("rare_buy", 30, 50));
        assertEquals("trade:bulk:steps=2:count=24", bulkStrategy.emitCode(bulkStrategy.planBulkPurchase("bread", 24, 24)));
    }

    @Test
    void alertWorkstationDiscountAndChainHelpersStayStable() {
        TradeAlertSystem alertSystem = new TradeAlertSystem();
        TradeWorkstationAdvisor workstationAdvisor = new TradeWorkstationAdvisor();
        TradeZombieCureBonus zombieCureBonus = new TradeZombieCureBonus();
        TradeHeroDiscountTracker heroDiscountTracker = new TradeHeroDiscountTracker();
        TradeChainPlanner chainPlanner = new TradeChainPlanner();

        assertEquals(
            "trade:alert_rare:item=mending:merchant=merchant_a:channel=trade.alert.rare",
            alertSystem.alertRareTrade("mending", "merchant_a")
        );
        assertEquals(
            "trade:workstation:profession=librarian:pos=11,64,10:radius=48",
            workstationAdvisor.emitCode(workstationAdvisor.adviseWorkstationPlacement("librarian", new BlockPos(10, 64, 10)))
        );
        assertEquals(
            "trade:zombie_cure:merchant=merchant_a:discount=0.50",
            zombieCureBonus.emitCode("merchant_a", zombieCureBonus.calculateCureBonus("merchant_a", true))
        );
        assertEquals(
            "trade:hero_discount:active=true:remaining=12000",
            heroDiscountTracker.emitCode(heroDiscountTracker.trackHeroDiscount(true, 12000L))
        );
        assertEquals(
            "trade:chain:steps=3:first=wheat_buy",
            chainPlanner.emitCode(chainPlanner.planTradeChain(List.of("wheat_buy"), List.of("bread_sell")))
        );
    }

    @Test
    void wanderingExpeditionReservationSkillAndReportHelpersStayStable() {
        TradeWanderingTraderValuer wanderingTraderValuer = new TradeWanderingTraderValuer();
        TradeExpeditionPlanner expeditionPlanner = new TradeExpeditionPlanner();
        TradeReservationSystem reservationSystem = new TradeReservationSystem();
        TradeSkillTracker skillTracker = new TradeSkillTracker();
        TradeEconomicReport economicReport = new TradeEconomicReport();

        assertEquals(
            "trade:wandering_value:valuable=2:best=slime_ball",
            wanderingTraderValuer.emitCode(wanderingTraderValuer.evaluateOffers(List.of("slime_ball", "sea_pickle", "coral_fan")))
        );
        assertEquals(
            "trade:expedition:dest=20,64,0:budget=32:distance=20",
            expeditionPlanner.emitCode(expeditionPlanner.planExpedition(BlockPos.ORIGIN, List.of(new BlockPos(20, 64, 0), new BlockPos(80, 64, 0)), 32))
        );
        assertEquals(
            "trade:resource_reservation:item=wheat:quantity=32:purpose=emerald_farm:expiry=48000",
            reservationSystem.emitResourceCode(reservationSystem.reserveResource("wheat", 32, "emerald_farm"))
        );
        skillTracker.addExperience("sell", 120);
        skillTracker.addExperience("buy", 40);
        assertEquals("trade:skill:xp=160:level=2", skillTracker.emitCode());
        assertEquals(
            "trade:economic_report:balance=48:trades=12:profit_rate=0.35:channel=trade.report.profit",
            economicReport.generateReport(48, 12, 0.35D)
        );
    }

    @Test
    void inflationQueueAutoSellHoldAndOfferCacheHelpersStayStable() {
        TradeInflationSimulator inflationSimulator = new TradeInflationSimulator();
        TradePriorityQueue priorityQueue = new TradePriorityQueue();
        TradeAutoSellDetector autoSellDetector = new TradeAutoSellDetector();
        TradeValueHoldList holdList = new TradeValueHoldList();
        TradeOfferCache offerCache = new TradeOfferCache();

        assertEquals("trade:inflation:rate=0.0020", inflationSimulator.emitCode(inflationSimulator.simulateInflation(1000, 200)));

        priorityQueue.enqueue("emerald_trade", 3);
        priorityQueue.enqueue("mending_trade", 1);
        assertEquals("trade:priority_queue:item=mending_trade:priority=1", priorityQueue.emitCode(priorityQueue.dequeue()));

        assertEquals(
            "trade:auto_sell:candidates=2:first=carrot",
            autoSellDetector.emitCode(autoSellDetector.detectAutoSellCandidates(Map.of("wheat", 160, "carrot", 200, "bread", 16), 128))
        );

        holdList.addToHoldList("diamond", 4);
        assertTrue(holdList.isOnHoldList("diamond"));
        assertEquals("trade:hold:item=diamond:min=4", holdList.emitCode("diamond"));

        offerCache.cacheOffer("merchant_a", "bread", 3, 200L);
        assertEquals("trade:offer_cache:merchant=merchant_a:item=bread:price=3:tick=200", offerCache.emitCode(offerCache.getCachedOffer("merchant_a", "bread")));
    }

    @Test
    void scheduleInterruptSafetyPartnerAndMilestoneHelpersStayStable() {
        TradeVillagerScheduleAwareness scheduleAwareness = new TradeVillagerScheduleAwareness();
        TradeInterruptHandler interruptHandler = new TradeInterruptHandler();
        TradePartnerRanker partnerRanker = new TradePartnerRanker();
        TradeEconomicMilestones milestones = new TradeEconomicMilestones();

        assertEquals("trade:schedule:available=false:time=13000", scheduleAwareness.emitCode(13000L));
        assertEquals(
            "trade:interrupt:type=player_call:trade=bread_trade:action=pause:delay=60",
            interruptHandler.emitCode(interruptHandler.handleInterrupt("player_call", "bread_trade"))
        );
        assertEquals(
            "trade:partner_rank:top=merchant_b:count=3:rank=1",
            partnerRanker.emitCode(partnerRanker.rankPartners(
                List.of("merchant_a", "merchant_b", "merchant_c"),
                Map.of("merchant_a", 20, "merchant_b", 80, "merchant_c", 40)
            ))
        );
        assertTrue(milestones.checkMilestone("first_trade", Map.of("trades", 1)));
        assertEquals("trade:milestone:id=first_trade:completed=true", milestones.emitCode("first_trade", true));
    }

    @Test
    void piglinGoldCrossDimensionAchievementAndDashboardHelpersStayStable() {
        TradePiglinBartering piglinBartering = new TradePiglinBartering();
        TradeGoldEconomy goldEconomy = new TradeGoldEconomy();
        TradeCrossDimensionPlanner crossDimensionPlanner = new TradeCrossDimensionPlanner();
        TradeAchievements achievements = new TradeAchievements();
        TradeEconomyDashboard dashboard = new TradeEconomyDashboard();

        assertEquals("trade:piglin_barter:item=gold_ingot:value=6", piglinBartering.emitCode("gold_ingot", piglinBartering.evaluateBarteringValue("gold_ingot", 2)));

        int goldTotal = goldEconomy.trackGoldReserve(5, 4);
        assertEquals("trade:gold_economy:gold_total=49:emerald_value=5", goldEconomy.emitCode(goldTotal));

        assertEquals(
            "trade:cross_dimension:dimension=the_nether:focus=quartz:count=2",
            crossDimensionPlanner.emitCode(crossDimensionPlanner.planCrossDimensionTrade("the_nether", List.of("quartz", "glowstone")))
        );

        assertTrue(achievements.checkAchievement("trader_100", Map.of("trades", 100)));
        assertEquals("trade:achievement:id=trader_100:unlocked=true", achievements.emitCode("trader_100", true));
        assertEquals(
            "trade:dashboard:balance=64:trades=18:top=mending_book:status=trade.dashboard.ok",
            dashboard.generateDashboard(64, 18, List.of("mending_book", "bread"))
        );
    }

    @Test
    void surplusLogisticsTrendCrashDiversificationJournalForecastNotifierAndIntegratorHelpersStayStable() {
        TradeSurplusIdentifier surplusIdentifier = new TradeSurplusIdentifier();
        TradeLogisticsPlanner logisticsPlanner = new TradeLogisticsPlanner();
        TradePriceTrendAnalyzer trendAnalyzer = new TradePriceTrendAnalyzer();
        TradeMarketCrashResponse crashResponse = new TradeMarketCrashResponse();
        TradeDiversificationPlanner diversificationPlanner = new TradeDiversificationPlanner();
        TradeJournal journal = new TradeJournal();
        TradeEconomyForecaster forecaster = new TradeEconomyForecaster();
        TradeEconomicNotifier notifier = new TradeEconomicNotifier();
        TradeIntegratorTick integratorTick = new TradeIntegratorTick();

        assertEquals(
            "trade:surplus:count=1:first=wheat",
            surplusIdentifier.emitCode(surplusIdentifier.identifySurplus(Map.of("wheat", 100, "bread", 10), Map.of("wheat", 40, "bread", 8)))
        );
        assertEquals(
            "trade:logistics:trips=3:distance=20",
            logisticsPlanner.emitCode(logisticsPlanner.planLogistics(BlockPos.ORIGIN, new BlockPos(20, 0, 0), 130))
        );
        assertEquals("trade:price_trend:item=bread:trend=rising", trendAnalyzer.analyzeTrend("bread", List.of(2, 3, 5)));
        assertEquals("trade:crash_response:drop=0.40:action=buy_dip", crashResponse.respondToMarketCrash(0.4D, 64));
        assertEquals("trade:diversification:item=bread:ratio=0.70:action=rebalance", diversificationPlanner.planDiversification(Map.of("bread", 0.7D, "book", 0.3D)));

        journal.logEntry("scan", "merchant_a", 120L);
        assertEquals(1, journal.getRecentEntries(5).size());

        assertEquals("trade:forecast:days=5:balance=60", forecaster.emitCode(forecaster.forecast(40, 4.0D, 5), 5));
        assertEquals(
            "trade:econ_notify:event=low_balance:value=6:channel=trade.notify.low_balance",
            notifier.generateNotification("low_balance", Map.of("balance", 6, "value", 6))
        );
        assertEquals("trade:integrator:tick=40:active=true:world=no_world", integratorTick.tick(40L, null));
    }

    private static net.minecraft.village.TradeOfferList makeOffers(net.minecraft.village.TradeOffer offer) {
        net.minecraft.village.TradeOfferList list = new net.minecraft.village.TradeOfferList();
        list.add(offer);
        return list;
    }
}
