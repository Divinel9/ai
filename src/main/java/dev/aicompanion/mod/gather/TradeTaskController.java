package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.PersonalityType;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.observation.threat.RaidWarningSystem;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.PiglinEntity;
import net.minecraft.entity.passive.WanderingTraderEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.VillagerProfession;

public final class TradeTaskController {
    static final long STOCK_CACHE_DURATION_TICKS = 1200L;
    static final int MAX_BATCH_TRADES_PER_TICK = 8;
    static final int MERCHANT_MOVE_THRESHOLD_BLOCKS = 5;
    static final int TRADE_OVERHEAD = 1;
    static final long DAY_TICKS = 24000L;
    static final long REPORT_INTERVAL = 24000L;
    static final int WEALTHY_THRESHOLD = 30;
    static final int STABLE_THRESHOLD = 10;
    static final int DEFAULT_GOAL_EMERALDS = 30;
    static final int MIN_TRADE_QUANTITY = 1;
    static final int MAX_TRADE_QUANTITY = 6400;
    static final int MAX_CONTROLLER_ERRORS = 10;
    static final long DEAD_VILLAGER_CACHE_TTL = 6000L;
    static final int MIN_MERCHANT_TRUST_PERCENT = 45;
    static final int TRADE_INTERACT_DELAY_TICKS = 10;
    static final int MAX_TRADES_PER_SESSION = 8;
    static final int RESULT_VERIFY_DELAY_TICKS = 5;
    static final int TRADE_STATE_TIMEOUT_TICKS = 200;
    static final double TRADE_RANGE = 3.0D;
    static final int MAX_REAPPROACH = 3;
    static final int BETWEEN_TRADE_DELAY_TICKS = 30;
    static final double WANDERING_SCAN_RADIUS = 48.0D;
    static final int HISTORY_SEARCH_MAX = 50;
    static final long WANDERING_SCAN_INTERVAL = 200L;
    static final long RESTOCK_CHECK_INTERVAL = 1200L;
    static final double HERO_TRADE_MULTIPLIER = 2.0D;
    static final int TRADE_POI_EXPIRY_DAYS = 14;
    static final int BLACKLIST_FAIL_THRESHOLD = 3;
    static final long BLACKLIST_EXPIRY_TICKS = 168000L;
    static final String NBT_KEY_TRADE = "trade_data";
    static final int TRADE_LOG_MAX = 100;
    static final int PIGLIN_BARTER_WAIT_TICKS = 200;
    static final double PIGLIN_APPROACH_DISTANCE = 4.0D;
    static final double GOOD_DEAL_RATIO = 0.3D;
    static final int JACKPOT_EMERALDS = 10;
    static final long TRADE_STATS_UPDATE_INTERVAL = 2400L;
    static final long HEALTH_CHECK_INTERVAL = 6000L;
    static final int TRADE_TICK_INTERVAL = 10;
    static final int VILLAGE_MEMORY_MAX = 10;
    static final long RESTOCK_WAIT_TICKS = 48000L;
    static final long VILLAGE_VISIT_INTERVAL_TICKS = 72000L;
    static final int MIN_VILLAGES_FOR_COMPARE = 2;
    static final int EMERALD_RESERVE_MIN = 16;
    static final long WEEKLY_REPORT_INTERVAL_TICKS = 168000L;
    static final long VALUE_DB_UPDATE_INTERVAL = 6000L;
    static final long TRADE_REALISM_TICK_INTERVAL = 40L;
    static final long PRODUCTION_CHECK_INTERVAL = 2400L;
    static final double OPPORTUNITY_THRESHOLD = 0.3D;
    static final double MIN_ROI = 0.2D;
    static final int TRADE_AUTO_MIN = 2;
    static final int TRADE_FULL_AUTO = 4;
    static final double GOAL_TRADE_BONUS = 0.3D;
    static final int DEFAULT_SESSION_BUDGET = 32;
    static final int EMERGENCY_RESERVE = 8;
    static final int BATCH_MAX_SIZE = 12;
    static final long MOOD_CHECK_INTERVAL = 600L;
    static final double VILLAGER_WANDER_LIMIT = 16.0D;
    static final double TRADE_LEARN_RATE = 0.1D;
    static final int RECOVERY_DEPTH = 3;
    static final double VILLAGER_PROTECT_RADIUS = 16.0D;
    static final double PROTECT_PRIORITY = 0.85D;
    static final double RAID_DETECT_RANGE = 48.0D;
    static final double RAID_DEFENSE_PRIORITY = 0.95D;
    static final double JOB_SITE_PLACE_RANGE = 3.0D;
    static final int LEVELUP_INVESTMENT_MAX = 20;
    static final double LEVELUP_ROI_THRESHOLD = 0.3D;
    static final int VILLAGER_XP_APPRENTICE = 10;
    static final int VILLAGER_XP_JOURNEYMAN = 70;
    static final int VILLAGER_XP_EXPERT = 150;
    static final int VILLAGER_XP_MASTER = 250;
    static final double VILLAGER_SEARCH_RANGE = 32.0D;
    static final double BLOCKS_PER_SECOND = 4.3D;
    static final long TRAVEL_REPORT_INTERVAL = 600L;
    static final double TRADE_TRAVEL_HOSTILE_RANGE = 16.0D;
    static final double TRADE_TRAVEL_CAUTION_SPEED = 0.90D;
    static final double TRADE_TRAVEL_DANGER_SPEED = 0.78D;

    record TradePriceRecord(BlockPos merchantPos, String itemId, int cost) {}
    record MarketTradeOffer(String item, int buyPrice, int sellPrice, String merchantId) {}
    record TradePlan(MarketTradeOffer buy, MarketTradeOffer sell, int profit) {}
    record LedgerEntry(int amount, String description, long tick, boolean income) {}
    record SavedTradeState(UUID merchantUuid, String action, String target, TradeActionState state, int offerIndex, int sessionCount, long interruptedAtTick) {}

    enum TradeActionState {
        IDLE,
        SCANNING,
        APPROACHING,
        INTERACTING,
        TRADING,
        VERIFYING,
        DONE
    }

    private final Map<String, TradePriceRecord> bestPriceByItem = new HashMap<>();
    private final Map<String, List<MarketAnalyzer.PricePoint>> priceHistoryByItem = new HashMap<>();
    private final Map<String, Long> merchantStockExpiry = new HashMap<>();
    private final Map<String, Integer> requestCounts = new HashMap<>();
    private final Map<String, Integer> supplyCandidates = new HashMap<>();
    private final Map<String, Integer> demandRequests = new HashMap<>();
    private final Map<UUID, Long> unavailableMerchantCache = new HashMap<>();
    private final Map<String, Integer> merchantConsecutiveFailures = new HashMap<>();
    private final Map<String, Long> merchantBlacklistExpiry = new HashMap<>();
    private final Map<String, Integer> merchantSuccessfulTrades = new HashMap<>();
    private final Map<String, Integer> merchantAttemptedTrades = new HashMap<>();
    private final Map<String, Integer> professionTradeCounts = new HashMap<>();
    private final Map<String, BlockPos> villageCentersById = new LinkedHashMap<>();
    private final Map<String, Integer> villageSizeById = new HashMap<>();
    private final Map<String, Long> villageLastVisitTick = new HashMap<>();
    private final Map<String, Long> villageNextVisitTick = new HashMap<>();
    private final Map<String, Map<String, Integer>> villagePriceByItem = new HashMap<>();
    private final Map<String, Double> itemValueByItem = new HashMap<>();
    private final Set<BlockPos> knownMerchantPositions = new java.util.HashSet<>();
    private final List<LedgerEntry> ledgerEntries = new ArrayList<>();
    private final ArrayDeque<String> recentTradeEvents = new ArrayDeque<>();
    private final MarketAnalyzer marketAnalyzer = new MarketAnalyzer();
    private final TradeSubsystemIntegrator tradeSubIntegrator = new TradeSubsystemIntegrator();
    private final InventoryController inventoryController = new InventoryController();
    private final TradeAutomationLoop tradeAutomationLoop = new TradeAutomationLoop();
    private final TradeRiskManager tradeRiskManager = new TradeRiskManager();
    private final TradeStrategySelector tradeStrategySelector = new TradeStrategySelector();
    private final TradeInsurance tradeInsurance = new TradeInsurance();
    private final TradeAlertSystem tradeAlertSystem = new TradeAlertSystem();
    private final TradeProfitReport tradeProfitReport = new TradeProfitReport();
    private final ProductionTradePipeline productionTradePipeline = new ProductionTradePipeline();
    private final TradeProfitCalculator tradeProfitCalculator = new TradeProfitCalculator();
    private final InvestmentPortfolio investmentPortfolio = new InvestmentPortfolio();
    private final EconomyReportGenerator economyReportGenerator = new EconomyReportGenerator();
    private final TradeHistoryRecorder tradeHistoryRecorder = new TradeHistoryRecorder();
    private final TradeEfficiencyEvaluator tradeEfficiencyEvaluator = new TradeEfficiencyEvaluator();
    private final TradeGoalSetter tradeGoalSetter = createTradeGoalSetter();
    private final TradeInventoryTracker tradeInventoryTracker = new TradeInventoryTracker();
    private final TradeBatchOptimizer tradeBatchOptimizer = new TradeBatchOptimizer();
    private final TradeFailureAnalyzer tradeFailureAnalyzer = new TradeFailureAnalyzer();
    private final TradeCooldownTracker tradeCooldownTracker = new TradeCooldownTracker();
    private final TradeEmeraldPlanner tradeEmeraldPlanner = new TradeEmeraldPlanner();
    private final TradeItemPrioritizer tradeItemPrioritizer = new TradeItemPrioritizer();
    private final TradeOfferScanner tradeOfferScanner = new TradeOfferScanner();
    private final TradeInventoryOptimizer tradeInventoryOptimizer = new TradeInventoryOptimizer();
    private final TradeSpecialOfferDetector tradeSpecialOfferDetector = new TradeSpecialOfferDetector();
    private final TradeStatsCollector tradeStatsCollector = new TradeStatsCollector();
    private final TradeGoalManager tradeGoalManager = new TradeGoalManager();
    private final TradeReliabilityTracker tradeReliabilityTracker = new TradeReliabilityTracker();
    private final TradeNetworkManager tradeNetworkManager = new TradeNetworkManager();
    private final TradeSurplusIdentifier tradeSurplusIdentifier = new TradeSurplusIdentifier();
    private final TradeRareItemWatchlist tradeRareItemWatchlist = createRareItemWatchlist();
    private final TradeEnchantedBookPriority tradeEnchantedBookPriority = new TradeEnchantedBookPriority();
    private final TradeProfitLossTracker tradeProfitLossTracker = new TradeProfitLossTracker();
    private final TradeEconomicReport tradeEconomicReport = new TradeEconomicReport();
    private final TradeSkillTracker tradeSkillTracker = new TradeSkillTracker();
    private final TradeWorkstationAdvisor tradeWorkstationAdvisor = new TradeWorkstationAdvisor();
    private final TradeZombieCureBonus tradeZombieCureBonus = new TradeZombieCureBonus();
    private final TradeHeroDiscountTracker tradeHeroDiscountTracker = new TradeHeroDiscountTracker();
    private final TradePiglinBartering tradePiglinBartering = new TradePiglinBartering();
    private final TradeWanderingTraderDetector tradeWanderingTraderDetector = new TradeWanderingTraderDetector();
    private final TradeWanderingTraderValuer tradeWanderingTraderValuer = new TradeWanderingTraderValuer();
    private final TradeChainPlanner tradeChainPlanner = new TradeChainPlanner();
    private final TradeIntegratorTick tradeIntegratorTick = new TradeIntegratorTick();
    private final TradeProfessionCatalog tradeProfessionCatalog = new TradeProfessionCatalog();
    private final TradeMerchantLevelTracker tradeMerchantLevelTracker = new TradeMerchantLevelTracker();
    private final TradeReservationSystem tradeReservationSystem = new TradeReservationSystem();
    private final TradeEmeraldSavings tradeEmeraldSavings = new TradeEmeraldSavings();
    private final TradeLocationRegistry tradeLocationRegistry = new TradeLocationRegistry();
    private final TradeRestockPredictor tradeRestockPredictor = new TradeRestockPredictor();
    private final TradeEfficiencyComparator tradeEfficiencyComparator = new TradeEfficiencyComparator();
    private final TradeBulkStrategy tradeBulkStrategy = new TradeBulkStrategy();
    private final TradeJournal tradeJournal = new TradeJournal();
    private final TradeCurrencyManager tradeCurrencyManager = new TradeCurrencyManager();
    private final TradeStrategyFarmer tradeStrategyFarmer = new TradeStrategyFarmer();
    private final TradeStrategyLibrarian tradeStrategyLibrarian = new TradeStrategyLibrarian();
    private final TradeStrategyToolsmith tradeStrategyToolsmith = new TradeStrategyToolsmith();
    private final TradeStrategyWeaponsmith tradeStrategyWeaponsmith = new TradeStrategyWeaponsmith();
    private final TradeStrategyArmorer tradeStrategyArmorer = new TradeStrategyArmorer();
    private final TradeStrategyCleric tradeStrategyCleric = new TradeStrategyCleric();
    private final TradeStrategyButcher tradeStrategyButcher = new TradeStrategyButcher();
    private final TradeStrategyLeatherworker tradeStrategyLeatherworker = new TradeStrategyLeatherworker();
    private final TradeStrategyShepherd tradeStrategyShepherd = new TradeStrategyShepherd();
    private final TradeStrategyFletcher tradeStrategyFletcher = new TradeStrategyFletcher();
    private final TradeFailureRecovery tradeFailureRecovery = new TradeFailureRecovery();
    private final TradeMerchantProtector tradeMerchantProtector = new TradeMerchantProtector();
    private final TradeCompletionDetector tradeCompletionDetector = new TradeCompletionDetector();
    private final TradeTimingOptimizer tradeTimingOptimizer = new TradeTimingOptimizer();
    private final TradePriceSnapshotCodec tradePriceSnapshotCodec = new TradePriceSnapshotCodec();
    private final TradeMerchantIdRegistry tradeMerchantIdRegistry = new TradeMerchantIdRegistry();
    private final TradeLogCompressor tradeLogCompressor = new TradeLogCompressor();
    private final TradeAlertThrottle tradeAlertThrottle = new TradeAlertThrottle();
    private final TradeSafetyInspector tradeSafetyInspector = new TradeSafetyInspector();
    private final TradeEmeraldReserveVault tradeEmeraldReserveVault = new TradeEmeraldReserveVault();
    private final TradeStatsVisualization tradeStatsVisualization = new TradeStatsVisualization();
    private final TradeSystemHealthCheck tradeSystemHealthCheck = new TradeSystemHealthCheck();
    private final TradeSettings tradeSettings = new TradeSettings();
    private final TradeFailureReport tradeFailureReport = new TradeFailureReport();
    private final TradeDecisionEngine tradeDecisionEngine = new TradeDecisionEngine();
    private final TradeMerchantRelationship tradeMerchantRelationship = new TradeMerchantRelationship();
    private final TradeVillageEconomySimulator tradeVillageEconomySimulator = new TradeVillageEconomySimulator();
    private final TradeCalendar tradeCalendar = new TradeCalendar();
    private final TradeValueAssessor tradeValueAssessor = new TradeValueAssessor();
    private final TradeRoutePlanner tradeRoutePlanner = new TradeRoutePlanner();
    private final TradeQuestGenerator tradeQuestGenerator = new TradeQuestGenerator();
    private final TradeLearningShare tradeLearningShare = new TradeLearningShare();
    private final TradeCompetitionAnalyzer tradeCompetitionAnalyzer = new TradeCompetitionAnalyzer();
    private final TradeSystemManager tradeSystemManager = new TradeSystemManager();
    private final TradeMarketPriceMemory tradeMarketPriceMemory = new TradeMarketPriceMemory();
    private final TradePriceTrendAnalyzer tradePriceTrendAnalyzer = new TradePriceTrendAnalyzer();
    private final RaidWarningSystem raidWarningSystem = new RaidWarningSystem();
    private final List<TradeProfitReport.TradeRecord> tradeRecords = new ArrayList<>();
    private final Map<String, BlockPos> lastMerchantPosById = new HashMap<>();
    private int netEmeralds;
    private int totalTrades;
    private long lastReportTick = Long.MIN_VALUE;
    private String activeGoalItem = "enchanted_book";
    private int activeGoalEmeralds = DEFAULT_GOAL_EMERALDS;
    private TradeAutomationLoop.TradeLoop activeLoop;
    private TradeActionState tradeActionState = TradeActionState.IDLE;
    private UUID activeTradeMerchantUuid;
    private List<TradeOffer> activeTradeOffers = List.of();
    private int activeTradeOfferIndex;
    private TradeOffer pendingTradeVerificationOffer;
    private int pendingTradePreviousCount;
    private int activeTradeSessionCount;
    private int activeTradeSessionEmeraldStart;
    private int activeTradeReapproachCount;
    private long tradeStateStartTick = Long.MIN_VALUE;
    private long nextTradeActionTick;
    private long lastWanderingTraderScanTick = Long.MIN_VALUE;
    private String activeTradeSummary = "";
    private UUID activePiglinUuid;
    private long piglinBarterWaitUntil = Long.MIN_VALUE;
    private int piglinBarterRepeatCount;
    private int piglinBarterOutputCount;
    private FarmingTaskController farmingTaskController;
    private AnimalTaskController animalTaskController;
    private UtilityTaskController utilityTaskController;
    private int tradeFailureCount;
    private double lastTickRuntimeMs;
    private long lastSuccessfulTradeTick = Long.MIN_VALUE;
    private long lastStatsUpdateTick = Long.MIN_VALUE;
    private long lastHealthCheckTick = Long.MIN_VALUE;
    private long lastWeeklyTradeReportTick = Long.MIN_VALUE;
    private long lastValueDbUpdateTick = Long.MIN_VALUE;
    private long lastTradeRealismTick = Long.MIN_VALUE;
    private Map<String, Object> cachedTradeStats = Map.of();
    private String lastTradeEvent = "";
    private String lastTradeEmotion = "trade:emotion=calm";
    private String lastTradeContext = "";
    private String scheduledVillageVisit = "";
    private long lastProductionCheckTick = Long.MIN_VALUE;
    private long lastMoodCheckTick = Long.MIN_VALUE;
    private int tradeAutomationLevel = TRADE_FULL_AUTO;
    private int sessionBudget = DEFAULT_SESSION_BUDGET;
    private PersonalityType activeTradePersonality = PersonalityType.CURIOUS;
    private String lastAutoProduceStatus = "";
    private String lastTradeRecoveryStatus = "";
    private String lastTradeAlternativeStatus = "";
    private String lastTradeBudgetStatus = "";
    private String lastTradeDefenseStatus = "";
    private String lastTradeProfessionStatus = "";
    private String lastTradeLevelInvestmentStatus = "";
    private String lastTradePersonalityStatus = "";
    private final Map<String, String> villagerMoodByMerchant = new HashMap<>();
    private int pendingTradeBatchCount = 1;
    private int pendingTradeMerchantExperienceBefore;
    private int pendingTradeMerchantExperienceAfter;
    private int pendingTradeMerchantLevelBefore = 1;
    private int pendingTradeMerchantUsesBefore;
    private String pendingTradeMerchantKey = "";
    private SavedTradeState savedTradeState;
    private long lastTravelReportTick = Long.MIN_VALUE;

    private static TradeGoalSetter createTradeGoalSetter() {
        TradeGoalSetter goalSetter = new TradeGoalSetter();
        goalSetter.setGoal(new TradeGoalSetter.TradeGoal("emerald_income", "emerald", DEFAULT_GOAL_EMERALDS, 0));
        return goalSetter;
    }

    private static TradeRareItemWatchlist createRareItemWatchlist() {
        TradeRareItemWatchlist watchlist = new TradeRareItemWatchlist();
        watchlist.addDefaults();
        return watchlist;
    }

    public void setFarmingTaskController(FarmingTaskController farmingTaskController) {
        this.farmingTaskController = farmingTaskController;
    }

    public void setAnimalTaskController(AnimalTaskController animalTaskController) {
        this.animalTaskController = animalTaskController;
    }

    public void setUtilityTaskController(UtilityTaskController utilityTaskController) {
        this.utilityTaskController = utilityTaskController;
    }

    public void tick(CompanionEntity companion) {
        long startedAt = System.nanoTime();
        try {
            if (companion == null || companion.getWorld() == null || companion.getBehaviorSettings() == null) {
                return;
            }
            long currentTick = Math.max(0L, companion.getWorld().getTime());
            try {
                this.tradeSubIntegrator.tick(companion, currentTick);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[TradeTaskController] Swallowed exception", e);
            }
            if (this.tradeFailureCount >= MAX_CONTROLLER_ERRORS) {
                return;
            }
            tickInternal(companion);
            if (this.tradeFailureCount > 0) {
                this.tradeFailureCount--;
            }
        } catch (Exception exception) {
            this.tradeFailureCount++;
            companion.getBehaviorSettings().setLastWorkCycleSummary("trade:tick:error");
            AiCompanionMod.LOGGER.warn("Trade tick failure count={}", this.tradeFailureCount, exception);
        } finally {
            this.lastTickRuntimeMs = Math.max(0.0D, (double) (System.nanoTime() - startedAt) / 1_000_000.0D);
        }
    }

    private void tickInternal(CompanionEntity companion) {
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.TRADE_ASSIST) {
            return;
        }
        long currentTick = Math.max(0L, companion.getWorld().getTime());
        if (handlePlayerCommandInterrupt(companion, currentTick)) {
            return;
        }
        syncTradeStrategyContext(companion);
        if (this.lastHealthCheckTick == Long.MIN_VALUE || currentTick - this.lastHealthCheckTick >= HEALTH_CHECK_INTERVAL) {
            this.lastHealthCheckTick = currentTick;
            String healthCheckStatus = performTradeHealthCheck(companion);
            if (!healthCheckStatus.isBlank()) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(healthCheckStatus);
            }
        }
        if (this.lastStatsUpdateTick == Long.MIN_VALUE || currentTick - this.lastStatsUpdateTick >= TRADE_STATS_UPDATE_INTERVAL) {
            this.lastStatsUpdateTick = currentTick;
            refreshTradeStats(currentTick);
        }
        if (this.lastTradeRealismTick == Long.MIN_VALUE || currentTick - this.lastTradeRealismTick >= TRADE_REALISM_TICK_INTERVAL) {
            this.lastTradeRealismTick = currentTick;
            String realismStatus = tickTradeRealism(companion, currentTick);
            if (!realismStatus.isBlank() && companion.getBehaviorSettings().getRequestedTradeAction().isBlank()) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(realismStatus);
            }
        }

        String requestedAction = companion.getBehaviorSettings().getRequestedTradeAction();
        if ("piglin_barter".equals(requestedAction)) {
            if (executePiglinBarter(companion)) {
                return;
            }
            clear(companion);
            return;
        }

        if (!"open_trade".equals(requestedAction)) {
            resetTradeSession();
            clear(companion);
            return;
        }

        if (tickTrade(companion)) {
            return;
        }

        String requestedTarget = companion.getBehaviorSettings().getRequestedTradeTarget();
        if (isUuidTarget(requestedTarget) && !hasAvailableMerchant(companion, requestedTarget)) {
            fail(companion, "trade:merchant_uuid_invalid", "trade:merchant_invalid");
            clear(companion);
            return;
        }

        MerchantEntity merchant = findRequestedMerchant(companion, requestedTarget);
        if (merchant == null) {
            if (travelToKnownVillage(companion, "open_trade")) {
                return;
            }
            String professionBootstrapStatus = bootstrapVillageTrade(companion);
            if (!professionBootstrapStatus.isBlank()) {
                this.lastTradeContext = buildTradeContextSummary(professionBootstrapStatus);
                companion.getBehaviorSettings().setLastWorkCycleSummary(professionBootstrapStatus);
                return;
            }
            String recoveryStatus = this.tradeFailureRecovery.emitCode(
                this.tradeFailureRecovery.recover(
                    TradeFailureAnalyzer.TradeFailureReason.MERCHANT_GONE,
                    requestedTarget,
                    requestedTarget
                )
            );
            String failureReportStatus = this.tradeFailureReport.emitCode(
                "merchant_gone",
                recoveryStatus,
                calculateFailureCost(80, 2)
            );
            fail(
                companion,
                this.tradeFailureAnalyzer.emitCode(TradeFailureAnalyzer.TradeFailureReason.MERCHANT_GONE, "unknown", companion.getBehaviorSettings().getRequestedTradeTarget()),
                failureReportStatus
            );
            companion.getMemorySystem().setActionCooldown("trade_open", companion.getWorld().getTime() + 200L);
            clear(companion);
            return;
        }

        String villageGuardStatus = guardTradeVillage(companion, merchant);
        if (!villageGuardStatus.isBlank()) {
            this.lastTradeContext = buildTradeContextSummary(villageGuardStatus);
            companion.getBehaviorSettings().setLastWorkCycleSummary(villageGuardStatus);
            return;
        }

        if (companion.squaredDistanceTo(merchant) > 9.0D) {
            if (!startTradeTravel(companion, merchant, "open_trade", 1.0D)) {
                fail(companion, "trade:travel:open_trade:blocked", "travel_blocked");
                clear(companion);
            }
            return;
        }

        String merchantType = merchantLabel(merchant);
        String merchantKey = merchantCacheKey(merchant.getBlockPos());
        this.tradeLocationRegistry.registerVillager(
            merchantKey,
            merchant.getBlockPos(),
            merchantType,
            merchant instanceof VillagerEntity villager ? villager.getVillagerData().getLevel() : 1,
            companion.getWorld().getTime()
        );
        saveVillageLocation(merchant.getBlockPos(), countNearbyVillagers(companion, merchant.getBlockPos()), companion.getWorld().getTime());
        String movedStatus = updateMerchantLocation(companion, merchantKey, merchantType, merchant.getBlockPos());
        String merchantId = this.tradeMerchantIdRegistry.idFor(merchantType, merchant.getBlockPos());
        String merchantIdStatus = this.tradeMerchantIdRegistry.emitCode(merchantId);
        this.tradeLocationRegistry.registerTradePost(merchant.getBlockPos(), merchantType);
        String tradePostStatus = this.tradeLocationRegistry.emitCode(merchantType);
        String professionStatus = this.tradeProfessionCatalog.emitCode(merchantType);
        String professionStrategyStatus = this.tradeStrategySelector.strategyStatusCode(
            this.tradeStrategySelector.selectByProfession(merchantType, getBalance(this.ledgerEntries))
        );
        String levelStatus = currentMerchantLevelStatus(merchant, merchantKey);
        String discoveryStatus = newMerchantStatusCode(merchantType, merchant.getOffers().size());
        String discoveryAlertStatus = this.tradeAlertSystem.emitNewMerchantCode(merchantType, merchant.getBlockPos());
        int hostileCount = companion.getWorld()
            .getEntitiesByClass(HostileEntity.class, merchant.getBoundingBox().expand(6.0D), HostileEntity::isAlive)
            .size();
        String protectionStatus = this.tradeMerchantProtector.emitCode(
            this.tradeMerchantProtector.assess(merchantKey, hostileCount, merchant instanceof VillagerEntity)
        );
        int cooldownRemaining = this.tradeCooldownTracker.getCooldownRemaining(merchantKey, companion.getWorld().getTime());
        long restockEta = this.tradeRestockPredictor.predictRestock(merchantKey, companion.getWorld().getTime());
        if (cooldownRemaining > 0) {
            this.tradeReservationSystem.reserve(merchantKey, companion.getBehaviorSettings().getRequestedTradeTarget(), 1);
            this.tradeRestockPredictor.record(merchantKey, companion.getWorld().getTime());
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                this.tradeTimingOptimizer.emitCode(this.tradeTimingOptimizer.choose(cooldownRemaining, restockEta, true))
            );
            clear(companion);
            return;
        }

        List<TradeOffer> offers = this.tradeOfferScanner.scanOffers(merchantKey, merchant.getOffers().stream().limit(6).toList());
        if (!verifyMerchantOffersVisible(offers.size())) {
            recordMerchantAttempt(merchantKey, false);
            String recoveryStatus = this.tradeFailureRecovery.emitCode(
                this.tradeFailureRecovery.recover(TradeFailureAnalyzer.TradeFailureReason.NO_STOCK, merchantKey, "offer")
            );
            String failureReportStatus = this.tradeFailureReport.emitCode(
                "no_stock",
                recoveryStatus,
                calculateFailureCost(20, 1)
            );
            fail(
                companion,
                this.tradeFailureAnalyzer.emitCode(TradeFailureAnalyzer.TradeFailureReason.NO_STOCK, merchantKey, "offer"),
                failureReportStatus,
                merchant.getBlockPos()
            );
            this.tradeCooldownTracker.markCooldown(merchantKey, companion.getWorld().getTime());
            companion.getMemorySystem().setActionCooldown("trade_open", companion.getWorld().getTime() + 120L);
            clear(companion);
            return;
        }

        List<TradeOffer> batchOffers = this.tradeBatchOptimizer.optimizeBatch(offers, Math.max(1, getBalance(this.ledgerEntries) + DEFAULT_GOAL_EMERALDS));
        TradeOffer bestOffer = batchOffers.stream().findFirst().orElseGet(() -> offers.stream().max(Comparator.comparingDouble(this::tradeScore)).orElse(null));
        TradeAlertSystem.TradeAlert priceAlert = null;
        boolean newMerchant = isNewMerchant(merchant.getBlockPos(), this.knownMerchantPositions);
        this.knownMerchantPositions.add(merchant.getBlockPos().toImmutable());
        this.tradeReliabilityTracker.record(merchantKey, bestOffer != null);
        this.tradeMerchantRelationship.record(merchantKey, bestOffer != null);
        if (offers.stream().anyMatch(TradeOffer::isDisabled)) {
            String itemId = offers.stream()
                .filter(TradeOffer::isDisabled)
                .findFirst()
                .map(offer -> Registries.ITEM.getId(offer.getSellItem().getItem()).getPath())
                .orElse("offer");
            this.merchantStockExpiry.put(merchantKey, companion.getWorld().getTime() + STOCK_CACHE_DURATION_TICKS);
            this.tradeInventoryTracker.record(merchantKey, itemId, false);
            companion.getBehaviorSettings().setLastWorkCycleSummary(this.tradeInventoryTracker.emitCode(merchantKey, itemId));
        }
        String scanStatus = this.tradeOfferScanner.emitCode(merchantKey, offers.size());
        if (bestOffer != null) {
            recordMerchantAttempt(merchantKey, true);
            String itemId = Registries.ITEM.getId(bestOffer.getSellItem().getItem()).getPath();
            String inputItemId = Registries.ITEM.getId(bestOffer.getOriginalFirstBuyItem().getItem()).getPath();
            Integer previousPrice = Optional.ofNullable(this.bestPriceByItem.get(itemId)).map(TradePriceRecord::cost).orElse(null);
            this.tradeInventoryTracker.record(merchantKey, itemId, !bestOffer.isDisabled());
            recordTradePrice(itemId, merchant.getBlockPos(), bestOffer.getOriginalFirstBuyItem().getCount());
            recordPrice(merchantKey, itemId, bestOffer.getOriginalFirstBuyItem().getCount());
            this.tradeJournal.logTrade(merchantKey, itemId, bestOffer.getOriginalFirstBuyItem().getCount(), true);
            this.requestCounts.putAll(incrementRequestCount(this.requestCounts, itemId));
            this.totalTrades++;
            int emeraldDelta = bestOffer.getSellItem().getCount() - bestOffer.getOriginalFirstBuyItem().getCount();
            this.netEmeralds = updateNetEmeralds(this.netEmeralds, emeraldDelta);
            this.tradeRecords.add(new TradeProfitReport.TradeRecord(
                itemId,
                bestOffer.getOriginalFirstBuyItem().getCount(),
                bestOffer.getSellItem().getCount(),
                companion.getWorld().getTime()
            ));
            this.tradeHistoryRecorder.record(new TradeHistoryRecorder.TradeRecord(
                merchantKey,
                inputItemId,
                bestOffer.getOriginalFirstBuyItem().getCount(),
                itemId,
                bestOffer.getSellItem().getCount(),
                companion.getWorld().getTime()
            ));
            this.tradeGoalSetter.updateProgress(itemId, "emerald".equals(itemId) ? bestOffer.getSellItem().getCount() : Math.max(0, emeraldDelta));
            if (emeraldDelta >= 0) {
                recordIncome(emeraldDelta, itemId, companion.getWorld().getTime());
                this.tradeProfitLossTracker.recordTransaction("sell", emeraldDelta);
            } else {
                recordExpense(Math.abs(emeraldDelta), itemId, companion.getWorld().getTime());
                this.tradeProfitLossTracker.recordTransaction("buy", Math.abs(emeraldDelta));
            }
            this.activeLoop = updateTradeLoop(this.activeLoop, itemId, merchantKey);
            this.tradeCooldownTracker.markCooldown(merchantKey, companion.getWorld().getTime());
            if (previousPrice != null) {
                List<TradeAlertSystem.TradeAlert> alerts = this.tradeAlertSystem.checkAlerts(
                    Map.of(itemId, bestOffer.getOriginalFirstBuyItem().getCount()),
                    Map.of(itemId, previousPrice)
                );
                if (!alerts.isEmpty()) {
                    priceAlert = alerts.getFirst();
                }
            }
        } else {
            recordMerchantAttempt(merchantKey, false);
        }

        String summary = offerScanSummary(offers.stream()
            .map(offer -> Registries.ITEM.getId(offer.getSellItem().getItem()).getPath())
            .distinct()
            .toList());
        int balance = getBalance(this.ledgerEntries);
        int dailyIncome = getDailyIncome(this.ledgerEntries, companion.getWorld().getTime());
        TradeEmeraldPlanner.EmeraldPlan emeraldPlan = this.tradeEmeraldPlanner.plan(balance, balance + dailyIncome, true);
        List<String> purchasePriority = this.tradeItemPrioritizer.getPurchasePriority(this.requestCounts);
        String priorityStatus = purchasePriority.isEmpty() ? "" : this.tradeItemPrioritizer.emitCode(purchasePriority.getFirst(), 1);
        Map<String, Integer> tradeInventory = currentTradeInventory(offers);
        TradeInventoryOptimizer.InventoryPlan inventoryPlan = this.tradeInventoryOptimizer.plan(tradeInventory, TRADE_JUNK_ITEMS);
        String inventoryStatus = inventoryPlan.needsCleanup() ? this.tradeInventoryOptimizer.emitCode(inventoryPlan) : "";
        String reliabilityStatus = this.tradeReliabilityTracker.emitCode(merchantKey);
        List<TradeTaskController.MarketTradeOffer> marketOffers = marketOffersFor(merchantKey, offers);
        String networkStatus = this.tradeNetworkManager.findArbitrage(marketOffers)
            .map(this.tradeNetworkManager::emitCode)
            .orElse("");
        List<String> offerItems = offers.stream()
            .map(offer -> Registries.ITEM.getId(offer.getSellItem().getItem()).getPath())
            .distinct()
            .toList();
        List<String> watchlistMatches = this.tradeRareItemWatchlist.checkWatchlist(offerItems);
        String watchlistStatus = this.tradeRareItemWatchlist.emitCode(watchlistMatches.size());
        Map<String, Integer> inventoryNeeds = tradeNeeds(purchasePriority);
        List<String> surplusItems = this.tradeSurplusIdentifier.identifySurplus(tradeInventory, inventoryNeeds);
        String surplusStatus = this.tradeSurplusIdentifier.emitCode(surplusItems);
        String chainStatus = this.tradeChainPlanner.emitCode(this.tradeChainPlanner.planTradeChain(currentProducts(), offerItems));
        String profStrategyStatus = currentProfessionStrategyStatus(merchantType, offerItems, balance);
        String savingsStatus = this.tradeEmeraldSavings.emitCode(balance);
        String restockStatus = this.tradeRestockPredictor.emitCode(merchantKey, companion.getWorld().getTime());
        String reservationStatus = this.tradeReservationSystem.emitCode(merchantKey);
        String timingStatus = this.tradeTimingOptimizer.emitCode(this.tradeTimingOptimizer.choose(cooldownRemaining, restockEta, !currentProducts().isEmpty()));
        String priceSnapshotStatus = this.tradePriceSnapshotCodec.emitCode(this.bestPriceByItem);
        String compressedLogStatus = this.tradeLogCompressor.emitCode(this.tradeLogCompressor.compress(this.tradeRecords));
        String healthStatus = this.tradeSystemHealthCheck.assess(this.tradeReliabilityTracker.getReliability(merchantKey), offers.size(), balance);
        String relationshipStatus = this.tradeMerchantRelationship.emitCode(merchantKey);
        String relationshipReputationStatus = this.tradeMerchantRelationship.emitReputationCode(merchantKey);
        int merchantTrustPercent = merchantTrustPercent(merchantKey);
        String trustStatus = merchantTrustStatus(merchantKey);
        String economySimStatus = this.tradeVillageEconomySimulator.emitCode(merchantType, balance, offers.size());
        String calendarStatus = this.tradeCalendar.emitCode(companion.getWorld().getTime(), restockEta);
        String villageVisitStatus = scheduleVillageVisit(companion.getWorld().getTime());
        String reserveStatus = manageEmeraldReserve(this.inventoryController.countExactTarget("emerald"));
        String weeklyTradeReportStatus = generateTradeReport(companion.getWorld().getTime());
        String seasonalTradeStatus = adjustSeasonalStrategy(companion.getWorld().getTime() / DAY_TICKS);
        String automationLevelStatus = "trade:automation:level=" + this.tradeAutomationLevel;
        String personalityTradeStatus = "trade:personality:type=" + (this.activeTradePersonality == null ? "curious" : this.activeTradePersonality.name().toLowerCase(Locale.ROOT));
        String integratorStatus = this.tradeIntegratorTick.tick(
            companion.getWorld().getTime(),
            companion.getWorld() instanceof net.minecraft.server.world.ServerWorld serverWorld ? serverWorld : null
        );
        String loopStatus = this.activeLoop != null ? this.tradeAutomationLoop.loopStatusCode(this.activeLoop) : "";
        String economicSummary = newMerchant
            ? discoveryStatus
            : activeTradeGoalStatus(this.activeGoalItem, this.activeGoalEmeralds, balance);
        Optional<String> report = generateReport(this.lastReportTick, balance, dailyIncome, this.totalTrades, companion.getWorld().getTime());
        if (report.isPresent()) {
            this.lastReportTick = companion.getWorld().getTime();
            economicSummary = report.get();
        } else if (priceAlert != null) {
            economicSummary = this.tradeAlertSystem.emitAlertCode(priceAlert);
        } else if (bestOffer != null) {
            String itemId = Registries.ITEM.getId(bestOffer.getSellItem().getItem()).getPath();
            String inputItemId = Registries.ITEM.getId(bestOffer.getOriginalFirstBuyItem().getItem()).getPath();
            String opportunityStatus = detectTradeOpportunity(bestOffer, itemId, !watchlistMatches.isEmpty());
            String budgetStatus = "trade:budget:remaining=" + availableTradeBudget() + ":session=" + this.sessionBudget;
            String batchStatus = this.tradeBatchOptimizer.emitBulkCode(
                this.tradeBatchOptimizer.calculateBulkTrade(itemId, Math.min(BATCH_MAX_SIZE, computeBatchTradeCount(availableTradeBudget(), Math.max(1, tradeCost(bestOffer)), BATCH_MAX_SIZE)), Math.max(1, tradeCost(bestOffer)))
            );
            String moodStatus = merchant instanceof VillagerEntity villager ? trackVillagerMood(villager) : "";
            String wanderStatus = merchant instanceof VillagerEntity villager ? preventVillagerWander(villager) : "";
            MarketAnalyzer.Trend trend = this.marketAnalyzer.analyzeTrend(itemId, this.priceHistoryByItem.getOrDefault(itemId, List.of()));
            TradeRiskManager.RiskLevel risk = this.tradeRiskManager.assessRisk(bestOffer.getOriginalFirstBuyItem().getCount(), Math.max(1, balance + DEFAULT_GOAL_EMERALDS));
            String strategy = this.tradeStrategySelector.selectStrategy(trend, 0.2D, Math.max(0, balance));
            int tradeValue = bestOffer.getOriginalFirstBuyItem().getCount();
            TradeProfitReport.ProfitReport profitReport = this.tradeProfitReport.generateReport(this.tradeRecords, REPORT_INTERVAL);
            TradeGoalSetter.TradeGoal activeGoal = this.tradeGoalSetter.currentGoal()
                .orElse(new TradeGoalSetter.TradeGoal("emerald_income", "emerald", this.activeGoalEmeralds, Math.max(0, balance)));
            List<ProductionTradePipeline.TradeConversion> pipeline = this.productionTradePipeline.planPipeline(
                currentProducts(),
                offers.stream().map(offer -> Registries.ITEM.getId(offer.getSellItem().getItem()).getPath()).toList()
            );
            double profitRatio = this.tradeProfitCalculator.calculateProfit(
                inputItemId,
                bestOffer.getOriginalFirstBuyItem().getCount(),
                itemId,
                bestOffer.getSellItem().getCount()
            );
            EconomyReportGenerator.EconomyReport economyReport = this.economyReportGenerator.generate(
                this.tradeRecords.stream().mapToDouble(TradeProfitReport.TradeRecord::sellPrice).sum(),
                this.tradeRecords.stream().mapToDouble(TradeProfitReport.TradeRecord::buyPrice).sum(),
                Math.max(0, this.netEmeralds)
            );
            double efficiency = this.tradeEfficiencyEvaluator.evaluate(
                Math.max(0.0D, profitRatio * tradeValue),
                Math.max(1L, (this.activeLoop == null ? 1 : this.activeLoop.cycleCount()) * 20L)
            );
            String specialOfferStatus = this.tradeSpecialOfferDetector.isSpecial(itemId)
                ? this.tradeSpecialOfferDetector.emitCode(itemId, bestOffer.getOriginalFirstBuyItem().getCount())
                : "";
            String profitReportStatus = this.tradeProfitReport.toStatusCode(profitReport);
            String statsStatus = this.tradeStatsCollector.emitCode(this.tradeStatsCollector.summarize(this.tradeRecords, this.netEmeralds));
            String goalStatus = this.tradeGoalManager.emitCode(activeGoal.goalType(), activeGoal.current(), activeGoal.targetAmount());
            String trendStatus = this.marketAnalyzer.trendStatusCode(itemId, trend);
            String journalStatus = this.tradeJournal.emitCode();
            String netWorthStatus = this.tradeCurrencyManager.emitCode(this.tradeCurrencyManager.getNetWorth(this.netEmeralds, tradeInventory, this.tradeProfitCalculator));
            String completionStatus = this.tradeCompletionDetector.isComplete(activeGoal.goalType(), activeGoal.current(), activeGoal.targetAmount())
                ? this.tradeCompletionDetector.emitCode(activeGoal.goalType(), activeGoal.current())
                : "";
            String safetyStatus = this.tradeSafetyInspector.emitCode(
                this.tradeSafetyInspector.inspect(
                    inputItemId,
                    bestOffer.getOriginalFirstBuyItem().getCount(),
                    itemId,
                    bestOffer.getSellItem().getCount(),
                    bestOffer.isDisabled(),
                    this.tradeProfitCalculator
                )
            );
            String reserveVaultStatus = this.tradeEmeraldReserveVault.emitCode(this.tradeEmeraldReserveVault.distribute(balance));
            String vizStatus = this.tradeStatsVisualization.emitCode(this.tradeStatsCollector.summarize(this.tradeRecords, this.netEmeralds));
            String settingsStatus = this.tradeSettings.emitCode(
                this.tradeSettings.current(balance, this.tradeSpecialOfferDetector.isSpecial(itemId))
            );
            boolean rareMatch = this.tradeSpecialOfferDetector.isSpecial(itemId) || !watchlistMatches.isEmpty();
            String decisionStatus = this.tradeDecisionEngine.emitCode(
                this.tradeDecisionEngine.decideTrade(
                    profitRatio,
                    purchasePriority.contains(itemId),
                    rareMatch,
                    tradeInventory.getOrDefault(inputItemId, 0),
                    balance
                )
            );
            String valueStatus = this.tradeValueAssessor.emitCode(
                itemId,
                this.tradeValueAssessor.assess(itemId, bestOffer.getSellItem().getCount(), this.tradeProfitCalculator)
            );
            String routeStatus = this.tradeRoutePlanner.emitCode(List.of(merchantId, merchantKey));
            int remainingQuest = Math.max(0, activeGoal.targetAmount() - activeGoal.current());
            String questStatus = this.tradeQuestGenerator.emitCode(activeGoal.target(), remainingQuest);
            String learningStatus = this.tradeLearningShare.emitCode(itemId, this.priceHistoryByItem.getOrDefault(itemId, List.of()).size());
            int marketSpread = Math.abs(bestOffer.getSellItem().getCount() - bestOffer.getOriginalFirstBuyItem().getCount());
            String competitionStatus = this.tradeCompetitionAnalyzer.emitCode(
                itemId,
                marketSpread,
                this.tradeReliabilityTracker.getReliability(merchantKey)
            );
            this.tradeSkillTracker.addTradeExperience(profitRatio);
            String skillStatus = this.tradeSkillTracker.emitCode();
            String profitLossStatus = this.tradeProfitLossTracker.emitCode();
            String economicReportStatus = this.tradeEconomicReport.generateReport(
                balance,
                this.totalTrades,
                profitRatio,
                activeGoal.current(),
                activeGoal.targetAmount()
            );
            TradeWorkstationAdvisor.WorkstationPlacementAdvice workstationAdvice =
                this.tradeWorkstationAdvisor.adviseWorkstationPlacement(merchantType, merchant.getBlockPos());
            String workstationStatus = this.tradeWorkstationAdvisor.emitCode(workstationAdvice);
            boolean curedDiscount = bestOffer.getSpecialPrice() < -1;
            if (curedDiscount) {
                this.tradeZombieCureBonus.recordCure(merchantKey, companion.getWorld().getTime());
            }
            String cureStatus = this.tradeZombieCureBonus.emitCode(
                merchantKey,
                this.tradeZombieCureBonus.calculateCureBonus(merchantKey, curedDiscount)
            );
            String heroDiscountStatus = this.tradeHeroDiscountTracker.emitCode(
                this.tradeHeroDiscountTracker.trackHeroDiscount(bestOffer.getSpecialPrice() < 0, Math.abs((long) bestOffer.getSpecialPrice()) * 200L)
            );
            BlockPos wanderingTraderPos = companion.getWorld() instanceof net.minecraft.server.world.ServerWorld serverWorld
                ? this.tradeWanderingTraderDetector.findTrader(serverWorld, merchant.getBlockPos(), (int) TradeWanderingTraderDetector.TRADER_DETECT_RADIUS)
                : null;
            String wanderingStatus = this.tradeWanderingTraderDetector.emitCode(
                wanderingTraderPos != null,
                wanderingTraderPos == null ? merchant.getBlockPos() : wanderingTraderPos
            );
            String wanderingValueStatus = wanderingTraderPos != null
                ? this.tradeWanderingTraderValuer.emitCode(this.tradeWanderingTraderValuer.evaluateOffers(offerItems))
                : "";
            String piglinBarterStatus = "gold_ingot".equals(inputItemId)
                ? this.tradePiglinBartering.emitCode(
                    inputItemId,
                    (int) Math.round(this.tradePiglinBartering.expectedReturn(bestOffer.getOriginalFirstBuyItem().getCount()))
                )
                : "";
            String bookPriorityStatus = itemId.contains("enchanted_book")
                ? this.tradeEnchantedBookPriority.emitCode(
                    itemId,
                    this.tradeEnchantedBookPriority.priorityScore(itemId, balance < DEFAULT_GOAL_EMERALDS)
                )
                : "";
            String systemManagerStatus = this.tradeSystemManager.emitCode(
                decisionStatus.substring("trade:decision:action=".length(), decisionStatus.indexOf(":confidence=")),
                healthStatus.contains("state=healthy") ? "healthy" : "degraded",
                this.knownMerchantPositions.size()
            );
            String efficiencyCompareStatus = this.tradeEfficiencyComparator.emitCode(
                merchantKey,
                this.tradeEfficiencyComparator.score(bestOffer.getOriginalFirstBuyItem().getCount(), 0, !bestOffer.isDisabled())
            );
            String bulkStatus = this.tradeBulkStrategy.emitCode(this.tradeBulkStrategy.planBulkTrade(itemId, tradeValue, merchantKey));
            if (!movedStatus.isBlank()) {
                economicSummary = movedStatus;
            } else if (!weeklyTradeReportStatus.isBlank()) {
                economicSummary = weeklyTradeReportStatus;
            } else if (newMerchant && this.tradeAlertThrottle.shouldEmit(merchantId, companion.getWorld().getTime(), TradeAlertThrottle.DEFAULT_INTERVAL)) {
                economicSummary = discoveryAlertStatus;
            } else if (newMerchant && !merchantIdStatus.isBlank()) {
                economicSummary = merchantIdStatus;
            } else if (newMerchant && !professionStatus.isBlank()) {
                economicSummary = professionStatus;
            } else if (!opportunityStatus.isBlank()) {
                economicSummary = opportunityStatus;
            } else if (!villageVisitStatus.isBlank()) {
                economicSummary = villageVisitStatus;
            } else if (!reserveStatus.isBlank() && reserveStatus.contains("state=low")) {
                economicSummary = reserveStatus;
            } else if (!budgetStatus.isBlank() && availableTradeBudget() <= EMERGENCY_RESERVE) {
                economicSummary = budgetStatus;
            } else if (!moodStatus.isBlank()) {
                economicSummary = moodStatus;
            } else if (!wanderStatus.isBlank()) {
                economicSummary = wanderStatus;
            } else if (!levelStatus.isBlank()) {
                economicSummary = levelStatus;
            } else if (!tradePostStatus.isBlank() && newMerchant) {
                economicSummary = tradePostStatus;
            } else if (!decisionStatus.isBlank()) {
                economicSummary = decisionStatus;
            } else if (!automationLevelStatus.isBlank() && this.tradeAutomationLevel < TRADE_FULL_AUTO) {
                economicSummary = automationLevelStatus;
            } else if (!personalityTradeStatus.isBlank()) {
                economicSummary = personalityTradeStatus;
            } else if (!protectionStatus.isBlank() && hostileCount > 0) {
                economicSummary = protectionStatus;
            } else if (!safetyStatus.isBlank() && !safetyStatus.contains("risk=clear")) {
                economicSummary = safetyStatus;
            } else if (!scanStatus.isBlank() && (newMerchant || offers.size() > 3)) {
                economicSummary = scanStatus;
            } else if (!profStrategyStatus.isBlank()) {
                economicSummary = profStrategyStatus;
            } else if (!inventoryStatus.isBlank()) {
                economicSummary = inventoryStatus;
            } else if (!watchlistStatus.isBlank() && !watchlistMatches.isEmpty()) {
                economicSummary = watchlistStatus;
            } else if (!bookPriorityStatus.isBlank()) {
                economicSummary = bookPriorityStatus;
            } else if (!specialOfferStatus.isBlank()) {
                economicSummary = specialOfferStatus;
            } else if (!reservationStatus.isBlank() && cooldownRemaining > 0) {
                economicSummary = reservationStatus;
            } else if (!restockStatus.isBlank() && this.tradeRestockPredictor.predictRestock(merchantKey, companion.getWorld().getTime()) > 0) {
                economicSummary = restockStatus;
            } else if (!cureStatus.isBlank() && curedDiscount) {
                economicSummary = cureStatus;
            } else if (!heroDiscountStatus.isBlank() && bestOffer.getSpecialPrice() < 0) {
                economicSummary = heroDiscountStatus;
            } else if (!completionStatus.isBlank()) {
                economicSummary = completionStatus;
            } else if (!timingStatus.isBlank() && restockEta > 0L) {
                economicSummary = timingStatus;
            } else if (!healthStatus.isBlank() && !healthStatus.contains("state=healthy")) {
                economicSummary = healthStatus;
            } else if (!trustStatus.isBlank() && shouldExcludeMerchant(merchantTrustPercent, MIN_MERCHANT_TRUST_PERCENT)) {
                economicSummary = trustStatus;
            } else if (!relationshipStatus.isBlank() && !relationshipStatus.endsWith("=0")) {
                economicSummary = relationshipStatus;
            } else if (!economySimStatus.isBlank()) {
                economicSummary = economySimStatus;
            } else if (!networkStatus.isBlank()) {
                economicSummary = networkStatus;
            } else if (!chainStatus.isBlank()) {
                economicSummary = chainStatus;
            } else if (!reliabilityStatus.isBlank() && this.tradeReliabilityTracker.getReliability(merchantKey) < 0.5D) {
                economicSummary = reliabilityStatus;
            } else if (!relationshipReputationStatus.isBlank() && this.tradeMerchantRelationship.getReputation(merchantKey) > 0) {
                economicSummary = relationshipReputationStatus;
            } else if (!efficiencyCompareStatus.isBlank()) {
                economicSummary = efficiencyCompareStatus;
            } else if (!bulkStatus.isBlank() && tradeValue > 16) {
                economicSummary = bulkStatus;
            } else if (!pipeline.isEmpty()) {
                economicSummary = this.productionTradePipeline.emitCode(pipeline.getFirst());
            } else if (!this.tradeRiskManager.shouldProceed(risk) && this.tradeInsurance.isWorthInsuring(tradeValue)) {
                economicSummary = this.tradeInsurance.insuranceStatusCode(tradeValue);
            } else if (!trendStatus.isBlank() && trend != MarketAnalyzer.Trend.STABLE) {
                economicSummary = trendStatus;
            } else if (profitRatio > 0.5D) {
                economicSummary = this.tradeProfitCalculator.emitCode(inputItemId + "_to_" + itemId, profitRatio);
            } else if (!priorityStatus.isBlank()) {
                economicSummary = priorityStatus;
            } else {
                String emeraldPlanStatus = this.tradeEmeraldPlanner.emitCode(emeraldPlan);
                if (!emeraldPlanStatus.isBlank()) {
                    economicSummary = emeraldPlanStatus;
                } else if (!surplusStatus.isBlank() && !surplusItems.isEmpty()) {
                    economicSummary = surplusStatus;
                } else if (!savingsStatus.isBlank()) {
                    economicSummary = savingsStatus;
                } else if (!batchStatus.isBlank() && batchStatus.contains("quantity=") && !batchStatus.contains("quantity=0")) {
                    economicSummary = batchStatus;
                } else if (activeGoal.current() > 0) {
                    economicSummary = goalStatus;
                } else if (!economicReportStatus.isBlank()) {
                    economicSummary = economicReportStatus;
                } else if (!profitLossStatus.isBlank() && this.tradeProfitLossTracker.isLossWarning()) {
                    economicSummary = profitLossStatus;
                } else if (profitReport.tradeCount() >= 3) {
                    economicSummary = profitReportStatus;
                } else if (!statsStatus.isBlank()) {
                    economicSummary = statsStatus;
                } else if (!skillStatus.isBlank()) {
                    economicSummary = skillStatus;
                } else if (!journalStatus.isBlank()) {
                    economicSummary = journalStatus;
                } else if (!compressedLogStatus.isBlank() && this.tradeRecords.size() >= 3) {
                    economicSummary = compressedLogStatus;
                } else if (!vizStatus.isBlank() && this.tradeRecords.size() >= 2) {
                    economicSummary = vizStatus;
                } else if (!netWorthStatus.isBlank()) {
                    economicSummary = netWorthStatus;
                } else if (!workstationStatus.isBlank()) {
                    economicSummary = workstationStatus;
                } else if (!valueStatus.isBlank()) {
                    economicSummary = valueStatus;
                } else if (!questStatus.isBlank() && remainingQuest > 0) {
                    economicSummary = questStatus;
                } else if (!learningStatus.isBlank() && this.priceHistoryByItem.getOrDefault(itemId, List.of()).size() >= 2) {
                    economicSummary = learningStatus;
                } else if (!competitionStatus.isBlank()) {
                    economicSummary = competitionStatus;
                } else if (!reserveStatus.isBlank() && balance >= 16) {
                    economicSummary = reserveStatus;
                } else if (!routeStatus.isBlank() && this.knownMerchantPositions.size() >= 2) {
                    economicSummary = routeStatus;
                } else if (!seasonalTradeStatus.isBlank()) {
                    economicSummary = seasonalTradeStatus;
                } else if (!calendarStatus.isBlank()) {
                    economicSummary = calendarStatus;
                } else if (!wanderingStatus.isBlank() && wanderingTraderPos != null) {
                    economicSummary = wanderingStatus;
                } else if (!wanderingValueStatus.isBlank()) {
                    economicSummary = wanderingValueStatus;
                } else if (!piglinBarterStatus.isBlank()) {
                    economicSummary = piglinBarterStatus;
                } else if (!priceSnapshotStatus.isBlank() && this.bestPriceByItem.size() >= 2) {
                    economicSummary = priceSnapshotStatus;
                } else if (!settingsStatus.isBlank()) {
                    economicSummary = settingsStatus;
                } else if (!integratorStatus.isBlank()) {
                    economicSummary = integratorStatus;
                } else if (!systemManagerStatus.isBlank()) {
                    economicSummary = systemManagerStatus;
                } else if (!loopStatus.isBlank() && this.activeLoop != null && this.tradeAutomationLoop.canContinue(this.activeLoop)) {
                    economicSummary = loopStatus;
                } else if (!timingStatus.isBlank()) {
                    economicSummary = timingStatus;
                } else if (profitReport.tradeCount() >= 2) {
                    economicSummary = this.tradeHistoryRecorder.emitCode();
                } else if (efficiency > 0.0D) {
                    economicSummary = this.tradeEfficiencyEvaluator.emitCode(merchantKey, efficiency);
                } else if (balance > 0) {
                    economicSummary = this.investmentPortfolio.emitCode(this.investmentPortfolio.allocate(balance));
                } else {
                    economicSummary = tradeAutomationStatus(strategy, trend, risk, this.activeLoop == null ? 0 : this.activeLoop.cycleCount());
                }
            }
        }
        companion.getMemorySystem().rememberPointOfInterest("merchant", merchantLabel(merchant), merchant.getBlockPos(), companion.getWorld().getTime());
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, "trade:offers:" + merchantType + ":" + summary, 3, companion.getWorld().getTime(), merchant.getBlockPos());
        companion.getMemorySystem().recordActionOutcome(
            "trade_open",
            true,
            companion.getWorld().getTime(),
            merchant.getBlockPos(),
            economicSummary
        );
            companion.getBehaviorSettings().setLastWorkCycleSummary(economicSummary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
            true,
            economicSummary,
            tradeOutcomeKind(true, economicSummary),
            companion.getWorld().getTime()
        );
        AiCompanionMod.LOGGER.info(
            "Trade result: merchant={}, offers={}",
            merchant.getType().getTranslationKey(),
            summary
        );
        clear(companion);
    }

    private boolean handlePlayerCommandInterrupt(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return false;
        }
        if (shouldInterruptForPlayerCommand(companion, currentTick)) {
            interruptTradingForPlayerCommand(companion, currentTick);
            return true;
        }
        if (this.savedTradeState != null
            && !companion.getBehaviorSettings().hasRecentPlayerCommandHold(currentTick)
            && companion.getBehaviorSettings().getRequestedTradeAction().isBlank()) {
            return resumeInterruptedTrading(companion, currentTick);
        }
        return false;
    }

    private boolean shouldInterruptForPlayerCommand(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return false;
        }
        if (!companion.getBehaviorSettings().hasRecentPlayerCommandHold(currentTick)) {
            return false;
        }
        return !companion.getBehaviorSettings().getRequestedTradeAction().isBlank() || this.tradeActionState != TradeActionState.IDLE;
    }

    private void interruptTradingForPlayerCommand(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return;
        }
        if (this.savedTradeState == null && (!companion.getBehaviorSettings().getRequestedTradeAction().isBlank() || this.tradeActionState != TradeActionState.IDLE)) {
            this.savedTradeState = new SavedTradeState(
                this.activeTradeMerchantUuid,
                companion.getBehaviorSettings().getRequestedTradeAction(),
                companion.getBehaviorSettings().getRequestedTradeTarget(),
                this.tradeActionState,
                this.activeTradeOfferIndex,
                this.activeTradeSessionCount,
                currentTick
            );
        }
        companion.getNavigation().stop();
        companion.getBehaviorSettings().setRequestedTradeAction("");
        companion.getBehaviorSettings().setRequestedTradeTarget("");
        resetTradeSession();
        if (this.savedTradeState != null) {
            String merchantId = this.savedTradeState.merchantUuid() == null ? "none" : this.savedTradeState.merchantUuid().toString();
            String summary = "trade:interrupt:action=" + normalizeItem(this.savedTradeState.action())
                + ":state=" + this.savedTradeState.state().name().toLowerCase(Locale.ROOT)
                + ":offer=" + Math.max(0, this.savedTradeState.offerIndex())
                + ":session=" + Math.max(0, this.savedTradeState.sessionCount())
                + ":merchant=" + merchantId;
            companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, summary, "interrupted", currentTick);
            companion.getMemorySystem().record(MemoryEventType.OBSERVATION, summary, 1, currentTick, companion.getBlockPos());
            this.lastTradeContext = buildTradeContextSummary(summary);
        }
    }

    private boolean resumeInterruptedTrading(CompanionEntity companion, long currentTick) {
        if (companion == null || this.savedTradeState == null) {
            return false;
        }
        MerchantEntity merchant = this.savedTradeState.merchantUuid() == null
            ? findRequestedMerchant(companion, this.savedTradeState.target())
            : findMerchantByUuid(companion, this.savedTradeState.merchantUuid().toString());
        if (merchant == null) {
            String summary = "trade:resume:cancelled:merchant_missing";
            companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
            this.lastTradeContext = buildTradeContextSummary(summary);
            this.savedTradeState = null;
            return true;
        }
        if (companion.squaredDistanceTo(merchant) > 9.0D) {
            if (!startTradeTravel(companion, merchant, "resume_trade", 1.0D)) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("trade:resume:blocked:merchant=" + merchant.getUuid());
                this.savedTradeState = null;
            }
            return true;
        }
        this.activeTradeMerchantUuid = merchant.getUuid();
        this.activeTradeOfferIndex = Math.max(0, this.savedTradeState.offerIndex());
        this.activeTradeSessionCount = Math.max(0, this.savedTradeState.sessionCount());
        companion.getBehaviorSettings().setRequestedTradeAction(this.savedTradeState.action().isBlank() ? "open_trade" : this.savedTradeState.action());
        companion.getBehaviorSettings().setRequestedTradeTarget(merchant.getUuid().toString());
        String summary = "trade:resume:state=" + this.savedTradeState.state().name().toLowerCase(Locale.ROOT)
            + ":offer=" + this.activeTradeOfferIndex
            + ":session=" + this.activeTradeSessionCount
            + ":merchant=" + merchant.getUuid();
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        this.lastTradeContext = buildTradeContextSummary(summary);
        this.savedTradeState = null;
        return true;
    }

    private boolean tickTrade(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return false;
        }
        long currentTick = Math.max(0L, companion.getWorld().getTime());
        if (currentTick % TRADE_TICK_INTERVAL != 0 && this.tradeActionState == TradeActionState.IDLE) {
            return true;
        }
        if (this.tradeActionState == TradeActionState.IDLE) {
            transitionTradeState(TradeActionState.SCANNING, currentTick);
        }
        MerchantEntity sessionMerchant = activeTradeMerchant(companion);
        if (sessionMerchant != null) {
            String villageGuardStatus = guardTradeVillage(companion, sessionMerchant);
            if (!villageGuardStatus.isBlank()) {
                this.activeTradeSummary = villageGuardStatus;
                companion.getBehaviorSettings().setLastWorkCycleSummary(villageGuardStatus);
                return true;
            }
        }
        if (this.tradeStateStartTick != Long.MIN_VALUE && currentTick - this.tradeStateStartTick > TRADE_STATE_TIMEOUT_TICKS) {
            finishTradeSession(companion, false, "trade:session:timeout");
            return true;
        }

        return switch (this.tradeActionState) {
            case IDLE -> false;
            case SCANNING -> {
                MerchantEntity merchant = findRequestedMerchant(companion, companion.getBehaviorSettings().getRequestedTradeTarget());
                if (merchant == null) {
                    merchant = scanWanderingTrader(companion);
                }
                if (merchant == null) {
                    if (travelToKnownVillage(companion, "scan_trade")) {
                        yield true;
                    }
                    finishTradeSession(companion, false, "trade:merchant_not_found");
                    yield true;
                }
                if (isBlacklisted(merchantRuntimeKey(merchant), currentTick)) {
                    finishTradeSession(companion, false, "trade:merchant:blacklisted");
                    yield true;
                }
                this.activeTradeMerchantUuid = merchant.getUuid();
                this.activeTradeSessionEmeraldStart = this.inventoryController.countExactTarget("emerald");
                this.activeTradeSummary = merchant instanceof WanderingTraderEntity ? "trade:scan:wandering_trader" : "trade:scan:villager";
                emitTradeEvent(
                    companion,
                    "start",
                    Map.of(
                        "merchant", merchantLabel(merchant),
                        "state", this.tradeActionState.name().toLowerCase(Locale.ROOT)
                    )
                );
                transitionTradeState(TradeActionState.APPROACHING, currentTick);
                companion.getBehaviorSettings().setLastWorkCycleSummary(this.activeTradeSummary);
                yield true;
            }
            case APPROACHING -> {
                MerchantEntity merchant = activeTradeMerchant(companion);
                if (merchant == null) {
                    finishTradeSession(companion, false, "trade:merchant_lost");
                    yield true;
                }
                double maxDistanceSq = TRADE_RANGE * TRADE_RANGE;
                if (companion.squaredDistanceTo(merchant) > maxDistanceSq) {
                    if (!startTradeTravel(companion, merchant, "open_trade", 1.0D)) {
                        finishTradeSession(companion, false, "trade:travel:merchant_blocked");
                    }
                    yield true;
                }
                transitionTradeState(TradeActionState.INTERACTING, currentTick);
                companion.getBehaviorSettings().setLastWorkCycleSummary("trade:approach:ready");
                yield true;
            }
            case INTERACTING -> {
                MerchantEntity merchant = activeTradeMerchant(companion);
                if (merchant == null) {
                    finishTradeSession(companion, false, "trade:merchant_lost");
                    yield true;
                }
                if (currentTick < this.nextTradeActionTick) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("trade:interact:cooldown");
                    yield true;
                }
                if (!openTradeSession(companion, merchant)) {
                    finishTradeSession(companion, false, "trade:interact:failed");
                    yield true;
                }
                this.nextTradeActionTick = currentTick + TRADE_INTERACT_DELAY_TICKS;
                transitionTradeState(TradeActionState.TRADING, currentTick);
                companion.getBehaviorSettings().setLastWorkCycleSummary("trade:interact:opened");
                yield true;
            }
            case TRADING -> {
                MerchantEntity merchant = activeTradeMerchant(companion);
                if (merchant == null) {
                    finishTradeSession(companion, false, "trade:merchant_lost");
                    yield true;
                }
                if (!checkVillagerDistance(companion, merchant)) {
                    yield true;
                }
                if (currentTick < this.nextTradeActionTick) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("trade:execute:cooldown");
                    yield true;
                }
                if (this.activeTradeSessionCount >= sessionTradeLimit(companion)) {
                    transitionTradeState(TradeActionState.DONE, currentTick);
                    companion.getBehaviorSettings().setLastWorkCycleSummary("trade:session:max_trades");
                    yield true;
                }
                TradeOffer offer = merchant instanceof VillagerEntity villager ? selectLevelUpInvestmentOffer(villager) : null;
                if (offer == null) {
                    offer = nextExecutableOffer();
                }
                if (offer == null) {
                    transitionTradeState(TradeActionState.DONE, currentTick);
                    companion.getBehaviorSettings().setLastWorkCycleSummary("trade:offer:none_executable");
                    yield true;
                }
                String sellItemId = Registries.ITEM.getId(offer.getSellItem().getItem()).getPath();
                this.pendingTradePreviousCount = this.inventoryController.countExactTarget(sellItemId);
                int batchCount = optimizeBatchTrade(offer, BATCH_MAX_SIZE);
                int executedTrades = 0;
                for (int attempt = 0; attempt < batchCount; attempt++) {
                    if (!executeTradeOffer(offer, merchant)) {
                        break;
                    }
                    executedTrades++;
                    if (offer.isDisabled()) {
                        break;
                    }
                }
                if (executedTrades <= 0) {
                    this.activeTradeOfferIndex++;
                    companion.getBehaviorSettings().setLastWorkCycleSummary("trade:execute:skipped");
                    yield true;
                }
                this.pendingTradeBatchCount = executedTrades;
                companion.swingHand(Hand.MAIN_HAND);
                this.pendingTradeVerificationOffer = offer;
                this.nextTradeActionTick = currentTick + RESULT_VERIFY_DELAY_TICKS;
                transitionTradeState(TradeActionState.VERIFYING, currentTick);
                companion.getBehaviorSettings().setLastWorkCycleSummary("trade:execute:used_offer:count=" + executedTrades);
                yield true;
            }
            case VERIFYING -> {
                if (this.pendingTradeVerificationOffer == null) {
                    transitionTradeState(TradeActionState.TRADING, currentTick);
                    yield true;
                }
                if (currentTick < this.nextTradeActionTick) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("trade:verify:waiting");
                    yield true;
                }
                String verifyStatus = verifyTradeResult(this.pendingTradeVerificationOffer, this.pendingTradePreviousCount);
                boolean success = verifyStatus.contains(":success");
                MerchantEntity merchant = activeTradeMerchant(companion);
                if (merchant != null) {
                    String merchantKey = merchantCacheKey(merchant.getBlockPos());
                    recordMerchantAttempt(merchantKey, success);
                    if (success) {
                        onMerchantTradeSuccess(companion, merchant, this.pendingTradeVerificationOffer, currentTick, verifyStatus);
                    } else {
                        onMerchantTradeFailure(companion, merchant, verifyStatus, currentTick);
                    }
                }
                if (success) {
                    this.activeTradeSessionCount += Math.max(1, this.pendingTradeBatchCount);
                    this.activeTradeOfferIndex++;
                    this.nextTradeActionTick = currentTick + BETWEEN_TRADE_DELAY_TICKS;
                    this.activeTradeSummary = firstNonBlank(
                        currentMerchantLevelStatus(merchant, merchant == null ? "" : merchantCacheKey(merchant.getBlockPos())),
                        this.lastTradeLevelInvestmentStatus,
                        verifyStatus + ":count=" + Math.max(1, this.pendingTradeBatchCount)
                    );
                } else {
                    this.activeTradeOfferIndex++;
                    this.activeTradeSummary = verifyStatus;
                }
                this.pendingTradeVerificationOffer = null;
                this.pendingTradePreviousCount = 0;
                this.pendingTradeBatchCount = 1;
                transitionTradeState(this.activeTradeSessionCount >= sessionTradeLimit(companion) ? TradeActionState.DONE : TradeActionState.TRADING, currentTick);
                companion.getBehaviorSettings().setLastWorkCycleSummary(verifyStatus);
                yield true;
            }
            case DONE -> {
                finishTradeSession(companion, this.activeTradeSessionCount > 0, calculateSessionProfit());
                yield true;
            }
        };
    }

    private void transitionTradeState(TradeActionState nextState, long currentTick) {
        this.tradeActionState = nextState == null ? TradeActionState.IDLE : nextState;
        this.tradeStateStartTick = currentTick;
    }

    private void resetTradeSession() {
        this.tradeActionState = TradeActionState.IDLE;
        this.activeTradeMerchantUuid = null;
        this.activeTradeOffers = List.of();
        this.activeTradeOfferIndex = 0;
        this.pendingTradeVerificationOffer = null;
        this.pendingTradePreviousCount = 0;
        this.activeTradeSessionCount = 0;
        this.activeTradeSessionEmeraldStart = 0;
        this.activeTradeReapproachCount = 0;
        this.tradeStateStartTick = Long.MIN_VALUE;
        this.nextTradeActionTick = 0L;
        this.activeTradeSummary = "";
        this.pendingTradeBatchCount = 1;
        this.pendingTradeMerchantExperienceBefore = 0;
        this.pendingTradeMerchantExperienceAfter = 0;
        this.pendingTradeMerchantLevelBefore = 1;
        this.pendingTradeMerchantUsesBefore = 0;
        this.pendingTradeMerchantKey = "";
    }

    private void finishTradeSession(CompanionEntity companion, boolean success, String summary) {
        String normalizedSummary = summary == null || summary.isBlank() ? "trade:session:done" : summary;
        MerchantEntity merchant = activeTradeMerchant(companion);
        if (success) {
            if (merchant != null) {
                saveTradeLocation(companion, merchant);
            }
            emitTradeEvent(
                companion,
                "session_complete",
                Map.of(
                    "summary", normalizedSummary,
                    "trades", Integer.toString(this.activeTradeSessionCount),
                    "emerald_delta", Integer.toString(this.inventoryController.countExactTarget("emerald") - this.activeTradeSessionEmeraldStart)
                )
            );
            companion.getMemorySystem().recordActionOutcome(
                "trade_execute",
                true,
                companion.getWorld().getTime(),
                companion.getBlockPos(),
                normalizedSummary
            );
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                true,
                normalizedSummary,
                tradeOutcomeKind(true, normalizedSummary),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary(normalizedSummary);
            updateTradeDialogueReply(companion, true, normalizedSummary);
        } else {
            if (merchant != null) {
                onMerchantTradeFailure(companion, merchant, normalizedSummary, companion.getWorld().getTime());
            }
            emitTradeEvent(companion, "session_failed", Map.of("summary", normalizedSummary));
            fail(companion, normalizedSummary, normalizedSummary, companion.getBlockPos());
        }
        this.lastTradeContext = buildTradeContextSummary(normalizedSummary);
        resetTradeSession();
        clear(companion);
    }

    private MerchantEntity activeTradeMerchant(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null || this.activeTradeMerchantUuid == null) {
            return null;
        }
        return companion.getWorld()
            .getEntitiesByClass(
                MerchantEntity.class,
                companion.getBoundingBox().expand(WANDERING_SCAN_RADIUS),
                merchant -> merchant.isAlive()
                    && this.activeTradeMerchantUuid.equals(merchant.getUuid())
                    && !isBlacklisted(merchantRuntimeKey(merchant), Math.max(0L, companion.getWorld().getTime()))
            )
            .stream()
            .findFirst()
            .orElse(null);
    }

    private MerchantEntity scanWanderingTrader(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return null;
        }
        long currentTick = Math.max(0L, companion.getWorld().getTime());
        if (currentTick - this.lastWanderingTraderScanTick < WANDERING_SCAN_INTERVAL) {
            return null;
        }
        this.lastWanderingTraderScanTick = currentTick;
        return companion.getWorld()
            .getEntitiesByClass(
                WanderingTraderEntity.class,
                companion.getBoundingBox().expand(WANDERING_SCAN_RADIUS),
                trader -> trader.isAlive() && !isBlacklisted(merchantRuntimeKey(trader), currentTick)
            )
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
    }

    private boolean openTradeSession(CompanionEntity companion, MerchantEntity merchant) {
        if (companion == null || merchant == null) {
            return false;
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            return false;
        }
        ActionResult result = owner.interact(merchant, Hand.MAIN_HAND);
        companion.swingHand(Hand.MAIN_HAND);
        int resumeOfferIndex = this.activeTradeMerchantUuid != null && this.activeTradeMerchantUuid.equals(merchant.getUuid())
            ? Math.max(0, this.activeTradeOfferIndex)
            : 0;
        int resumeSessionCount = this.activeTradeMerchantUuid != null && this.activeTradeMerchantUuid.equals(merchant.getUuid())
            ? Math.max(0, this.activeTradeSessionCount)
            : 0;
        this.activeTradeOffers = filterAvailableOffers(merchant.getOffers()).stream().limit(MAX_TRADES_PER_SESSION).toList();
        this.activeTradeOfferIndex = this.activeTradeOffers.isEmpty() ? 0 : Math.min(resumeOfferIndex, Math.max(0, this.activeTradeOffers.size() - 1));
        this.activeTradeSessionCount = Math.min(MAX_TRADES_PER_SESSION, resumeSessionCount);
        return result.isAccepted() && !this.activeTradeOffers.isEmpty();
    }

    private List<TradeOffer> filterAvailableOffers(TradeOfferList offers) {
        if (offers == null || offers.isEmpty()) {
            return List.of();
        }
        List<TradeOffer> available = new ArrayList<>();
        for (TradeOffer offer : offers) {
            if (offer != null && !offer.isDisabled()) {
                available.add(offer);
            }
        }
        return List.copyOf(available);
    }

    private TradeOffer nextExecutableOffer() {
        if (this.activeTradeOffers.isEmpty()) {
            return null;
        }
        TradeOffer prioritizedOffer = selectStrategicOffer();
        if (prioritizedOffer != null) {
            return prioritizedOffer;
        }
        for (int index = Math.max(0, this.activeTradeOfferIndex); index < this.activeTradeOffers.size(); index++) {
            TradeOffer offer = this.activeTradeOffers.get(index);
            if (offer != null && !offer.isDisabled() && !isScam(offer) && hasTradeInputItems(offer)) {
                this.activeTradeOfferIndex = index;
                return offer;
            }
        }
        return null;
    }

    private TradeOffer selectStrategicOffer() {
        List<TradeOffer> candidates = this.activeTradeOffers.subList(Math.max(0, this.activeTradeOfferIndex), this.activeTradeOffers.size());
        TradeOffer bestOffer = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (TradeOffer offer : candidates) {
            if (offer == null || offer.isDisabled() || isScam(offer) || !hasTradeInputItems(offer)) {
                continue;
            }
            double score = strategicOfferScore(offer);
            if (score > bestScore) {
                bestScore = score;
                bestOffer = offer;
            }
        }
        if (bestOffer == null) {
            TradeOffer fallbackOffer = this.tradeDecisionEngine.selectBestOffer(candidates, this.inventoryController);
            if (fallbackOffer != null && !isScam(fallbackOffer) && hasTradeInputItems(fallbackOffer)) {
                bestOffer = fallbackOffer;
            }
        }
        if (bestOffer == null) {
            return null;
        }
        int prioritizedIndex = this.activeTradeOffers.indexOf(bestOffer);
        if (prioritizedIndex >= 0) {
            this.activeTradeOfferIndex = prioritizedIndex;
        }
        return bestOffer;
    }

    private double strategicOfferScore(TradeOffer offer) {
        if (offer == null) {
            return Double.NEGATIVE_INFINITY;
        }
        String sellItemId = Registries.ITEM.getId(offer.getSellItem().getItem()).getPath();
        double score = profitRatio(offer);
        score += personalityTradeBias(sellItemId);
        score += goalTradeBias(sellItemId);
        score += evaluateInvestment(offer);
        score += this.tradeSpecialOfferDetector.isSpecial(sellItemId) ? 0.2D : 0.0D;
        score += optimizeBatchTrade(offer, BATCH_MAX_SIZE) > 1 ? 0.15D : 0.0D;
        if (tradeCost(offer) > availableTradeBudget()) {
            score -= 5.0D;
        }
        if (this.tradeAutomationLevel <= 1) {
            score -= 2.0D;
        } else if (this.tradeAutomationLevel == TRADE_AUTO_MIN && tradeCost(offer) > 8) {
            score -= 1.0D;
        }
        return score;
    }

    private double profitRatio(TradeOffer offer) {
        int cost = Math.max(1, tradeCost(offer));
        return (double) Math.max(0, offer.getSellItem().getCount()) / (double) cost;
    }

    private int tradeCost(TradeOffer offer) {
        if (offer == null) {
            return 0;
        }
        return Math.max(0, offer.getDisplayedFirstBuyItem().getCount())
            + Math.max(0, offer.getSecondBuyItem().map(net.minecraft.village.TradedItem::itemStack).map(ItemStack::getCount).orElse(0));
    }

    private int availableTradeBudget() {
        int emeralds = this.inventoryController.countExactTarget("emerald");
        int reserve = Math.max(EMERGENCY_RESERVE, EMERALD_RESERVE_MIN);
        return Math.max(0, Math.min(this.sessionBudget, emeralds - reserve));
    }

    private double personalityTradeBias(String itemId) {
        String normalizedItem = normalizeItem(itemId);
        return switch (this.activeTradePersonality == null ? PersonalityType.CURIOUS : this.activeTradePersonality) {
            case BRAVE -> normalizedItem.contains("sword") || normalizedItem.contains("axe") || normalizedItem.contains("armor") ? 0.25D : 0.0D;
            case CAUTIOUS -> normalizedItem.contains("shield") || normalizedItem.contains("totem") || normalizedItem.contains("golden_apple") ? 0.25D : -0.05D;
            case LOYAL -> normalizedItem.contains("bread") || normalizedItem.contains("torch") || normalizedItem.contains("bucket") ? 0.15D : 0.0D;
            case CURIOUS -> this.tradeSpecialOfferDetector.isSpecial(normalizedItem) || normalizedItem.contains("map") || normalizedItem.contains("book") ? 0.2D : 0.05D;
        };
    }

    private double goalTradeBias(String itemId) {
        String normalizedItem = normalizeItem(itemId);
        TradeGoalSetter.TradeGoal goal = this.tradeGoalSetter.currentGoal().orElse(null);
        if (goal == null) {
            return 0.0D;
        }
        return normalizedItem.equals(goal.target()) ? GOAL_TRADE_BONUS : 0.0D;
    }

    private void syncTradeStrategyContext(CompanionEntity companion) {
        if (companion == null) {
            return;
        }
        this.activeTradePersonality = companion.getOperationalPersonalityType();
        AutonomyLevel autonomy = companion.getBehaviorSettings().getAutonomy();
        int targetLevel = switch (autonomy == null ? AutonomyLevel.INDEPENDENT : autonomy) {
            case CLOSE_SUPPORT -> 1;
            case BALANCED -> 3;
            case INDEPENDENT -> TRADE_FULL_AUTO;
        };
        setTradeAutomationLevel(targetLevel);
        if (this.sessionBudget < EMERGENCY_RESERVE) {
            this.sessionBudget = Math.max(DEFAULT_SESSION_BUDGET, this.inventoryController.countExactTarget("emerald"));
        }
        this.lastTradePersonalityStatus = applyPersonalityToTrade();
    }

    private String applyPersonalityToTrade() {
        PersonalityType personality = this.activeTradePersonality == null ? PersonalityType.CURIOUS : this.activeTradePersonality;
        int adjustedAutomation = this.tradeAutomationLevel;
        int adjustedBudget = Math.max(this.sessionBudget, DEFAULT_SESSION_BUDGET);
        switch (personality) {
            case BRAVE -> {
                adjustedAutomation = Math.max(adjustedAutomation, 3);
                adjustedBudget = Math.max(adjustedBudget, DEFAULT_SESSION_BUDGET + 8);
                if ("emerald".equals(normalizeItem(this.activeGoalItem))) {
                    setTradeGoal("diamond_sword", 1);
                }
            }
            case CAUTIOUS -> {
                adjustedAutomation = Math.max(1, adjustedAutomation - 1);
                adjustedBudget = Math.max(EMERGENCY_RESERVE, adjustedBudget - 4);
                if ("emerald".equals(normalizeItem(this.activeGoalItem))) {
                    setTradeGoal("shield", 1);
                }
            }
            case LOYAL -> {
                adjustedAutomation = Math.max(adjustedAutomation, TRADE_AUTO_MIN);
                adjustedBudget = Math.max(adjustedBudget, DEFAULT_SESSION_BUDGET);
                if ("emerald".equals(normalizeItem(this.activeGoalItem))) {
                    setTradeGoal("bread", 8);
                }
            }
            case CURIOUS -> {
                adjustedAutomation = Math.max(adjustedAutomation, TRADE_AUTO_MIN);
                adjustedBudget = Math.max(adjustedBudget, DEFAULT_SESSION_BUDGET + 4);
                if ("emerald".equals(normalizeItem(this.activeGoalItem))) {
                    setTradeGoal("enchanted_book", 1);
                }
            }
        }
        this.tradeAutomationLevel = Math.max(1, Math.min(TRADE_FULL_AUTO, adjustedAutomation));
        this.sessionBudget = Math.max(EMERGENCY_RESERVE, adjustedBudget);
        return "trade:personality:type="
            + personality.name().toLowerCase(Locale.ROOT)
            + ":automation="
            + this.tradeAutomationLevel
            + ":budget="
            + this.sessionBudget;
    }

    private boolean hasTradeInputItems(TradeOffer offer) {
        if (offer == null || isScam(offer)) {
            return false;
        }
        ItemStack firstBuy = offer.getDisplayedFirstBuyItem();
        if (firstBuy.isEmpty()) {
            return false;
        }
        String firstBuyId = Registries.ITEM.getId(firstBuy.getItem()).getPath();
        int firstAvailable = this.inventoryController.countExactTarget(firstBuyId);
        if ("emerald".equals(firstBuyId)) {
            firstAvailable = Math.max(0, firstAvailable - EMERALD_RESERVE_MIN);
        }
        if (firstAvailable < firstBuy.getCount()) {
            return false;
        }
        ItemStack secondBuy = offer.getSecondBuyItem().map(net.minecraft.village.TradedItem::itemStack).orElse(ItemStack.EMPTY);
        if (secondBuy.isEmpty()) {
            return !"emerald".equals(firstBuyId) || evaluateInvestment(offer) >= MIN_ROI;
        }
        String secondBuyId = Registries.ITEM.getId(secondBuy.getItem()).getPath();
        int secondAvailable = this.inventoryController.countExactTarget(secondBuyId);
        if ("emerald".equals(secondBuyId)) {
            secondAvailable = Math.max(0, secondAvailable - EMERALD_RESERVE_MIN);
        }
        return secondAvailable >= secondBuy.getCount();
    }

    private boolean executeTradeOffer(TradeOffer offer, MerchantEntity merchant) {
        if (offer == null || merchant == null || !hasTradeInputItems(offer)) {
            return false;
        }
        if (tradeCost(offer) > availableTradeBudget()) {
            this.lastTradeBudgetStatus = "trade:budget:blocked:cost=" + tradeCost(offer) + ":budget=" + availableTradeBudget();
            return false;
        }
        ItemStack firstBuy = offer.getDisplayedFirstBuyItem();
        ItemStack secondBuy = offer.getSecondBuyItem().map(net.minecraft.village.TradedItem::itemStack).orElse(ItemStack.EMPTY);
        List<ItemStack> firstInputs = this.inventoryController.extractMatchingStacks(
            Registries.ITEM.getId(firstBuy.getItem()).getPath(),
            firstBuy.getCount()
        );
        int removedFirst = firstInputs.stream().mapToInt(ItemStack::getCount).sum();
        if (removedFirst < firstBuy.getCount()) {
            firstInputs.forEach(this.inventoryController::returnStack);
            return false;
        }
        List<ItemStack> secondInputs = List.of();
        if (!secondBuy.isEmpty()) {
            secondInputs = this.inventoryController.extractMatchingStacks(
                Registries.ITEM.getId(secondBuy.getItem()).getPath(),
                secondBuy.getCount()
            );
            int removedSecond = secondInputs.stream().mapToInt(ItemStack::getCount).sum();
            if (removedSecond < secondBuy.getCount()) {
                firstInputs.forEach(this.inventoryController::returnStack);
                secondInputs.forEach(this.inventoryController::returnStack);
                return false;
            }
        }
        if (merchant instanceof VillagerEntity villager) {
            this.pendingTradeMerchantExperienceBefore = readVillagerExperience(villager);
            this.pendingTradeMerchantLevelBefore = Math.max(1, villager.getVillagerData().getLevel());
            this.pendingTradeMerchantUsesBefore = Math.max(0, offer.getUses());
            this.pendingTradeMerchantKey = merchantCacheKey(merchant.getBlockPos());
        } else {
            this.pendingTradeMerchantExperienceBefore = 0;
            this.pendingTradeMerchantLevelBefore = 1;
            this.pendingTradeMerchantUsesBefore = Math.max(0, offer.getUses());
            this.pendingTradeMerchantKey = "";
        }
        offer.use();
        if (merchant instanceof VillagerEntity villager) {
            applyVillagerTradeExperience(villager, offer);
            this.pendingTradeMerchantExperienceAfter = readVillagerExperience(villager);
            refreshVillagerLevel(villager);
        } else {
            this.pendingTradeMerchantExperienceAfter = 0;
        }
        this.inventoryController.add(offer.getSellItem().copy());
        this.sessionBudget = Math.max(EMERGENCY_RESERVE, this.sessionBudget - tradeCost(offer));
        return true;
    }

    private int optimizeBatchTrade(TradeOffer offer, int maxTimes) {
        if (offer == null || maxTimes <= 0) {
            return 0;
        }
        if (this.tradeAutomationLevel < 3) {
            return 1;
        }
        int usesRemaining = Math.max(0, offer.getMaxUses() - offer.getUses());
        if (usesRemaining <= 0) {
            return 0;
        }
        int budgetLimited = computeBatchTradeCount(availableTradeBudget(), Math.max(1, tradeCost(offer)), Math.min(maxTimes, usesRemaining));
        if (budgetLimited <= 0) {
            return 0;
        }
        int firstLimited = affordableTradesForInput(offer.getDisplayedFirstBuyItem());
        int secondLimited = affordableTradesForInput(offer.getSecondBuyItem().map(net.minecraft.village.TradedItem::itemStack).orElse(ItemStack.EMPTY));
        int freeStacks = Math.max(1, this.inventoryController.estimatedFreeCapacity());
        int outputPerTrade = Math.max(1, offer.getSellItem().getCount());
        int outputLimited = Math.max(1, (freeStacks * Math.max(1, offer.getSellItem().getMaxCount())) / outputPerTrade);
        int tradeCount = Math.min(
            budgetLimited,
            Math.min(firstLimited, Math.min(secondLimited, outputLimited))
        );
        return Math.max(1, Math.min(maxTimes, tradeCount));
    }

    private int affordableTradesForInput(ItemStack required) {
        if (required == null || required.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        String itemId = Registries.ITEM.getId(required.getItem()).getPath();
        int available = this.inventoryController.countExactTarget(itemId);
        if ("emerald".equals(itemId)) {
            available = Math.max(0, available - EMERALD_RESERVE_MIN);
        }
        return Math.max(0, available / Math.max(1, required.getCount()));
    }

    private String verifyTradeResult(TradeOffer offer, int prevCount) {
        if (offer == null) {
            return "trade:verify:failed:item=offer";
        }
        String sellItemId = Registries.ITEM.getId(offer.getSellItem().getItem()).getPath();
        int currentCount = this.inventoryController.countExactTarget(sellItemId);
        String realismStatus = tradeRealismVerificationStatus(offer);
        if (currentCount > Math.max(0, prevCount)) {
            return "trade:verify:success:item="
                + sellItemId
                + ":before="
                + Math.max(0, prevCount)
                + ":after="
                + currentCount
                + (realismStatus.isBlank() ? "" : ":" + realismStatus);
        }
        return "trade:verify:failed:item="
            + sellItemId
            + ":before="
            + Math.max(0, prevCount)
            + ":after="
            + currentCount
            + (realismStatus.isBlank() ? "" : ":" + realismStatus);
    }

    private boolean checkVillagerDistance(CompanionEntity companion, MerchantEntity merchant) {
        if (companion == null || merchant == null) {
            return false;
        }
        double maxDistanceSq = TRADE_RANGE * TRADE_RANGE;
        if (companion.squaredDistanceTo(merchant) <= maxDistanceSq) {
            this.activeTradeReapproachCount = 0;
            return true;
        }
        if (this.activeTradeReapproachCount >= MAX_REAPPROACH) {
            finishTradeSession(companion, false, "trade:merchant_out_of_range");
            return false;
        }
        this.activeTradeReapproachCount++;
        companion.getNavigation().startMovingTo(merchant, 1.0D);
        transitionTradeState(TradeActionState.APPROACHING, Math.max(0L, companion.getWorld().getTime()));
        companion.getBehaviorSettings().setLastWorkCycleSummary("trade:reapproach:" + this.activeTradeReapproachCount);
        return false;
    }

    private String calculateSessionProfit() {
        int emeraldsNow = this.inventoryController.countExactTarget("emerald");
        int delta = emeraldsNow - this.activeTradeSessionEmeraldStart;
        return "trade:session_profit:emerald_delta=" + delta + ":trades=" + this.activeTradeSessionCount;
    }

    private int sessionTradeLimit(CompanionEntity companion) {
        TradeHeroDiscountTracker.HeroDiscountStatus heroDiscount = detectHeroDiscount(companion);
        return heroDiscount.active()
            ? Math.max(MAX_TRADES_PER_SESSION, (int) Math.round(MAX_TRADES_PER_SESSION * HERO_TRADE_MULTIPLIER))
            : MAX_TRADES_PER_SESSION;
    }

    private TradeHeroDiscountTracker.HeroDiscountStatus detectHeroDiscount(CompanionEntity companion) {
        if (companion == null) {
            return this.tradeHeroDiscountTracker.trackHeroDiscount(false, 0L);
        }
        StatusEffectInstance heroEffect = companion.getStatusEffect(StatusEffects.HERO_OF_THE_VILLAGE);
        boolean active = heroEffect != null;
        long remaining = active ? Math.max(0L, heroEffect.getDuration()) : 0L;
        return this.tradeHeroDiscountTracker.trackHeroDiscount(active, remaining);
    }

    private void onMerchantTradeSuccess(
        CompanionEntity companion,
        MerchantEntity merchant,
        TradeOffer offer,
        long currentTick,
        String verifyStatus
    ) {
        if (merchant == null) {
            return;
        }
        String merchantKey = merchantCacheKey(merchant.getBlockPos());
        String runtimeKey = merchantRuntimeKey(merchant);
        this.merchantConsecutiveFailures.remove(runtimeKey);
        this.tradeMerchantRelationship.record(merchantKey, true);
        this.tradeMerchantRelationship.recordReputation(merchantKey, 3);
        this.professionTradeCounts.merge(merchantLabel(merchant), 1, Integer::sum);
        this.lastSuccessfulTradeTick = currentTick;
        saveTradeLocation(companion, merchant);
        String sellItem = offer == null ? "trade" : Registries.ITEM.getId(offer.getSellItem().getItem()).getPath();
        int emeraldDelta = this.inventoryController.countExactTarget("emerald") - this.activeTradeSessionEmeraldStart;
        updateTradeEmotion(companion, tradeProfitRateForEmotion(offer), emeraldDelta);
        if (!this.tradeRecords.isEmpty()) {
            learnFromTradeResult(this.tradeRecords.getLast());
        }
        emitTradeEvent(
            companion,
            "complete",
            Map.of(
                "merchant", merchantLabel(merchant),
                "item", sellItem,
                "result", verifyStatus
            )
        );
    }

    private void onMerchantTradeFailure(CompanionEntity companion, MerchantEntity merchant, String summary, long currentTick) {
        if (merchant == null) {
            return;
        }
        String merchantKey = merchantCacheKey(merchant.getBlockPos());
        String runtimeKey = merchantRuntimeKey(merchant);
        int failures = this.merchantConsecutiveFailures.merge(runtimeKey, 1, Integer::sum);
        this.tradeMerchantRelationship.record(merchantKey, false);
        this.tradeMerchantRelationship.recordReputation(merchantKey, -2);
        if (failures >= BLACKLIST_FAIL_THRESHOLD) {
            addToBlacklist(runtimeKey, currentTick);
        }
        updateTradeEmotion(companion, -0.2D, 0);
        this.lastTradeRecoveryStatus = recoverFromTradeFailure(summary);
        emitTradeEvent(
            companion,
            "failed",
            Map.of(
                "merchant", merchantLabel(merchant),
                "reason", normalizeItem(summary),
                "failures", Integer.toString(failures)
            )
        );
    }

    private void saveTradeLocation(CompanionEntity companion, MerchantEntity merchant) {
        if (companion == null || merchant == null) {
            return;
        }
        String profession = merchantLabel(merchant);
        String runtimeKey = merchantRuntimeKey(merchant);
        long currentTick = Math.max(0L, companion.getWorld().getTime());
        saveVillageLocation(merchant.getBlockPos(), countNearbyVillagers(companion, merchant.getBlockPos()), currentTick);
        this.tradeLocationRegistry.registerVillager(
            runtimeKey,
            merchant.getBlockPos(),
            profession,
            merchant instanceof VillagerEntity villager ? villager.getVillagerData().getLevel() : 1,
            currentTick
        );
        companion.getMemorySystem().rememberPointOfInterest(
            merchantPoiKind(),
            profession + "_merchant_" + TRADE_POI_EXPIRY_DAYS,
            merchant.getBlockPos(),
            currentTick
        );
    }

    private void saveVillageLocation(BlockPos villageCenter, int villagerCount, long currentTick) {
        if (villageCenter == null) {
            return;
        }
        String villageId = villageId(villageCenter);
        if (!this.villageCentersById.containsKey(villageId) && this.villageCentersById.size() >= VILLAGE_MEMORY_MAX) {
            String oldestVillage = this.villageLastVisitTick.entrySet().stream()
                .min(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(this.villageCentersById.keySet().stream().findFirst().orElse(null));
            if (oldestVillage != null) {
                this.villageCentersById.remove(oldestVillage);
                this.villageSizeById.remove(oldestVillage);
                this.villageLastVisitTick.remove(oldestVillage);
                this.villageNextVisitTick.remove(oldestVillage);
            }
        }
        this.villageCentersById.put(villageId, villageCenter.toImmutable());
        this.villageSizeById.put(villageId, Math.max(1, villagerCount));
        this.villageLastVisitTick.put(villageId, Math.max(0L, currentTick));
    }

    private int countNearbyVillagers(CompanionEntity companion, BlockPos villageCenter) {
        if (companion == null || companion.getWorld() == null || villageCenter == null) {
            return 1;
        }
        return Math.max(
            1,
            companion.getWorld()
                .getEntitiesByClass(
                    VillagerEntity.class,
                    new net.minecraft.util.math.Box(villageCenter).expand(16.0D),
                    VillagerEntity::isAlive
                )
                .size()
        );
    }

    private String villageId(BlockPos villageCenter) {
        if (villageCenter == null) {
            return "village_0_0_0";
        }
        return "village_" + villageCenter.getX() + "_" + villageCenter.getY() + "_" + villageCenter.getZ();
    }

    private void recordVillagePrice(String itemId, BlockPos merchantPos, int cost) {
        if (merchantPos == null || itemId == null || itemId.isBlank()) {
            return;
        }
        String villageId = villageId(merchantPos);
        this.villagePriceByItem.computeIfAbsent(normalizeItem(itemId), ignored -> new HashMap<>())
            .merge(villageId, Math.max(0, cost), Math::min);
    }

    private String scheduleVillageVisit(long currentTick) {
        String nextVillage = this.villageCentersById.entrySet().stream()
            .filter(entry -> currentTick - this.villageLastVisitTick.getOrDefault(entry.getKey(), Long.MIN_VALUE) >= RESTOCK_WAIT_TICKS)
            .min(Comparator.comparingLong(entry -> this.villageNextVisitTick.getOrDefault(entry.getKey(), 0L)))
            .map(Map.Entry::getKey)
            .orElse("");
        if (nextVillage.isBlank()) {
            this.scheduledVillageVisit = "";
            return "";
        }
        long nextVisitTick = Math.max(
            currentTick + this.tradeCalendar.getNextTradeWindow(currentTick),
            this.villageLastVisitTick.getOrDefault(nextVillage, currentTick) + VILLAGE_VISIT_INTERVAL_TICKS
        );
        this.villageNextVisitTick.put(nextVillage, nextVisitTick);
        this.scheduledVillageVisit = "trade:village_visit:id=" + nextVillage + ":eta=" + Math.max(0L, nextVisitTick - currentTick);
        return this.scheduledVillageVisit;
    }

    private String compareVillagePrices(String itemId) {
        Map<String, Integer> villagePrices = this.villagePriceByItem.getOrDefault(normalizeItem(itemId), Map.of());
        if (villagePrices.size() < MIN_VILLAGES_FOR_COMPARE) {
            return "";
        }
        Map.Entry<String, Integer> bestVillage = villagePrices.entrySet().stream()
            .min(Map.Entry.comparingByValue())
            .orElse(null);
        if (bestVillage == null) {
            return "";
        }
        BlockPos pos = this.villageCentersById.get(bestVillage.getKey());
        String posCode = pos == null ? "0,0,0" : pos.getX() + "," + pos.getY() + "," + pos.getZ();
        return "trade:village_price:item="
            + normalizeItem(itemId)
            + ":village="
            + bestVillage.getKey()
            + ":cost="
            + bestVillage.getValue()
            + ":pos="
            + posCode;
    }

    private String manageEmeraldReserve(int currentEmeralds) {
        if (currentEmeralds < EMERALD_RESERVE_MIN) {
            return "trade:reserve:state=low:emeralds=" + Math.max(0, currentEmeralds);
        }
        return "trade:reserve:state=healthy:emeralds=" + Math.max(0, currentEmeralds);
    }

    private double evaluateInvestment(TradeOffer offer) {
        if (offer == null) {
            return 0.0D;
        }
        String sellItemId = Registries.ITEM.getId(offer.getSellItem().getItem()).getPath();
        double itemValue = this.itemValueByItem.getOrDefault(normalizeItem(sellItemId), (double) offer.getSellItem().getCount());
        double cost = Math.max(1.0D, offer.getDisplayedFirstBuyItem().getCount() + offer.getSecondBuyItem().map(net.minecraft.village.TradedItem::count).orElse(0));
        return (itemValue - cost) / cost;
    }

    private void updateItemValueMap(long currentTick) {
        if (this.lastValueDbUpdateTick != Long.MIN_VALUE && currentTick - this.lastValueDbUpdateTick < VALUE_DB_UPDATE_INTERVAL) {
            return;
        }
        this.lastValueDbUpdateTick = currentTick;
        for (String itemId : this.bestPriceByItem.keySet()) {
            this.itemValueByItem.put(normalizeItem(itemId), Math.max(1.0D, this.tradeMarketPriceMemory.getAveragePrice(itemId)));
        }
        for (TradeProfitReport.TradeRecord record : this.tradeRecords) {
            double currentValue = this.itemValueByItem.getOrDefault(normalizeItem(record.itemId()), (double) record.sellPrice());
            this.itemValueByItem.put(
                normalizeItem(record.itemId()),
                (currentValue + Math.max(1.0D, record.buyPrice())) / 2.0D
            );
        }
    }

    private String detectTradeOpportunity(TradeOffer offer, String itemId, boolean rareItem) {
        if (offer == null) {
            return "";
        }
        double roi = evaluateInvestment(offer);
        if (roi >= OPPORTUNITY_THRESHOLD || rareItem || offer.getSpecialPrice() < 0) {
            return "trade:opportunity:item="
                + normalizeItem(itemId)
                + ":roi="
                + String.format(Locale.ROOT, "%.2f", Math.max(0.0D, roi))
                + ":rare="
                + rareItem;
        }
        return "";
    }

    public List<TradeProfitReport.TradeRecord> searchTradeHistory(java.util.function.Predicate<TradeProfitReport.TradeRecord> filter) {
        java.util.function.Predicate<TradeProfitReport.TradeRecord> safeFilter = filter == null ? record -> true : filter;
        return this.tradeRecords.stream()
            .filter(safeFilter)
            .limit(HISTORY_SEARCH_MAX)
            .toList();
    }

    private boolean isScam(TradeOffer offer) {
        if (offer == null) {
            return false;
        }
        double ratio = Math.max(1.0D, offer.getDisplayedFirstBuyItem().getCount() + offer.getSecondBuyItem().map(net.minecraft.village.TradedItem::count).orElse(0))
            / (double) Math.max(1, offer.getSellItem().getCount());
        return ratio > 3.0D;
    }

    private String adjustSeasonalStrategy(long gameDays) {
        String phase = gameDays <= 7L ? "early" : gameDays <= 21L ? "mid" : "late";
        return "trade:season:phase=" + phase + ":day=" + Math.max(0L, gameDays);
    }

    private String generateTradeReport(long currentTick) {
        if (this.lastWeeklyTradeReportTick != Long.MIN_VALUE
            && currentTick - this.lastWeeklyTradeReportTick < WEEKLY_REPORT_INTERVAL_TICKS) {
            return "";
        }
        this.lastWeeklyTradeReportTick = currentTick;
        TradeProfitReport.TradeRecord bestRecord = this.tradeRecords.stream()
            .max(Comparator.comparingInt(record -> record.sellPrice() - record.buyPrice()))
            .orElse(null);
        return "trade:weekly_report:trades="
            + this.totalTrades
            + ":net="
            + this.netEmeralds
            + ":villages="
            + this.villageCentersById.size()
            + ":best="
            + (bestRecord == null ? "none" : normalizeItem(bestRecord.itemId()));
    }

    private String guardTradeVillage(CompanionEntity companion, MerchantEntity merchant) {
        if (companion == null || merchant == null) {
            return "";
        }
        if (!(merchant instanceof VillagerEntity villager)) {
            return "";
        }
        String raidStatus = detectRaid(companion, villager.getBlockPos());
        if (!raidStatus.isBlank()) {
            this.lastTradeDefenseStatus = raidStatus;
            return raidStatus;
        }
        String protectStatus = protectVillager(companion, villager);
        if (!protectStatus.isBlank()) {
            this.lastTradeDefenseStatus = protectStatus;
            return protectStatus;
        }
        return "";
    }

    private String bootstrapVillageTrade(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        VillagerEntity villager = companion.getWorld()
            .getEntitiesByClass(
                VillagerEntity.class,
                companion.getBoundingBox().expand(JOB_SITE_PLACE_RANGE * 4.0D),
                candidate -> candidate != null && candidate.isAlive() && isUnassignedVillager(candidate)
            )
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
        if (villager == null) {
            return "";
        }
        String raidStatus = detectRaid(companion, villager.getBlockPos());
        if (!raidStatus.isBlank()) {
            return raidStatus;
        }
        String protectStatus = protectVillager(companion, villager);
        if (!protectStatus.isBlank()) {
            return protectStatus;
        }
        this.lastTradeProfessionStatus = assignVillagerProfession(companion, villager, desiredVillageProfession());
        return this.lastTradeProfessionStatus;
    }

    private String detectRaid(CompanionEntity companion, BlockPos anchor) {
        if (companion == null || anchor == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return "";
        }
        Optional<RaidWarningSystem.RaidAlert> alert = this.raidWarningSystem.checkRaidStatus(serverWorld, anchor);
        if (alert.isEmpty()) {
            return "";
        }
        RaiderEntity raider = serverWorld.getEntitiesByClass(
            RaiderEntity.class,
            new net.minecraft.util.math.Box(anchor).expand(RAID_DETECT_RANGE),
            RaiderEntity::isAlive
        ).stream()
            .sorted(Comparator.comparingDouble(entity -> entity.getBlockPos().getSquaredDistance(anchor)))
            .findFirst()
            .orElse(null);
        if (raider != null) {
            companion.setTarget(raider);
            companion.getNavigation().startMovingTo(raider, 1.15D);
            companion.getLookControl().lookAt(raider, (float) 30.0D, (float) 30.0D);
            companion.getBehaviorSettings().setRequestedCombatTarget("raider");
            companion.getBehaviorSettings().setRequestedCombatNearbyOnly(true);
        }
        RaidWarningSystem.RaidAlert raidAlert = alert.get();
        return "trade:raid:defense=active:wave="
            + raidAlert.wave()
            + ":raiders="
            + raidAlert.raidersRemaining()
            + ":priority="
            + String.format(Locale.ROOT, "%.2f", RAID_DEFENSE_PRIORITY);
    }

    private String protectVillager(CompanionEntity companion, VillagerEntity villager) {
        if (companion == null || villager == null || companion.getWorld() == null) {
            return "";
        }
        List<HostileEntity> hostiles = companion.getWorld().getEntitiesByClass(
            HostileEntity.class,
            new net.minecraft.util.math.Box(villager.getBlockPos()).expand(VILLAGER_PROTECT_RADIUS),
            hostile -> hostile != null && hostile.isAlive()
        );
        if (hostiles.isEmpty()) {
            return "";
        }
        HostileEntity nearestHostile = hostiles.stream()
            .min(Comparator.comparingDouble(hostile -> hostile.getBlockPos().getSquaredDistance(villager.getBlockPos())))
            .orElse(null);
        if (nearestHostile == null) {
            return "";
        }
        companion.setTarget(nearestHostile);
        companion.getNavigation().startMovingTo(nearestHostile, 1.15D);
        companion.getLookControl().lookAt(nearestHostile, (float) 30.0D, (float) 30.0D);
        companion.getBehaviorSettings().setRequestedCombatTarget(Registries.ENTITY_TYPE.getId(nearestHostile.getType()).getPath());
        companion.getBehaviorSettings().setRequestedCombatNearbyOnly(true);
        companion.swingHand(Hand.MAIN_HAND);
        return "trade:protect:merchant="
            + merchantCacheKey(villager.getBlockPos())
            + ":hostiles="
            + hostiles.size()
            + ":target="
            + Registries.ENTITY_TYPE.getId(nearestHostile.getType()).getPath()
            + ":priority="
            + String.format(Locale.ROOT, "%.2f", PROTECT_PRIORITY);
    }

    private String assignVillagerProfession(CompanionEntity companion, VillagerEntity villager, VillagerProfession targetProfession) {
        if (companion == null || villager == null || targetProfession == null || companion.getWorld() == null) {
            return "";
        }
        if (!isUnassignedVillager(villager)) {
            return "";
        }
        Block workstationBlock = resolveWorkstationBlock(targetProfession);
        if (workstationBlock == Blocks.AIR) {
            return "";
        }
        BlockPos placementPos = findWorkstationPlacementPos(companion, villager.getBlockPos(), workstationBlock);
        if (placementPos == null) {
            return "trade:profession_assignment:blocked:profession="
                + Registries.VILLAGER_PROFESSION.getId(targetProfession).getPath();
        }
        companion.getWorld().setBlockState(placementPos, workstationBlock.getDefaultState());
        companion.swingHand(Hand.MAIN_HAND);
        companion.getMemorySystem().rememberPointOfInterest(
            "workstation",
            Registries.VILLAGER_PROFESSION.getId(targetProfession).getPath(),
            placementPos,
            companion.getWorld().getTime()
        );
        return "trade:profession_assignment:profession="
            + Registries.VILLAGER_PROFESSION.getId(targetProfession).getPath()
            + ":pos="
            + placementPos.getX()
            + ","
            + placementPos.getY()
            + ","
            + placementPos.getZ();
    }

    private TradeOffer selectLevelUpInvestmentOffer(VillagerEntity villager) {
        if (villager == null || this.activeTradeOffers.isEmpty()) {
            this.lastTradeLevelInvestmentStatus = "";
            return null;
        }
        TradeOffer bestOffer = null;
        double bestRoi = Double.NEGATIVE_INFINITY;
        String bestStatus = "";
        for (TradeOffer offer : this.activeTradeOffers.subList(Math.max(0, this.activeTradeOfferIndex), this.activeTradeOffers.size())) {
            if (offer == null || offer.isDisabled() || !hasTradeInputItems(offer)) {
                continue;
            }
            double roi = levelUpInvestmentRoi(villager, offer);
            if (roi < LEVELUP_ROI_THRESHOLD) {
                continue;
            }
            if (roi > bestRoi) {
                bestRoi = roi;
                bestOffer = offer;
                bestStatus = "trade:levelup_invest:profession="
                    + merchantLabel(villager)
                    + ":level="
                    + villager.getVillagerData().getLevel()
                    + ":roi="
                    + String.format(Locale.ROOT, "%.2f", roi)
                    + ":cost="
                    + tradeCost(offer);
            }
        }
        this.lastTradeLevelInvestmentStatus = bestStatus;
        return bestOffer;
    }

    private double levelUpInvestmentRoi(VillagerEntity villager, TradeOffer offer) {
        if (villager == null || offer == null) {
            return 0.0D;
        }
        int level = Math.max(1, villager.getVillagerData().getLevel());
        int cost = Math.max(1, tradeCost(offer));
        double baseInvestment = evaluateInvestment(offer);
        double unlockPressure = level < 5 ? (6.0D - level) * 0.12D : 0.0D;
        double affordability = cost <= LEVELUP_INVESTMENT_MAX ? 0.12D : -0.08D;
        double professionBias = switch (merchantLabel(villager)) {
            case "librarian", "toolsmith", "weaponsmith", "armorer", "cleric" -> 0.18D;
            case "farmer", "fletcher", "butcher" -> 0.10D;
            default -> 0.04D;
        };
        return baseInvestment + unlockPressure + affordability + professionBias;
    }

    private VillagerProfession desiredVillageProfession() {
        if (this.inventoryController.countMatchingTarget("paper") >= 16 || this.inventoryController.countMatchingTarget("book") > 0) {
            return VillagerProfession.LIBRARIAN;
        }
        if (this.inventoryController.countMatchingTarget("wheat") >= 20
            || this.inventoryController.countMatchingTarget("carrot") >= 22
            || this.inventoryController.countMatchingTarget("potato") >= 26) {
            return VillagerProfession.FARMER;
        }
        if (this.inventoryController.countMatchingTarget("iron_ingot") >= 8) {
            return this.activeTradePersonality == PersonalityType.BRAVE ? VillagerProfession.WEAPONSMITH : VillagerProfession.TOOLSMITH;
        }
        if (this.inventoryController.countMatchingTarget("rotten_flesh") >= 24) {
            return VillagerProfession.CLERIC;
        }
        return switch (this.activeTradePersonality == null ? PersonalityType.CURIOUS : this.activeTradePersonality) {
            case BRAVE -> VillagerProfession.WEAPONSMITH;
            case CAUTIOUS -> VillagerProfession.ARMORER;
            case LOYAL -> VillagerProfession.FARMER;
            case CURIOUS -> VillagerProfession.LIBRARIAN;
        };
    }

    private boolean isUnassignedVillager(VillagerEntity villager) {
        if (villager == null) {
            return false;
        }
        String professionId = Registries.VILLAGER_PROFESSION.getId(villager.getVillagerData().getProfession()).getPath();
        return "none".equals(professionId);
    }

    private Block resolveWorkstationBlock(VillagerProfession profession) {
        if (profession == null) {
            return Blocks.AIR;
        }
        return switch (Registries.VILLAGER_PROFESSION.getId(profession).getPath()) {
            case "farmer" -> Blocks.COMPOSTER;
            case "librarian" -> Blocks.LECTERN;
            case "toolsmith" -> Blocks.SMITHING_TABLE;
            case "weaponsmith" -> Blocks.GRINDSTONE;
            case "armorer" -> Blocks.BLAST_FURNACE;
            case "cleric" -> Blocks.BREWING_STAND;
            case "butcher" -> Blocks.SMOKER;
            case "leatherworker" -> Blocks.CAULDRON;
            case "shepherd" -> Blocks.LOOM;
            case "fletcher" -> Blocks.FLETCHING_TABLE;
            case "cartographer" -> Blocks.CARTOGRAPHY_TABLE;
            case "mason" -> Blocks.STONECUTTER;
            case "fisherman" -> Blocks.BARREL;
            default -> Blocks.AIR;
        };
    }

    private BlockPos findWorkstationPlacementPos(CompanionEntity companion, BlockPos anchor, Block workstationBlock) {
        if (companion == null || anchor == null || workstationBlock == null || companion.getWorld() == null) {
            return null;
        }
        int radius = Math.max(1, (int) Math.round(JOB_SITE_PLACE_RANGE));
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                BlockPos candidate = anchor.add(dx, 0, dz);
                BlockState state = companion.getWorld().getBlockState(candidate);
                if (!state.isAir() && !state.isOf(workstationBlock)) {
                    continue;
                }
                if (companion.getWorld().getBlockState(candidate.down()).isAir()) {
                    continue;
                }
                return candidate.toImmutable();
            }
        }
        return null;
    }

    private void logTradeDebug(String phase, String detail) {
        AiCompanionMod.LOGGER.debug("trade_debug phase={} detail={}", normalizeItem(phase), normalizeItem(detail));
    }

    public void resetTradeData(boolean keepLocations) {
        this.bestPriceByItem.clear();
        this.priceHistoryByItem.clear();
        this.unavailableMerchantCache.clear();
        this.merchantConsecutiveFailures.clear();
        this.merchantBlacklistExpiry.clear();
        this.merchantSuccessfulTrades.clear();
        this.merchantAttemptedTrades.clear();
        this.professionTradeCounts.clear();
        this.ledgerEntries.clear();
        this.tradeRecords.clear();
        this.lastMerchantPosById.clear();
        this.recentTradeEvents.clear();
        this.villagePriceByItem.clear();
        this.itemValueByItem.clear();
        this.netEmeralds = 0;
        this.totalTrades = 0;
        this.lastTradeEvent = "";
        this.lastTradeContext = "";
        this.scheduledVillageVisit = "";
        if (!keepLocations) {
            this.villageCentersById.clear();
            this.villageSizeById.clear();
            this.villageLastVisitTick.clear();
            this.villageNextVisitTick.clear();
        }
    }

    private String tickTradeRealism(CompanionEntity companion, long currentTick) {
        updateItemValueMap(currentTick);
        String visitStatus = scheduleVillageVisit(currentTick);
        String reserveStatus = manageEmeraldReserve(this.inventoryController.countExactTarget("emerald"));
        String reportStatus = generateTradeReport(currentTick);
        String seasonStatus = adjustSeasonalStrategy(currentTick / DAY_TICKS);
        String produceStatus = autoProduceTradeGoods(currentTick);
        String alternativeStatus = compareTradeVsCollect(mostRequestedItem(this.requestCounts));
        String personalityStatus = this.lastTradePersonalityStatus;
        String defenseStatus = this.lastTradeDefenseStatus;
        String professionStatus = this.lastTradeProfessionStatus;
        String levelInvestmentStatus = this.lastTradeLevelInvestmentStatus;
        String compareStatus = this.bestPriceByItem.keySet().stream()
            .map(this::compareVillagePrices)
            .filter(status -> !status.isBlank())
            .findFirst()
            .orElse("");
        String realismStatus = firstNonBlank(
            reportStatus,
            defenseStatus,
            professionStatus,
            levelInvestmentStatus,
            visitStatus,
            produceStatus,
            alternativeStatus,
            personalityStatus,
            compareStatus,
            reserveStatus,
            seasonStatus
        );
        if (!realismStatus.isBlank()) {
            logTradeDebug("realism_tick", realismStatus);
        }
        this.lastTradeContext = buildTradeContextSummary(realismStatus);
        return realismStatus;
    }

    private String autoProduceTradeGoods(long currentTick) {
        if (this.lastProductionCheckTick != Long.MIN_VALUE && currentTick - this.lastProductionCheckTick < PRODUCTION_CHECK_INTERVAL) {
            return "";
        }
        this.lastProductionCheckTick = currentTick;
        int wheat = this.inventoryController.countMatchingTarget("wheat");
        int paper = this.inventoryController.countMatchingTarget("paper");
        int iron = this.inventoryController.countMatchingTarget("iron_ingot");
        if (wheat < 24 && this.farmingTaskController != null) {
            requestCommodity("wheat", 24 - wheat, "trade_production");
            this.lastAutoProduceStatus = "trade:produce:item=wheat:source=farming:deficit=" + Math.max(0, 24 - wheat);
            return this.lastAutoProduceStatus;
        }
        if (paper < 16 && this.farmingTaskController != null) {
            requestCommodity("paper", 16 - paper, "trade_production");
            this.lastAutoProduceStatus = "trade:produce:item=paper:source=farming:deficit=" + Math.max(0, 16 - paper);
            return this.lastAutoProduceStatus;
        }
        if (iron < 12 && this.utilityTaskController != null) {
            requestCommodity("iron_ingot", 12 - iron, "trade_production");
            this.lastAutoProduceStatus = "trade:produce:item=iron_ingot:source=utility:deficit=" + Math.max(0, 12 - iron);
            return this.lastAutoProduceStatus;
        }
        this.lastAutoProduceStatus = "";
        return "";
    }

    private String compareTradeVsCollect(String targetItem) {
        String normalizedTarget = normalizeItem(targetItem);
        if (normalizedTarget.isBlank() || "trade".equals(normalizedTarget)) {
            return "";
        }
        Optional<TradePriceRecord> bestPrice = getBestPrice(normalizedTarget);
        int owned = this.inventoryController.countMatchingTarget(normalizedTarget);
        boolean collectable = isFarmableTradeMaterial(normalizedTarget) || "paper".equals(normalizedTarget) || "iron_ingot".equals(normalizedTarget);
        String decision;
        if (!bestPrice.isPresent()) {
            decision = collectable ? "collect" : "trade";
        } else if (owned > 0) {
            decision = "hold";
        } else if (collectable && bestPrice.get().cost() > 8) {
            decision = "collect";
        } else {
            decision = "trade";
        }
        this.lastTradeAlternativeStatus = "trade:alternative:item=" + normalizedTarget + ":decision=" + decision;
        return this.lastTradeAlternativeStatus;
    }

    public void setTradeAutomationLevel(int level) {
        this.tradeAutomationLevel = Math.max(1, Math.min(TRADE_FULL_AUTO, level));
    }

    private String analyzePiglinBarterResult(List<ItemStack> received) {
        List<ItemStack> safeReceived = received == null ? List.of() : received;
        int valuable = 0;
        int junk = 0;
        for (ItemStack stack : safeReceived) {
            String itemId = stack == null || stack.isEmpty() ? "" : Registries.ITEM.getId(stack.getItem()).getPath();
            double value = this.itemValueByItem.getOrDefault(normalizeItem(itemId), (double) (stack == null ? 0 : stack.getCount()));
            if (value >= 2.0D || this.tradeSpecialOfferDetector.isSpecial(itemId)) {
                valuable++;
            } else {
                junk++;
            }
        }
        return "trade:piglin_analysis:valuable=" + valuable + ":junk=" + junk;
    }

    public void setTradeGoal(String goalType, int target) {
        String normalizedGoal = normalizeItem(goalType);
        String targetItem = "emerald_income".equals(normalizedGoal) ? "emerald" : normalizedGoal;
        this.activeGoalItem = targetItem;
        this.activeGoalEmeralds = Math.max(0, target);
        this.tradeGoalManager.setGoal(targetItem, target);
        this.tradeGoalSetter.setGoal(new TradeGoalSetter.TradeGoal(normalizedGoal, targetItem, Math.max(0, target), 0));
    }

    private void learnFromTradeResult(TradeProfitReport.TradeRecord record) {
        if (record == null) {
            return;
        }
        String itemId = normalizeItem(record.itemId());
        double currentValue = this.itemValueByItem.getOrDefault(itemId, (double) record.sellPrice());
        double targetValue = Math.max(1.0D, record.buyPrice());
        this.itemValueByItem.put(itemId, currentValue + (targetValue - currentValue) * TRADE_LEARN_RATE);
        this.tradeSkillTracker.addTradeExperience(Math.max(-1.0D, Math.min(1.0D, tradeProfitRate(record.buyPrice(), record.sellPrice()) / 100.0D)));
    }

    public void setSessionBudget(int maxEmeralds) {
        this.sessionBudget = Math.max(EMERGENCY_RESERVE, maxEmeralds);
    }

    private String recoverFromTradeFailure(String failureType) {
        String normalized = normalizeItem(failureType);
        String status = this.tradeFailureRecovery.emitCode(
            this.tradeFailureRecovery.recover(resolveFailureReason(normalized), normalized, this.activeGoalItem)
        );
        for (int depth = 1; depth < RECOVERY_DEPTH; depth++) {
            if (normalized.contains("merchant")) {
                this.scheduledVillageVisit = firstNonBlank(this.scheduledVillageVisit, scheduleVillageVisit(Math.max(0L, this.lastSuccessfulTradeTick)));
            } else if (normalized.contains("emerald")) {
                requestCommodity("emerald", EMERALD_RESERVE_MIN, "trade_recovery");
            } else if (normalized.contains("stock")) {
                autoProduceTradeGoods(Math.max(0L, this.lastSuccessfulTradeTick));
            }
        }
        this.lastTradeRecoveryStatus = status;
        return status;
    }

    private TradeFailureAnalyzer.TradeFailureReason resolveFailureReason(String normalizedFailure) {
        if (normalizedFailure.contains("merchant")) {
            return TradeFailureAnalyzer.TradeFailureReason.MERCHANT_GONE;
        }
        if (normalizedFailure.contains("stock")) {
            return TradeFailureAnalyzer.TradeFailureReason.NO_STOCK;
        }
        if (normalizedFailure.contains("emerald")) {
            return TradeFailureAnalyzer.TradeFailureReason.NO_EMERALDS;
        }
        if (normalizedFailure.contains("inventory")) {
            return TradeFailureAnalyzer.TradeFailureReason.INVENTORY_FULL;
        }
        if (normalizedFailure.contains("cooldown")) {
            return TradeFailureAnalyzer.TradeFailureReason.COOLDOWN;
        }
        return TradeFailureAnalyzer.TradeFailureReason.UNKNOWN;
    }

    private String trackVillagerMood(VillagerEntity villager) {
        if (villager == null) {
            return "";
        }
        long currentTick = Math.max(0L, villager.getWorld().getTime());
        if (this.lastMoodCheckTick != Long.MIN_VALUE && currentTick - this.lastMoodCheckTick < MOOD_CHECK_INTERVAL) {
            return "";
        }
        this.lastMoodCheckTick = currentTick;
        String merchantKey = merchantCacheKey(villager.getBlockPos());
        String mood = villager.getVillagerData().getLevel() >= 4
            ? "confident"
            : this.tradeMerchantRelationship.getReputation(merchantKey) >= 40 ? "friendly" : "neutral";
        this.villagerMoodByMerchant.put(merchantKey, mood);
        return "trade:villager_mood:merchant=" + merchantKey + ":mood=" + mood;
    }

    private String preventVillagerWander(VillagerEntity villager) {
        if (villager == null) {
            return "";
        }
        TradeLocationRegistry.VillagerInfo previousInfo = this.tradeLocationRegistry.get(merchantRuntimeKey(villager));
        BlockPos previousPos = previousInfo == null ? null : previousInfo.pos();
        if (previousPos == null) {
            return "";
        }
        double moved = Math.sqrt(previousPos.getSquaredDistance(villager.getBlockPos()));
        if (moved <= VILLAGER_WANDER_LIMIT) {
            return "";
        }
        return "trade:villager_wander:merchant=" + merchantCacheKey(villager.getBlockPos()) + ":distance=" + String.format(Locale.ROOT, "%.1f", moved);
    }

    private void addToBlacklist(String merchantId, long currentTick) {
        String normalized = normalizeItem(merchantId);
        this.merchantBlacklistExpiry.put(normalized, Math.max(0L, currentTick) + BLACKLIST_EXPIRY_TICKS);
    }

    private boolean isBlacklisted(String merchantId, long currentTick) {
        String normalized = normalizeItem(merchantId);
        long expiry = this.merchantBlacklistExpiry.getOrDefault(normalized, 0L);
        if (expiry <= 0L) {
            return false;
        }
        if (expiry <= currentTick) {
            this.merchantBlacklistExpiry.remove(normalized);
            this.merchantConsecutiveFailures.remove(normalized);
            return false;
        }
        return true;
    }

    private String merchantRuntimeKey(MerchantEntity merchant) {
        if (merchant == null) {
            return "merchant";
        }
        return merchant.getUuid() == null ? merchantCacheKey(merchant.getBlockPos()) : merchant.getUuidAsString();
    }

    private double tradeProfitRateForEmotion(TradeOffer offer) {
        if (offer == null) {
            return 0.0D;
        }
        int input = offer.getDisplayedFirstBuyItem().getCount() + offer.getSecondBuyItem().map(net.minecraft.village.TradedItem::count).orElse(0);
        int output = offer.getSellItem().getCount();
        return input <= 0 ? 0.0D : ((double) output - input) / (double) input;
    }

    private String updateTradeEmotion(CompanionEntity companion, double profitRatio, int emeraldDelta) {
        if (companion == null || companion.getWorld() == null) {
            return this.lastTradeEmotion;
        }
        EmotionState emotionState = EmotionState.CALM;
        String emotionCode = "trade:emotion=calm";
        if (emeraldDelta >= JACKPOT_EMERALDS) {
            emotionState = EmotionState.EXCITED;
            emotionCode = "trade:emotion=excited";
        } else if (profitRatio >= GOOD_DEAL_RATIO) {
            emotionState = EmotionState.HAPPY;
            emotionCode = "trade:emotion=happy";
        } else if (profitRatio < 0.0D) {
            emotionState = EmotionState.SAD;
            emotionCode = "trade:emotion=annoyed";
        }
        companion.getEmotionController().requestTransition(emotionState, "trade_runtime", companion.getWorld().getTime());
        this.lastTradeEmotion = emotionCode;
        return emotionCode;
    }

    private String emitTradeEvent(CompanionEntity companion, String eventType, Map<String, String> data) {
        String normalizedEvent = normalizeItem(eventType);
        StringBuilder builder = new StringBuilder("trade:event:type=").append(normalizedEvent);
        Map<String, String> safeData = data == null ? Map.of() : data;
        safeData.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .forEach(entry -> builder
                .append(":")
                .append(normalizeItem(entry.getKey()))
                .append("=")
                .append(normalizeItem(entry.getValue())));
        String eventCode = builder.toString();
        this.lastTradeEvent = eventCode;
        this.recentTradeEvents.addFirst(eventCode);
        while (this.recentTradeEvents.size() > TRADE_LOG_MAX) {
            this.recentTradeEvents.removeLast();
        }
        this.tradeJournal.logEntry(normalizedEvent, eventCode, companion == null || companion.getWorld() == null ? 0L : companion.getWorld().getTime());
        if (companion != null && companion.getWorld() != null) {
            companion.getMemorySystem().record(
                MemoryEventType.ACTION_OUTCOME,
                eventCode,
                3,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
        }
        return eventCode;
    }

    private void refreshTradeStats(long currentTick) {
        Map<String, Object> stats = new LinkedHashMap<>();
        TradeProfitReport.TradeRecord bestRecord = this.tradeRecords.stream()
            .max(Comparator.comparingInt(record -> record.sellPrice() - record.buyPrice()))
            .orElse(null);
        stats.put("total_trades", this.totalTrades);
        stats.put("net_emeralds", this.netEmeralds);
        stats.put("best_deal", bestRecord == null ? "none" : bestRecord.itemId());
        stats.put("best_profit", bestRecord == null ? 0 : bestRecord.sellPrice() - bestRecord.buyPrice());
        stats.put("last_event", this.lastTradeEvent);
        stats.put("emotion", this.lastTradeEmotion);
        stats.put("state", this.tradeActionState.name().toLowerCase(Locale.ROOT));
        stats.put("profession_counts", new LinkedHashMap<>(this.professionTradeCounts));
        stats.put("updated_at", currentTick);
        this.cachedTradeStats = Map.copyOf(stats);
    }

    public Map<String, Object> getTradeStats(long currentTick) {
        long resolvedTick = Math.max(0L, currentTick);
        if (this.cachedTradeStats.isEmpty() || resolvedTick - this.lastStatsUpdateTick >= TRADE_STATS_UPDATE_INTERVAL) {
            this.lastStatsUpdateTick = resolvedTick;
            refreshTradeStats(resolvedTick);
        }
        return this.cachedTradeStats;
    }

    public Map<String, String> getTradeContextForDialogue() {
        Map<String, String> context = new LinkedHashMap<>();
        context.put("state", this.tradeActionState.name().toLowerCase(Locale.ROOT));
        context.put("balance", Integer.toString(currentBalance()));
        context.put("last_result", this.activeTradeSummary.isBlank() ? this.lastTradeContext : this.activeTradeSummary);
        context.put("last_event", this.lastTradeEvent.isBlank() ? "trade:event:type=none" : this.lastTradeEvent);
        context.put("emotion", this.lastTradeEmotion);
        context.put("automation", "trade:automation:level=" + this.tradeAutomationLevel);
        context.put("budget", this.lastTradeBudgetStatus.isBlank() ? "trade:budget:remaining=" + availableTradeBudget() : this.lastTradeBudgetStatus);
        context.put("alternative", this.lastTradeAlternativeStatus.isBlank() ? "trade:alternative:item=unknown:decision=hold" : this.lastTradeAlternativeStatus);
        context.put("recovery", this.lastTradeRecoveryStatus.isBlank() ? "trade:recovery:action=none:target=stable" : this.lastTradeRecoveryStatus);
        context.put("defense", this.lastTradeDefenseStatus.isBlank() ? "trade:defense:state=clear" : this.lastTradeDefenseStatus);
        context.put("profession", this.lastTradeProfessionStatus.isBlank() ? "trade:profession_assignment:state=idle" : this.lastTradeProfessionStatus);
        context.put("levelup", this.lastTradeLevelInvestmentStatus.isBlank() ? "trade:levelup_invest:state=idle" : this.lastTradeLevelInvestmentStatus);
        context.put("health", this.tradeFailureCount >= BLACKLIST_FAIL_THRESHOLD ? "trade:health:state=degraded" : "trade:health:state=healthy");
        return context;
    }

    private String performTradeHealthCheck(CompanionEntity companion) {
        long currentTick = companion == null || companion.getWorld() == null ? 0L : Math.max(0L, companion.getWorld().getTime());
        this.unavailableMerchantCache.entrySet().removeIf(entry -> entry.getValue() <= currentTick);
        this.merchantBlacklistExpiry.entrySet().removeIf(entry -> entry.getValue() <= currentTick);
        this.merchantConsecutiveFailures.entrySet().removeIf(entry -> !this.merchantBlacklistExpiry.containsKey(entry.getKey()) && entry.getValue() <= 0);
        if (this.activeTradeMerchantUuid != null && activeTradeMerchant(companion) == null && this.tradeActionState != TradeActionState.IDLE) {
            resetTradeSession();
            return "trade:health:state=degraded:reason=merchant_missing";
        }
        long lastTradeAge = this.lastSuccessfulTradeTick == Long.MIN_VALUE ? Long.MAX_VALUE : Math.max(0L, currentTick - this.lastSuccessfulTradeTick);
        return this.tradeSystemHealthCheck.check(
            this.totalTrades,
            this.tradeFailureCount,
            this.knownMerchantPositions.size(),
            lastTradeAge
        );
    }

    private String buildTradeContextSummary(String summary) {
        return "trade:context:state="
            + this.tradeActionState.name().toLowerCase(Locale.ROOT)
            + ":summary="
            + normalizeItem(summary)
            + ":balance="
            + currentBalance();
    }

    public void writeTradeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtCompound tradeNbt = new NbtCompound();
        tradeNbt.putInt("NetEmeralds", this.netEmeralds);
        tradeNbt.putInt("TotalTrades", this.totalTrades);
        tradeNbt.putInt("TradeFailureCount", this.tradeFailureCount);
        tradeNbt.putLong("LastSuccessfulTradeTick", this.lastSuccessfulTradeTick);
        tradeNbt.putString("LastTradeEvent", this.lastTradeEvent);
        tradeNbt.putString("LastTradeEmotion", this.lastTradeEmotion);
        tradeNbt.putString("LastTradeContext", this.lastTradeContext);
        NbtList eventList = new NbtList();
        int eventCount = 0;
        for (String event : this.recentTradeEvents) {
            if (eventCount >= TRADE_LOG_MAX) {
                break;
            }
            NbtCompound eventNbt = new NbtCompound();
            eventNbt.putString("Event", event);
            eventList.add(eventNbt);
            eventCount++;
        }
        tradeNbt.put("RecentEvents", eventList);
        NbtList blacklistList = new NbtList();
        for (Map.Entry<String, Long> entry : this.merchantBlacklistExpiry.entrySet()) {
            NbtCompound blacklistNbt = new NbtCompound();
            blacklistNbt.putString("Merchant", entry.getKey());
            blacklistNbt.putLong("Expiry", entry.getValue());
            blacklistNbt.putInt("Failures", this.merchantConsecutiveFailures.getOrDefault(entry.getKey(), 0));
            blacklistList.add(blacklistNbt);
        }
        tradeNbt.put("BlacklistedMerchants", blacklistList);
        NbtList locationList = new NbtList();
        for (Map.Entry<String, BlockPos> entry : this.lastMerchantPosById.entrySet()) {
            NbtCompound locationNbt = new NbtCompound();
            locationNbt.putString("Merchant", entry.getKey());
            locationNbt.putIntArray("Pos", new int[] {entry.getValue().getX(), entry.getValue().getY(), entry.getValue().getZ()});
            locationList.add(locationNbt);
        }
        tradeNbt.put("MerchantLocations", locationList);
        nbt.put(NBT_KEY_TRADE, tradeNbt);
    }

    public void readTradeNbt(NbtCompound nbt) {
        this.netEmeralds = 0;
        this.totalTrades = 0;
        this.tradeFailureCount = 0;
        this.lastSuccessfulTradeTick = Long.MIN_VALUE;
        this.lastTradeEvent = "";
        this.lastTradeEmotion = "trade:emotion=calm";
        this.lastTradeContext = "";
        this.recentTradeEvents.clear();
        this.merchantBlacklistExpiry.clear();
        this.merchantConsecutiveFailures.clear();
        this.lastMerchantPosById.clear();
        if (nbt == null || !nbt.contains(NBT_KEY_TRADE)) {
            return;
        }
        NbtCompound tradeNbt = nbt.getCompound(NBT_KEY_TRADE);
        this.netEmeralds = tradeNbt.getInt("NetEmeralds");
        this.totalTrades = tradeNbt.getInt("TotalTrades");
        this.tradeFailureCount = tradeNbt.getInt("TradeFailureCount");
        this.lastSuccessfulTradeTick = tradeNbt.getLong("LastSuccessfulTradeTick");
        this.lastTradeEvent = tradeNbt.getString("LastTradeEvent");
        this.lastTradeEmotion = tradeNbt.getString("LastTradeEmotion");
        this.lastTradeContext = tradeNbt.getString("LastTradeContext");
        NbtList eventList = tradeNbt.getList("RecentEvents", NbtElement.COMPOUND_TYPE);
        for (NbtElement element : eventList) {
            NbtCompound eventNbt = (NbtCompound) element;
            String event = eventNbt.getString("Event");
            if (!event.isBlank()) {
                this.recentTradeEvents.addLast(event);
            }
        }
        NbtList blacklistList = tradeNbt.getList("BlacklistedMerchants", NbtElement.COMPOUND_TYPE);
        for (NbtElement element : blacklistList) {
            NbtCompound blacklistNbt = (NbtCompound) element;
            String merchant = normalizeItem(blacklistNbt.getString("Merchant"));
            this.merchantBlacklistExpiry.put(merchant, blacklistNbt.getLong("Expiry"));
            this.merchantConsecutiveFailures.put(merchant, blacklistNbt.getInt("Failures"));
        }
        NbtList locationList = tradeNbt.getList("MerchantLocations", NbtElement.COMPOUND_TYPE);
        for (NbtElement element : locationList) {
            NbtCompound locationNbt = (NbtCompound) element;
            int[] pos = locationNbt.getIntArray("Pos");
            if (pos.length == 3) {
                this.lastMerchantPosById.put(locationNbt.getString("Merchant"), new BlockPos(pos[0], pos[1], pos[2]));
            }
        }
    }

    private boolean executePiglinBarter(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return false;
        }
        if (!"the_nether".equals(companion.getWorld().getRegistryKey().getValue().getPath())) {
            fail(companion, "trade:piglin:not_in_nether", "trade:piglin:not_in_nether");
            clear(companion);
            return true;
        }
        long currentTick = Math.max(0L, companion.getWorld().getTime());
        PiglinEntity piglin = activePiglin(companion);
        if (piglin == null) {
            piglin = companion.getWorld()
                .getEntitiesByClass(
                    PiglinEntity.class,
                    companion.getBoundingBox().expand(WANDERING_SCAN_RADIUS),
                    candidate -> candidate.isAlive() && candidate.isAdult() && companion.canSee(candidate)
                )
                .stream()
                .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
                .findFirst()
                .orElse(null);
            if (piglin != null) {
                this.activePiglinUuid = piglin.getUuid();
            }
        }
        if (piglin == null) {
            fail(companion, "trade:piglin:missing", "trade:piglin:missing");
            clear(companion);
            return true;
        }
        if (piglin.getTarget() == companion) {
            companion.setTarget(piglin);
            companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.COMBAT_SUPPORT);
            companion.getBehaviorSettings().setRequestedCombatTarget("piglin");
            companion.getBehaviorSettings().setRequestedCombatNearbyOnly(true);
            companion.getBehaviorSettings().setLastWorkCycleSummary("trade:piglin:hostile");
            resetPiglinBarterState();
            return true;
        }
        if (companion.squaredDistanceTo(piglin) > PIGLIN_APPROACH_DISTANCE * PIGLIN_APPROACH_DISTANCE) {
            companion.getNavigation().startMovingTo(piglin, 1.0D);
            companion.getBehaviorSettings().setLastWorkCycleSummary("trade:piglin:approach");
            return true;
        }
        if (!wearsGoldArmor(companion)) {
            companion.getBehaviorSettings().setLastDialogueReply(ResponseTemplateLoader.get("trade.piglin_warning", "dialogue:trade:piglin_warning"));
        }
        List<ItemEntity> barterOutputs = piglinBarterOutputs(companion, piglin);
        if (this.piglinBarterWaitUntil != Long.MIN_VALUE) {
            if (!barterOutputs.isEmpty()) {
                String result = collectPiglinBarterOutputs(companion, piglin, barterOutputs);
                boolean repeat = "repeat".equalsIgnoreCase(companion.getBehaviorSettings().getRequestedTradeTarget());
                if (repeat && this.inventoryController.countMatchingTarget("gold_ingot") > 0) {
                    this.piglinBarterWaitUntil = Long.MIN_VALUE;
                    this.piglinBarterRepeatCount++;
                    companion.getBehaviorSettings().setLastWorkCycleSummary("trade:piglin:repeat=" + this.piglinBarterRepeatCount + ":outputs=" + this.piglinBarterOutputCount);
                    return true;
                }
                companion.getBehaviorSettings().setLastWorkCycleSummary(result);
                companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                    true,
                    result,
                    "piglin_barter",
                    companion.getWorld().getTime()
                );
                updateTradeDialogueReply(companion, true, result);
                resetPiglinBarterState();
                clear(companion);
                return true;
            }
            if (currentTick < this.piglinBarterWaitUntil) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("trade:piglin:waiting");
                return true;
            }
            fail(companion, "trade:piglin:timeout", "trade:piglin:timeout");
            resetPiglinBarterState();
            clear(companion);
            return true;
        }
        List<ItemStack> goldStacks = this.inventoryController.extractMatchingStacks("gold_ingot", 1);
        int removedGold = goldStacks.stream().mapToInt(ItemStack::getCount).sum();
        if (removedGold <= 0) {
            fail(companion, "trade:piglin:no_gold", "trade:piglin:no_gold");
            resetPiglinBarterState();
            clear(companion);
            return true;
        }
        ItemStack offeredGold = new ItemStack(goldStacks.getFirst().getItem(), 1);
        ItemEntity itemEntity = new ItemEntity(companion.getWorld(), piglin.getX(), piglin.getEyeY(), piglin.getZ(), offeredGold);
        itemEntity.setPickupDelay(20);
        companion.getWorld().spawnEntity(itemEntity);
        companion.swingHand(Hand.MAIN_HAND);
        this.piglinBarterWaitUntil = currentTick + TradePiglinBartering.BARTER_WAIT_TICKS;
        companion.getBehaviorSettings().setLastWorkCycleSummary("trade:piglin:offered_gold");
        return true;
    }

    private PiglinEntity activePiglin(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null || this.activePiglinUuid == null) {
            return null;
        }
        return companion.getWorld()
            .getEntitiesByClass(PiglinEntity.class, companion.getBoundingBox().expand(WANDERING_SCAN_RADIUS), candidate -> candidate.isAlive() && this.activePiglinUuid.equals(candidate.getUuid()))
            .stream()
            .findFirst()
            .orElse(null);
    }

    private List<ItemEntity> piglinBarterOutputs(CompanionEntity companion, PiglinEntity piglin) {
        return companion.getWorld()
            .getEntitiesByClass(
                ItemEntity.class,
                piglin.getBoundingBox().expand(PIGLIN_APPROACH_DISTANCE),
                entity -> entity.isAlive()
                    && !entity.getStack().isEmpty()
                    && !"gold_ingot".equals(Registries.ITEM.getId(entity.getStack().getItem()).getPath())
            )
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .toList();
    }

    private String collectPiglinBarterOutputs(CompanionEntity companion, PiglinEntity piglin, List<ItemEntity> barterOutputs) {
        for (ItemEntity output : barterOutputs) {
            this.inventoryController.add(output.getStack().copy());
            this.piglinBarterOutputCount += Math.max(1, output.getStack().getCount());
            output.discard();
        }
        String result = firstNonBlank(
            analyzePiglinBarterResult(barterOutputs.stream().map(ItemEntity::getStack).toList()),
            this.tradePiglinBartering.emitCode("gold_ingot", barterOutputs.size())
        );
        emitTradeEvent(companion, "piglin_barter", Map.of("result", result, "outputs", Integer.toString(barterOutputs.size())));
        return result;
    }

    private boolean wearsGoldArmor(CompanionEntity companion) {
        return equipmentUsesGold(companion.getEquippedStack(net.minecraft.entity.EquipmentSlot.HEAD))
            || equipmentUsesGold(companion.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST))
            || equipmentUsesGold(companion.getEquippedStack(net.minecraft.entity.EquipmentSlot.LEGS))
            || equipmentUsesGold(companion.getEquippedStack(net.minecraft.entity.EquipmentSlot.FEET));
    }

    private boolean equipmentUsesGold(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return Registries.ITEM.getId(stack.getItem()).getPath().contains("gold");
    }

    private void resetPiglinBarterState() {
        this.activePiglinUuid = null;
        this.piglinBarterWaitUntil = Long.MIN_VALUE;
        this.piglinBarterRepeatCount = 0;
        this.piglinBarterOutputCount = 0;
    }

    String registerSupplyCandidate(String itemId, int quantity, String source) {
        String normalizedItem = normalizeItem(itemId);
        int safeQuantity = clampTradeQuantity(quantity);
        this.supplyCandidates.merge(normalizedItem, safeQuantity, Integer::sum);
        this.requestCounts.merge(normalizedItem, 1, Integer::sum);
        return "trade:supply:item=" + normalizedItem + ":count=" + this.supplyCandidates.get(normalizedItem) + ":source=" + normalizeItem(source);
    }

    String requestCommodity(String itemId, int quantity, String source) {
        String normalizedItem = normalizeItem(itemId);
        int safeQuantity = clampTradeQuantity(quantity);
        this.demandRequests.merge(normalizedItem, safeQuantity, Integer::sum);
        return "trade:demand:item=" + normalizedItem + ":count=" + this.demandRequests.get(normalizedItem) + ":source=" + normalizeItem(source);
    }

    int currentBalance() {
        return getBalance(this.ledgerEntries);
    }

    int currentErrorCount() {
        return Math.max(0, this.tradeFailureCount);
    }

    double lastTickRuntimeMs() {
        return this.lastTickRuntimeMs;
    }

    String emitIntegrationStatus() {
        String weakestMerchant = leastTrustedMerchant();
        return "trade:system:supply="
            + this.supplyCandidates.size()
            + ":demand="
            + this.demandRequests.size()
            + ":balance="
            + currentBalance()
            + ":trust="
            + (weakestMerchant.isBlank() ? 0 : merchantTrustPercent(weakestMerchant));
    }

    private List<String> currentProducts() {
        return this.tradeRecords.stream()
            .map(TradeProfitReport.TradeRecord::itemId)
            .distinct()
            .toList();
    }

    private MerchantEntity findNearbyMerchant(CompanionEntity companion, String target) {
        return companion.getWorld()
            .getEntitiesByClass(
                MerchantEntity.class,
                companion.getBoundingBox().expand(VILLAGER_SEARCH_RANGE),
                merchant -> merchant.isAlive()
                    && matchesTarget(merchant, target)
                    && companion.canSee(merchant)
                    && !isBlacklisted(merchantRuntimeKey(merchant), Math.max(0L, companion.getWorld().getTime()))
            )
            .stream()
            .sorted(
                Comparator
                    .comparingInt((MerchantEntity merchant) ->
                        target == null || target.isBlank() ? -merchantTrustPercent(merchantCacheKey(merchant.getBlockPos())) : 0
                    )
                    .thenComparingDouble(companion::squaredDistanceTo)
            )
            .findFirst()
            .orElse(null);
    }

    private boolean travelToKnownVillage(CompanionEntity companion, String action) {
        if (companion == null || companion.getWorld() == null) {
            return false;
        }
        BlockPos currentPos = companion.getBlockPos();
        BlockPos villagePos = this.villageCentersById.values().stream()
            .filter(pos -> pos != null)
            .min(Comparator.comparingDouble(currentPos::getSquaredDistance))
            .map(BlockPos::toImmutable)
            .orElse(null);
        if (villagePos == null || currentPos.isWithinDistance(villagePos, 10.0D)) {
            return false;
        }
        int hostileCount = countVisibleTradeTravelHostiles(companion, villagePos, TRADE_TRAVEL_HOSTILE_RANGE);
        boolean nightTravel = isNightTradeTime(companion.getWorld().getTime());
        boolean raidActive = hasTradeRaidAlert(companion, villagePos);
        int foodUnits = countTradeFoodUnits();
        double adjustedSpeed = adjustedTradeTravelSpeed(1.0D, hostileCount, nightTravel, raidActive, foodUnits);
        boolean started = companion.getNavigation().startMovingTo(villagePos.getX() + 0.5D, villagePos.getY(), villagePos.getZ() + 0.5D, adjustedSpeed);
        int etaSeconds = estimateTravelSeconds(currentPos, villagePos);
        String risk = tradeTravelRisk(hostileCount, nightTravel, raidActive, foodUnits);
        String status = started
            ? "trade:travel:action="
                + action
                + ":village="
                + villageId(villagePos)
                + ":eta="
                + etaSeconds
                + ":risk="
                + risk
                + ":night="
                + nightTravel
                + ":raid="
                + raidActive
                + ":hostiles="
                + hostileCount
                + ":food="
                + foodUnits
                + ":speed="
                + String.format(Locale.ROOT, "%.2f", adjustedSpeed)
            : "trade:travel:action="
                + action
                + ":village="
                + villageId(villagePos)
                + ":blocked=true"
                + ":risk="
                + risk
                + ":night="
                + nightTravel
                + ":raid="
                + raidActive
                + ":hostiles="
                + hostileCount;
        companion.getBehaviorSettings().setLastWorkCycleSummary(status);
        this.lastTradeContext = buildTradeContextSummary(status);
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, status, 1, Math.max(0L, companion.getWorld().getTime()), villagePos);
        return true;
    }

    private MerchantEntity findRequestedMerchant(CompanionEntity companion, String target) {
        if (isUuidTarget(target)) {
            return findMerchantByUuid(companion, target);
        }
        return findNearbyMerchant(companion, target);
    }

    private boolean matchesTarget(MerchantEntity merchant, String target) {
        if (target == null || target.isBlank()) {
            return true;
        }
        return merchant.getType().getTranslationKey().contains(target);
    }

    private MerchantEntity findMerchantByUuid(CompanionEntity companion, String target) {
        UUID uuid = parseUuid(target);
        if (uuid == null) {
            return null;
        }
        return companion.getWorld()
            .getEntitiesByClass(
                MerchantEntity.class,
                companion.getBoundingBox().expand(32.0D),
                merchant -> merchant.isAlive()
                    && uuid.equals(merchant.getUuid())
                    && companion.canSee(merchant)
                    && !isBlacklisted(merchantRuntimeKey(merchant), Math.max(0L, companion.getWorld().getTime()))
            )
            .stream()
            .findFirst()
            .orElse(null);
    }

    private boolean hasAvailableMerchant(CompanionEntity companion, String target) {
        UUID uuid = parseUuid(target);
        if (uuid == null) {
            return false;
        }
        long cachedUntil = this.unavailableMerchantCache.getOrDefault(uuid, 0L);
        if (cachedUntil > companion.getWorld().getTime()) {
            return false;
        }
        MerchantEntity merchant = findMerchantByUuid(companion, target);
        if (merchant == null) {
            this.unavailableMerchantCache.put(uuid, companion.getWorld().getTime() + DEAD_VILLAGER_CACHE_TTL);
            return false;
        }
        this.unavailableMerchantCache.remove(uuid);
        return true;
    }

    private boolean startTradeTravel(CompanionEntity companion, MerchantEntity merchant, String action, double speed) {
        if (companion == null || merchant == null || companion.getWorld() == null) {
            return false;
        }
        long currentTick = Math.max(0L, companion.getWorld().getTime());
        int hostileCount = countVisibleTradeTravelHostiles(companion, merchant.getBlockPos(), TRADE_TRAVEL_HOSTILE_RANGE);
        boolean nightTravel = isNightTradeTime(currentTick);
        boolean raidActive = merchant instanceof VillagerEntity villager && hasTradeRaidAlert(companion, villager.getBlockPos());
        int foodUnits = countTradeFoodUnits();
        double adjustedSpeed = adjustedTradeTravelSpeed(speed, hostileCount, nightTravel, raidActive, foodUnits);
        boolean started = companion.getNavigation().startMovingTo(merchant, adjustedSpeed);
        int etaSeconds = estimateTravelSeconds(companion.getBlockPos(), merchant.getBlockPos());
        String risk = tradeTravelRisk(hostileCount, nightTravel, raidActive, foodUnits);
        String status = started
            ? "trade:travel:action="
                + action
                + ":merchant="
                + merchant.getUuid()
                + ":eta="
                + etaSeconds
                + ":risk="
                + risk
                + ":night="
                + nightTravel
                + ":raid="
                + raidActive
                + ":food="
                + foodUnits
                + ":hostiles="
                + hostileCount
                + ":speed="
                + String.format(Locale.ROOT, "%.2f", adjustedSpeed)
            : "trade:travel:action="
                + action
                + ":merchant="
                + merchant.getUuid()
                + ":blocked=true"
                + ":risk="
                + risk
                + ":night="
                + nightTravel
                + ":raid="
                + raidActive
                + ":hostiles="
                + hostileCount;
        if (currentTick - this.lastTravelReportTick >= TRAVEL_REPORT_INTERVAL || !started) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(status);
            companion.getMemorySystem().record(MemoryEventType.OBSERVATION, status, 1, currentTick, merchant.getBlockPos());
            this.lastTravelReportTick = currentTick;
        }
        this.lastTradeContext = buildTradeContextSummary(status);
        return started;
    }

    private static int estimateTravelSeconds(BlockPos from, BlockPos to) {
        if (from == null || to == null) {
            return 0;
        }
        double distance = Math.sqrt(from.getSquaredDistance(to));
        return (int) Math.max(1L, Math.round(distance / BLOCKS_PER_SECOND));
    }

    private int countVisibleTradeTravelHostiles(CompanionEntity companion, BlockPos targetPos, double range) {
        if (companion == null || companion.getWorld() == null) {
            return 0;
        }
        return companion.getWorld().getEntitiesByClass(
            HostileEntity.class,
            companion.getBoundingBox().expand(range),
            hostile -> hostile != null
                && hostile.isAlive()
                && companion.canSee(hostile)
                && (targetPos == null || hostile.getBlockPos().isWithinDistance(targetPos, range))
        ).size();
    }

    private boolean hasTradeRaidAlert(CompanionEntity companion, BlockPos anchor) {
        if (companion == null || anchor == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return false;
        }
        return this.raidWarningSystem.checkRaidStatus(serverWorld, anchor).isPresent();
    }

    private int countTradeFoodUnits() {
        return this.inventoryController.countMatchingTarget("bread")
            + this.inventoryController.countMatchingTarget("cooked_beef")
            + this.inventoryController.countMatchingTarget("cooked_porkchop")
            + this.inventoryController.countMatchingTarget("cooked_chicken");
    }

    private static double adjustedTradeTravelSpeed(double baseSpeed, int hostileCount, boolean nightTravel, boolean raidActive, int foodUnits) {
        double adjusted = Math.max(0.60D, baseSpeed);
        if (raidActive) {
            return Math.max(adjusted, 1.05D);
        }
        if (hostileCount >= 3 || (nightTravel && foodUnits <= 0)) {
            return Math.min(adjusted, TRADE_TRAVEL_DANGER_SPEED);
        }
        if (hostileCount > 0 || nightTravel || foodUnits < EMERGENCY_RESERVE) {
            return Math.min(adjusted, TRADE_TRAVEL_CAUTION_SPEED);
        }
        return adjusted;
    }

    private static String tradeTravelRisk(int hostileCount, boolean nightTravel, boolean raidActive, int foodUnits) {
        if (raidActive || hostileCount >= 3 || (nightTravel && foodUnits <= 0)) {
            return "danger";
        }
        if (hostileCount > 0 || nightTravel || foodUnits < EMERALD_RESERVE_MIN) {
            return "caution";
        }
        return "steady";
    }

    private static boolean isNightTradeTime(long worldTime) {
        long normalized = Math.floorMod(worldTime, DAY_TICKS);
        return normalized >= 12000L && normalized <= 23000L;
    }

    private String merchantLabel(MerchantEntity merchant) {
        if (merchant instanceof VillagerEntity villager) {
            return Registries.VILLAGER_PROFESSION.getId(villager.getVillagerData().getProfession()).getPath();
        }
        return merchant.getType().getTranslationKey();
    }

    private String currentMerchantLevelStatus(MerchantEntity merchant, String merchantKey) {
        if (!(merchant instanceof VillagerEntity villager)) {
            return "";
        }
        int level = villager.getVillagerData().getLevel();
        boolean leveledUp = this.tradeMerchantLevelTracker.record(merchantKey, level);
        return leveledUp ? this.tradeMerchantLevelTracker.emitCode(merchantKey) : "";
    }

    private String tradeRealismVerificationStatus(TradeOffer offer) {
        if (offer == null) {
            return "";
        }
        int usesDelta = Math.max(0, offer.getUses() - this.pendingTradeMerchantUsesBefore);
        String usesStatus = "uses=" + Math.max(0, offer.getUses()) + "/" + Math.max(1, offer.getMaxUses());
        if (this.pendingTradeMerchantKey.isBlank()) {
            return usesStatus;
        }
        int xpGain = Math.max(0, this.pendingTradeMerchantExperienceAfter - this.pendingTradeMerchantExperienceBefore);
        int levelAfter = villagerLevelForExperience(this.pendingTradeMerchantExperienceAfter);
        long restockEta = offer.isDisabled() ? RESTOCK_WAIT_TICKS : 0L;
        return "xp_gain="
            + xpGain
            + ":level_before="
            + Math.max(1, this.pendingTradeMerchantLevelBefore)
            + ":level_after="
            + Math.max(this.pendingTradeMerchantLevelBefore, levelAfter)
            + ":uses_delta="
            + usesDelta
            + ":"
            + usesStatus
            + ":restock_eta="
            + restockEta;
    }

    private void applyVillagerTradeExperience(VillagerEntity villager, TradeOffer offer) {
        if (villager == null || offer == null) {
            return;
        }
        int before = readVillagerExperience(villager);
        int gained = merchantExperienceValue(offer);
        if (gained <= 0) {
            return;
        }
        writeVillagerExperience(villager, before + gained);
    }

    private int merchantExperienceValue(TradeOffer offer) {
        if (offer == null) {
            return 0;
        }
        for (String methodName : List.of("getMerchantExperience", "merchantExperience")) {
            try {
                java.lang.reflect.Method method = offer.getClass().getMethod(methodName);
                Object result = method.invoke(offer);
                if (result instanceof Number number) {
                    return Math.max(0, number.intValue());
                }
            } catch (ReflectiveOperationException ignored) {
                // Try the next compatible accessor.
            }
        }
        return 0;
    }

    private int readVillagerExperience(VillagerEntity villager) {
        if (villager == null) {
            return 0;
        }
        for (String methodName : List.of("getExperience", "getVillagerExperience")) {
            try {
                java.lang.reflect.Method method = villager.getClass().getMethod(methodName);
                Object result = method.invoke(villager);
                if (result instanceof Number number) {
                    return Math.max(0, number.intValue());
                }
            } catch (ReflectiveOperationException ignored) {
                // Fall through to alternative accessors.
            }
        }
        return 0;
    }

    private void writeVillagerExperience(VillagerEntity villager, int experience) {
        if (villager == null) {
            return;
        }
        for (String methodName : List.of("setExperience", "setVillagerExperience")) {
            try {
                java.lang.reflect.Method method = villager.getClass().getMethod(methodName, int.class);
                method.invoke(villager, Math.max(0, experience));
                return;
            } catch (ReflectiveOperationException ignored) {
                // Try the next compatible setter.
            }
        }
    }

    private void refreshVillagerLevel(VillagerEntity villager) {
        if (villager == null) {
            return;
        }
        int targetLevel = villagerLevelForExperience(readVillagerExperience(villager));
        if (targetLevel <= Math.max(1, villager.getVillagerData().getLevel())) {
            return;
        }
        try {
            java.lang.reflect.Method withLevel = villager.getVillagerData().getClass().getMethod("withLevel", int.class);
            Object updatedData = withLevel.invoke(villager.getVillagerData(), targetLevel);
            java.lang.reflect.Method setVillagerData = villager.getClass().getMethod("setVillagerData", villager.getVillagerData().getClass());
            setVillagerData.invoke(villager, updatedData);
        } catch (ReflectiveOperationException ignored) {
            return;
        }
        try {
            java.lang.reflect.Method refreshOffers = villager.getClass().getDeclaredMethod("fillRecipes");
            refreshOffers.setAccessible(true);
            refreshOffers.invoke(villager);
        } catch (ReflectiveOperationException ignored) {
            // Some mappings expose recipes through public refresh paths only.
        }
    }

    private int villagerLevelForExperience(int experience) {
        int safeExperience = Math.max(0, experience);
        if (safeExperience >= VILLAGER_XP_MASTER) {
            return 5;
        }
        if (safeExperience >= VILLAGER_XP_EXPERT) {
            return 4;
        }
        if (safeExperience >= VILLAGER_XP_JOURNEYMAN) {
            return 3;
        }
        if (safeExperience >= VILLAGER_XP_APPRENTICE) {
            return 2;
        }
        return 1;
    }

    String currentProfessionStrategyStatus(String profession, List<String> offerItems, int budget) {
        String normalizedProfession = profession == null ? "" : profession.toLowerCase(Locale.ROOT);
        return switch (normalizedProfession) {
            case "farmer" -> firstNonBlank(
                this.tradeStrategyFarmer.emitPlanCode(this.tradeStrategyFarmer.getFarmerStrategy(currentTradeInventory(this.activeTradeOffers))),
                this.tradeStrategyFarmer.strategyStatus(offerItems, budget)
            );
            case "librarian" -> firstNonBlank(
                this.tradeStrategyLibrarian.emitPlanCode(this.tradeStrategyLibrarian.getLibrarianStrategy(offerItems, budget)),
                this.tradeStrategyLibrarian.strategyStatus(offerItems, budget)
            );
            case "toolsmith" -> firstNonBlank(
                this.tradeStrategyToolsmith.emitPlanCode(this.tradeStrategyToolsmith.getSmithStrategy(currentToolMaterial(), offerItems)),
                this.tradeStrategyToolsmith.strategyStatus(offerItems, budget)
            );
            case "weaponsmith" -> firstNonBlank(
                this.tradeStrategyWeaponsmith.emitPlanCode(this.tradeStrategyWeaponsmith.getSmithStrategy(currentWeaponMaterial(), offerItems)),
                this.tradeStrategyWeaponsmith.strategyStatus(offerItems, budget)
            );
            case "armorer" -> firstNonBlank(
                this.tradeStrategyArmorer.emitPlanCode(this.tradeStrategyArmorer.getSmithStrategy(currentArmorMaterial(), offerItems)),
                this.tradeStrategyArmorer.strategyStatus(offerItems, budget)
            );
            case "cleric" -> firstNonBlank(
                this.tradeStrategyCleric.emitPlanCode(this.tradeStrategyCleric.getClericStrategy(offerItems)),
                this.tradeStrategyCleric.strategyStatus(offerItems, budget)
            );
            case "butcher" -> firstNonBlank(
                this.tradeStrategyButcher.getButcherStrategy(currentTradeInventory(this.activeTradeOffers)),
                this.tradeStrategyButcher.strategyStatus(offerItems, budget)
            );
            case "leatherworker" -> this.tradeStrategyLeatherworker.strategyStatus(offerItems, budget);
            case "shepherd" -> this.tradeStrategyShepherd.strategyStatus(offerItems, budget);
            case "fletcher" -> firstNonBlank(
                this.tradeStrategyFletcher.getFishermanStrategy(currentTradeInventory(this.activeTradeOffers)),
                this.tradeStrategyFletcher.getCartographerStrategy(currentTradeInventory(this.activeTradeOffers)),
                this.tradeStrategyFletcher.strategyStatus(offerItems, budget)
            );
            default -> "";
        };
    }

    private String currentWeaponMaterial() {
        if (this.inventoryController.countMatchingTarget("netherite_sword") > 0 || this.inventoryController.countMatchingTarget("netherite_axe") > 0) {
            return "netherite";
        }
        if (this.inventoryController.countMatchingTarget("diamond_sword") > 0 || this.inventoryController.countMatchingTarget("diamond_axe") > 0) {
            return "diamond";
        }
        if (this.inventoryController.countMatchingTarget("iron_sword") > 0 || this.inventoryController.countMatchingTarget("iron_axe") > 0) {
            return "iron";
        }
        if (this.inventoryController.countMatchingTarget("stone_sword") > 0 || this.inventoryController.countMatchingTarget("stone_axe") > 0) {
            return "stone";
        }
        return "wood";
    }

    private String currentToolMaterial() {
        if (this.inventoryController.countMatchingTarget("netherite_pickaxe") > 0) {
            return "netherite";
        }
        if (this.inventoryController.countMatchingTarget("diamond_pickaxe") > 0) {
            return "diamond";
        }
        if (this.inventoryController.countMatchingTarget("iron_pickaxe") > 0) {
            return "iron";
        }
        if (this.inventoryController.countMatchingTarget("stone_pickaxe") > 0) {
            return "stone";
        }
        return "wood";
    }

    private String currentArmorMaterial() {
        if (this.inventoryController.countMatchingTarget("netherite_chestplate") > 0) {
            return "netherite";
        }
        if (this.inventoryController.countMatchingTarget("diamond_chestplate") > 0) {
            return "diamond";
        }
        if (this.inventoryController.countMatchingTarget("iron_chestplate") > 0) {
            return "iron";
        }
        if (this.inventoryController.countMatchingTarget("chainmail_chestplate") > 0) {
            return "iron";
        }
        return "leather";
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private double tradeScore(TradeOffer offer) {
        int price = offer.getOriginalFirstBuyItem().getCount();
        int usesRemaining = Math.max(0, offer.getMaxUses() - offer.getUses());
        return usesRemaining + Math.max(0.0D, 8.0D - price) + Math.min(4.0D, offer.getSellItem().getCount() * 0.5D);
    }

    void recordTradePrice(String itemId, BlockPos merchantPos, int cost) {
        if (itemId == null || itemId.isBlank() || merchantPos == null) {
            return;
        }
        TradePriceRecord existing = this.bestPriceByItem.get(itemId);
        if (existing == null || isBetterPrice(cost, existing.cost())) {
            this.bestPriceByItem.put(itemId, new TradePriceRecord(merchantPos.toImmutable(), itemId, cost));
        }
        this.priceHistoryByItem.computeIfAbsent(itemId, ignored -> new ArrayList<>())
            .add(new MarketAnalyzer.PricePoint(cost, this.totalTrades));
        this.tradeMarketPriceMemory.recordPrice(itemId, cost, this.totalTrades);
        recordVillagePrice(itemId, merchantPos, cost);
    }

    void recordPrice(String merchantId, String item, int price) {
        if (merchantId == null || merchantId.isBlank() || item == null || item.isBlank()) {
            return;
        }
        this.bestPriceByItem.compute(item.toLowerCase(Locale.ROOT), (ignored, existing) -> {
            if (existing == null || price < existing.cost()) {
                BlockPos previousPos = this.lastMerchantPosById.getOrDefault(merchantId, BlockPos.ORIGIN);
                return new TradePriceRecord(previousPos.toImmutable(), item.toLowerCase(Locale.ROOT), Math.max(0, price));
            }
            return existing;
        });
        this.tradeMarketPriceMemory.recordPrice(item, price, this.totalTrades);
    }

    Optional<TradePriceRecord> getBestPrice(String item) {
        if (item == null || item.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(this.bestPriceByItem.get(item.toLowerCase(Locale.ROOT)));
    }

    private Map<String, Integer> currentTradeInventory(List<TradeOffer> offers) {
        Map<String, Integer> inventory = new HashMap<>();
        if (offers == null) {
            return inventory;
        }
        for (TradeOffer offer : offers) {
            String buyItem = Registries.ITEM.getId(offer.getOriginalFirstBuyItem().getItem()).getPath();
            inventory.merge(buyItem, offer.getOriginalFirstBuyItem().getCount(), Integer::sum);
            String sellItem = Registries.ITEM.getId(offer.getSellItem().getItem()).getPath();
            inventory.merge(sellItem, offer.getSellItem().getCount(), Integer::sum);
        }
        return inventory;
    }

    private List<MarketTradeOffer> marketOffersFor(String merchantId, List<TradeOffer> offers) {
        if (offers == null || offers.isEmpty()) {
            return List.of();
        }
        List<MarketTradeOffer> marketOffers = new ArrayList<>();
        for (TradeOffer offer : offers) {
            marketOffers.add(new MarketTradeOffer(
                Registries.ITEM.getId(offer.getSellItem().getItem()).getPath(),
                offer.getOriginalFirstBuyItem().getCount(),
                offer.getSellItem().getCount(),
                merchantId
            ));
        }
        return marketOffers;
    }

    private String updateMerchantLocation(CompanionEntity companion, String merchantId, String merchantType, BlockPos newPos) {
        BlockPos previous = this.lastMerchantPosById.put(merchantId, newPos.toImmutable());
        if (previous == null || !hasMerchantMoved(previous, newPos, MERCHANT_MOVE_THRESHOLD_BLOCKS)) {
            return "";
        }
        companion.getMemorySystem().rememberPointOfInterest(merchantPoiKind(), merchantPoiLabel(merchantType), newPos, companion.getWorld().getTime());
        return "trade:merchant_moved:id=" + merchantId + ":new_pos=" + newPos.getX() + "," + newPos.getY() + "," + newPos.getZ();
    }

    static boolean verifyMerchantOffersVisible(int visibleOfferCount) {
        return visibleOfferCount > 0;
    }

    static String tradeOutcomeKind(boolean success, String detail) {
        String normalizedCheck = detail == null ? "" : detail.toLowerCase();
        if (success && normalizedCheck.contains("offers")) {
            return "offers_visible";
        }
        if (success) {
            return "trade_completed";
        }
        String normalizedDetail = detail == null ? "" : detail.toLowerCase();
        if (normalizedDetail.contains("no matching nearby merchant")) {
            return "merchant_not_found";
        }
        if (normalizedDetail.contains("no visible trade offers")) {
            return "offers_not_visible";
        }
        if (normalizedDetail.contains("trade material")) {
            return "trade_material_missing";
        }
        return "trade_failed";
    }

    private void fail(CompanionEntity companion, String summary, String workSummary) {
        fail(companion, summary, workSummary, companion.getBlockPos());
    }

    private void fail(CompanionEntity companion, String summary, String workSummary, BlockPos pos) {
        if (companion != null
            && companion.getBehaviorSettings() != null
            && "piglin_barter".equalsIgnoreCase(companion.getBehaviorSettings().getRequestedTradeAction())) {
            resetPiglinBarterState();
        }
        String recoveryStatus = recoverFromTradeFailure(summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(workSummary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
            false,
            summary,
            tradeOutcomeKind(false, summary),
            companion.getWorld().getTime()
        );
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, summary, 2, companion.getWorld().getTime(), pos);
        updateTradeDialogueReply(companion, false, summary);
        if (!recoveryStatus.isBlank()) {
            companion.getMemorySystem().record(MemoryEventType.OBSERVATION, recoveryStatus, 1, companion.getWorld().getTime(), pos);
        }
        AiCompanionMod.LOGGER.info("Trade result: {}", summary);
    }

    private void updateTradeDialogueReply(CompanionEntity companion, boolean success, String summary) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return;
        }
        String normalizedSummary = summary == null ? "" : summary;
        String key;
        String fallback;
        if (success) {
            if (normalizedSummary.contains("trade:piglin")) {
                key = "trade.piglin_complete";
                fallback = "dialogue:trade:piglin_complete";
            } else {
            boolean summarize = this.activeTradeSessionCount > 1 || normalizedSummary.contains("session_profit") || normalizedSummary.contains("emerald_delta=");
            key = summarize ? "trade.summary" : "trade.complete";
            fallback = summarize ? "dialogue:trade:summary" : "dialogue:trade:complete";
            }
        } else if (normalizedSummary.contains("trade:piglin:not_in_nether")) {
            key = "trade.piglin_not_in_nether";
            fallback = "dialogue:trade:piglin_not_in_nether";
        } else if (normalizedSummary.contains("trade:piglin:no_gold")) {
            key = "trade.piglin_no_gold";
            fallback = "dialogue:trade:piglin_no_gold";
        } else if (normalizedSummary.contains("trade:piglin:missing")) {
            key = "trade.piglin_missing";
            fallback = "dialogue:trade:piglin_missing";
        } else if (normalizedSummary.contains("trade:piglin:timeout")) {
            key = "trade.piglin_timeout";
            fallback = "dialogue:trade:piglin_timeout";
        } else if (normalizedSummary.contains("merchant_not_found") || normalizedSummary.contains("merchant_lost")) {
            String target = normalizeItem(companion.getBehaviorSettings().getRequestedTradeTarget());
            if ("farmer".equals(target)) {
                key = "trade.no_farmer";
                fallback = "dialogue:trade:no_farmer";
            } else if ("librarian".equals(target)) {
                key = "trade.no_librarian";
                fallback = "dialogue:trade:no_librarian";
            } else if ("weaponsmith".equals(target)) {
                key = "trade.no_weaponsmith";
                fallback = "dialogue:trade:no_weaponsmith";
            } else {
                key = "trade.no_villager";
                fallback = "dialogue:trade:no_villager";
            }
        } else if (normalizedSummary.contains("no_material") || normalizedSummary.contains("none_executable") || normalizedSummary.contains("stock_depleted")) {
            key = "trade.no_materials";
            fallback = "dialogue:trade:no_materials";
        } else {
            return;
        }
        companion.getBehaviorSettings().setLastDialogueReply(ResponseTemplateLoader.get(key, fallback));
    }

    private void clear(CompanionEntity companion) {
        companion.getBehaviorSettings().setRequestedTradeAction("");
        companion.getBehaviorSettings().setRequestedTradeTarget("");
        resetPiglinBarterState();
        companion.getBehaviorSettings().setCurrentDirective(postTaskDirective(companion));
    }

    private void recordMerchantAttempt(String merchantKey, boolean success) {
        String normalizedKey = normalizeItem(merchantKey);
        this.merchantAttemptedTrades.merge(normalizedKey, 1, Integer::sum);
        if (success) {
            this.merchantSuccessfulTrades.merge(normalizedKey, 1, Integer::sum);
        }
    }

    private int merchantTrustPercent(String merchantKey) {
        String normalizedKey = normalizeItem(merchantKey);
        int attempts = this.merchantAttemptedTrades.getOrDefault(normalizedKey, 0);
        int successes = this.merchantSuccessfulTrades.getOrDefault(normalizedKey, 0);
        return computeTrustPercent(successes, Math.max(0, attempts - successes));
    }

    private String merchantTrustStatus(String merchantKey) {
        String normalizedKey = normalizeItem(merchantKey);
        if (this.merchantAttemptedTrades.getOrDefault(normalizedKey, 0) <= 0) {
            return "";
        }
        return merchantTrustStatusCode(normalizedKey, merchantTrustPercent(normalizedKey));
    }

    private String leastTrustedMerchant() {
        return this.merchantAttemptedTrades.keySet().stream()
            .min(Comparator.comparingInt(this::merchantTrustPercent))
            .orElse("");
    }

    private CompanionDirective postTaskDirective(CompanionEntity companion) {
        return companion.getBehaviorSettings().resolvePostTaskDirective(companion.getPerceptionSnapshot().isOwnerFarAway());
    }

    void recordIncome(int amount, String source, long tick) {
        this.ledgerEntries.add(new LedgerEntry(Math.max(0, amount), source == null ? "trade" : source, tick, true));
    }

    void recordExpense(int amount, String purpose, long tick) {
        this.ledgerEntries.add(new LedgerEntry(Math.max(0, amount), purpose == null ? "trade" : purpose, tick, false));
    }

    // ── Test-visible utility methods ────────────────────────────────────────

    static final java.util.Set<String> TRADE_JUNK_ITEMS = java.util.Set.of("glass_bottle", "bowl", "rotten_flesh", "poisonous_potato");
    static final java.util.Set<String> RARE_TRADE_PREFIXES = java.util.Set.of("enchanted_book", "diamond_", "netherite_");

    static boolean shouldQueueFarmForTrade(String material, int currentCount, int needed) {
        return isFarmableTradeMaterial(material) && currentCount < needed;
    }

    static String farmingTaskActionIdForTrade(boolean hasMatureCrops) {
        return hasMatureCrops ? "HARVEST_RIPE_CROPS" : "PLANT_CROPS";
    }

    static String farmingTradeQueueMessage(String material) {
        return "trade:farm_queue:" + material;
    }

    static boolean isFarmableTradeMaterial(String material) {
        if (material == null || material.isBlank()) return false;
        String norm = material.toLowerCase(java.util.Locale.ROOT);
        return norm.equals("wheat") || norm.equals("carrot") || norm.equals("potato") || norm.equals("beetroot");
    }

    static int tradeMaterialShortage(int currentCount, int needed) {
        return Math.max(0, needed - currentCount);
    }

    static boolean isBetterPrice(int newPrice, int oldPrice) {
        return newPrice < oldPrice;
    }

    static String tradePriceOutcomeKey(String item) {
        return "trade_price_" + (item == null ? "unknown" : item);
    }

    static boolean isStockAvailable(boolean depleted) {
        return !depleted;
    }

    static String stockDepletedStatusCode(String merchantType, String item) {
        return "trade:stock_depleted:" + merchantType + ":" + item;
    }

    static String merchantCacheKey(net.minecraft.util.math.BlockPos pos) {
        return pos.getX() + "_" + pos.getY() + "_" + pos.getZ();
    }

    static double tradeProfitRate(int costPerUnit, int salePerUnit) {
        if (costPerUnit <= 0) return 0.0D;
        return ((double)(salePerUnit - costPerUnit) / costPerUnit) * 100.0D;
    }

    static int computeBatchTradeCount(int available, int costPerUnit, int maxTrades) {
        if (costPerUnit <= 0) return 0;
        return Math.min(available / costPerUnit, maxTrades);
    }

    static boolean shouldBatchTrade(int available, int costPerUnit) {
        return available >= costPerUnit * 2;
    }

    static String tradeFailureDetailCode(boolean noStock, boolean wrongItem, boolean tooExpensive, boolean notEnoughEmeralds) {
        if (wrongItem) return "wrong_item";
        if (noStock) return "no_stock";
        if (tooExpensive) return "too_expensive";
        if (notEnoughEmeralds) return "not_enough_emeralds";
        return "unknown";
    }

    static String detailedTradeFailureStatusCode(String detail) {
        return "trade:failed:" + detail;
    }

    static boolean hasMerchantMoved(net.minecraft.util.math.BlockPos oldPos, net.minecraft.util.math.BlockPos newPos, int threshold) {
        return oldPos.getManhattanDistance(newPos) > threshold;
    }

    static String merchantPoiKind() {
        return "merchant";
    }

    static String merchantPoiLabel(String merchantType) {
        return (merchantType == null ? "unknown" : merchantType) + "_merchant";
    }

    static long estimateRestockEta(long lastRestockTick, long currentTick, long restockInterval) {
        long elapsed = currentTick - lastRestockTick;
        return Math.max(0L, lastRestockTick + restockInterval - currentTick);
    }

    static String restockEtaStatusCode(String cacheKey, long eta) {
        return "trade:restock_eta:" + cacheKey + ":" + eta;
    }

    static int computeEmeraldDeficit(int needed, int have) {
        return Math.max(0, needed - have);
    }

    static String emeraldPlanStatusCode(String item, int needed, int have) {
        return "trade:emerald_plan:" + item + ":need=" + needed + ":have=" + have;
    }

    static boolean canAffordTrade(int needed, int have) {
        return have >= needed;
    }

    static String mostRequestedItem(java.util.Map<String, Integer> requests) {
        return requests.entrySet().stream()
            .max(java.util.Comparator.comparingInt(java.util.Map.Entry::getValue))
            .map(java.util.Map.Entry::getKey)
            .orElse("");
    }

    static java.util.Map<String, Integer> incrementRequestCount(java.util.Map<String, Integer> counts, String item) {
        java.util.Map<String, Integer> copy = new java.util.LinkedHashMap<>(counts);
        copy.merge(item, 1, Integer::sum);
        return copy;
    }

    static String tradeItemPriorityStatusCode(String item, int priority) {
        return "trade:priority:" + item + ":" + priority;
    }

    static boolean isNewMerchant(net.minecraft.util.math.BlockPos pos, java.util.Set<?> known) {
        return !known.contains(pos);
    }

    static String offerScanSummary(java.util.List<String> offers) {
        return String.join(",", offers);
    }

    static String newMerchantStatusCode(String type, int offerCount) {
        return "trade:new_merchant:" + type + ":" + offerCount;
    }

    static boolean isTradeJunkItem(String item, java.util.Set<String> junkItems) {
        return junkItems.contains(item);
    }

    static int countJunkItems(java.util.Map<String, Integer> items, java.util.Set<String> junkItems) {
        return items.entrySet().stream()
            .filter(entry -> junkItems.contains(entry.getKey()))
            .mapToInt(java.util.Map.Entry::getValue)
            .sum();
    }

    static boolean isRareTradeOffer(String item, java.util.Set<String> rarePrefixes) {
        if (item == null) return false;
        return rarePrefixes.stream().anyMatch(item::startsWith);
    }

    static String rareOfferStatusCode(String item) {
        return "trade:rare_offer:" + item;
    }

    static String tradeStatsStatusCode(int totalTrades, int netEmeralds) {
        return "trade:stats:total=" + totalTrades + ":net_emeralds=" + netEmeralds;
    }

    static int updateNetEmeralds(int current, int delta) {
        return current + delta;
    }

    static boolean isEmeraldGoalReached(int current, int goal) {
        return current >= goal;
    }

    static String emeraldGoalStatusCode(int goal, int current) {
        return "trade:goal:emerald:" + goal + ":" + current;
    }

    static int computeTrustPercent(int successful, int total) {
        int attempts = Math.max(0, successful) + Math.max(0, total);
        if (attempts <= 0) {
            return 0;
        }
        return (int) Math.round((double) Math.max(0, successful) / attempts * 100.0D);
    }

    static boolean shouldExcludeMerchant(int trustPercent, int threshold) {
        return trustPercent < threshold;
    }

    static String merchantTrustStatusCode(String cacheKey, int trustPercent) {
        return "trade:trust:" + cacheKey + ":" + trustPercent;
    }

    static boolean needsMoreCropForTradeForTest(String cropType, int currentCount, int needed) {
        return currentCount < needed;
    }

    static String tradeFailureStatus(int failureCount) {
        if (failureCount >= 3) {
            return "trade:seek_other_villager";
        }
        return "trade:retry:" + failureCount;
    }

    static boolean shouldSeekOtherVillager(int failureCount) {
        return failureCount >= 3;
    }

    static Optional<TradePlan> findBestTrade(List<MarketTradeOffer> offers) {
        if (offers == null || offers.size() < 2) {
            return Optional.empty();
        }
        TradePlan bestPlan = null;
        for (MarketTradeOffer buy : offers) {
            for (MarketTradeOffer sell : offers) {
                if (!buy.item().equals(sell.item()) || buy == sell) {
                    continue;
                }
                int profit = sell.sellPrice() - buy.buyPrice() - TRADE_OVERHEAD;
                if (profit <= 0) {
                    continue;
                }
                if (bestPlan == null || profit > bestPlan.profit()) {
                    bestPlan = new TradePlan(buy, sell, profit);
                }
            }
        }
        return Optional.ofNullable(bestPlan);
    }

    static int getBalance(List<LedgerEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            return 0;
        }
        return entries.stream()
            .mapToInt(entry -> entry.income() ? entry.amount() : -entry.amount())
            .sum();
    }

    static int getDailyIncome(List<LedgerEntry> entries, long currentTick) {
        if (entries == null || entries.isEmpty()) {
            return 0;
        }
        long cutoff = currentTick - DAY_TICKS;
        return entries.stream()
            .filter(LedgerEntry::income)
            .filter(entry -> entry.tick() >= cutoff)
            .mapToInt(LedgerEntry::amount)
            .sum();
    }

    static String economyGrade(int balance) {
        if (balance >= WEALTHY_THRESHOLD) {
            return "WEALTHY";
        }
        if (balance >= STABLE_THRESHOLD) {
            return "STABLE";
        }
        return "POOR";
    }

    static String economyStatusCode(int balance, int dailyIncome) {
        return "economy:balance=" + balance + "emerald:income=" + dailyIncome + "/day:grade=" + economyGrade(balance);
    }

    static String activeTradeGoalStatus(String item, int targetEmeralds, int currentEmeralds) {
        if (currentEmeralds >= targetEmeralds) {
            return "trade:goal:complete:" + (item == null || item.isBlank() ? "goal" : item);
        }
        return "trade:goal:" + (item == null || item.isBlank() ? "goal" : item) + ":progress=" + currentEmeralds + "/" + targetEmeralds;
    }

    static Optional<String> generateReport(long lastReportTick, int balance, int dailyIncome, int totalTrades, long currentTick) {
        if (lastReportTick != Long.MIN_VALUE && currentTick - lastReportTick < REPORT_INTERVAL) {
            return Optional.empty();
        }
        return Optional.of("trade:report:balance=" + balance + ":income=" + dailyIncome + "/day:trades=" + totalTrades);
    }

    static double calculateFailureCost(int travelTicks, int missedEarnings) {
        return Math.max(0, missedEarnings) + Math.max(0, travelTicks) * 0.01D;
    }

    static String failureCostStatusCode(double cost) {
        return "trade:failure_cost:total=" + String.format(Locale.ROOT, "%.2f", Math.max(0.0D, cost));
    }

    static TradeAutomationLoop.TradeLoop updateTradeLoop(TradeAutomationLoop.TradeLoop loop, String itemId, String merchantId) {
        TradeAutomationLoop automationLoop = new TradeAutomationLoop();
        TradeAutomationLoop.TradeLoop base = loop;
        if (base == null || !base.merchantId().equals(merchantId)) {
            base = automationLoop.createLoop(itemId, itemId, merchantId);
        }
        return automationLoop.incrementCycle(base);
    }

    static String tradeAutomationStatus(String strategy, MarketAnalyzer.Trend trend, TradeRiskManager.RiskLevel risk, int cycleCount) {
        return "trade:auto:strategy=" + strategy
            + ":trend=" + trend.name().toLowerCase(Locale.ROOT)
            + ":risk=" + risk.name().toLowerCase(Locale.ROOT)
            + ":cycle=" + Math.max(0, cycleCount);
    }

    private boolean isUuidTarget(String target) {
        return parseUuid(target) != null;
    }

    private UUID parseUuid(String target) {
        if (target == null || target.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(target);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private int clampTradeQuantity(int quantity) {
        return Math.max(MIN_TRADE_QUANTITY, Math.min(MAX_TRADE_QUANTITY, quantity));
    }

    private String normalizeItem(String itemId) {
        return itemId == null || itemId.isBlank() ? "trade" : itemId.toLowerCase(Locale.ROOT);
    }

    private static Map<String, Integer> tradeNeeds(List<String> purchasePriority) {
        Map<String, Integer> needs = new HashMap<>();
        if (purchasePriority == null || purchasePriority.isEmpty()) {
            needs.put("emerald", DEFAULT_GOAL_EMERALDS);
            return needs;
        }
        for (int index = 0; index < purchasePriority.size(); index++) {
            needs.put(purchasePriority.get(index), Math.max(1, purchasePriority.size() - index));
        }
        return needs;
    }

}
