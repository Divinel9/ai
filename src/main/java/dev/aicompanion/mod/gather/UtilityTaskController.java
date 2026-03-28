package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.dialogue.RegistryLexicon;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.automation.AutoFisher;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.task.auto.AutoTorchPlacer;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.HorseEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.entity.projectile.thrown.PotionEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.BedBlock;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.component.type.JukeboxPlayableComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.inventory.Inventory;
import net.minecraft.state.property.Properties;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.EntityPose;
import net.minecraft.util.math.Vec3d;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.LightType;
import net.minecraft.world.RaycastContext;

public final class UtilityTaskController {
    private record SavedUtilityState(String action, String target, BlockPos stationPos, ItemStack[] materials, int progress, long interruptedAtTick) {}
    private record FoodChoice(String itemId, int hunger, double saturation, double score) {}
    private record ComfortStatus(BlockPos pos, String status) {}

    static final int SLEEP_SAFETY_RADIUS = 16;
    static final int RETURN_THRESHOLD = 6;
    static final int DEFAULT_LIGHT_RADIUS = 6;
    static final int FUEL_LOW_THRESHOLD = 3;
    static final long SLEEP_TIME = 12542L;
    static final int MAX_CONTROLLER_ERRORS = 10;
    static final long RECOVERY_INTERVAL = 600L;
    static final int HUNGER_EAT_THRESHOLD = 14;
    static final int CRITICAL_HUNGER = 6;
    static final int EAT_DURATION_TICKS = 32;
    static final long FOOD_CHECK_INTERVAL = 400L;
    static final int FOOD_LOW = 16;
    static final int FOOD_CRITICAL = 4;
    static final int RAW_FOOD_COOK_THRESHOLD = 8;
    static final double EMERGENCY_HEALTH_RATIO = 0.25D;
    static final double FLEE_HEALTH_RATIO = 0.3D;
    static final double FLEE_MOB_RANGE = 8.0D;
    static final double FLEE_SPEED = 1.3D;
    static final double FALL_HEIGHT_THRESHOLD = 4.0D;
    static final double SHIELD_RAISE_DISTANCE = 8.0D;
    static final int SHIELD_DURATION_TICKS = 40;
    static final double FIRE_RESPONSE_PRIORITY = 0.95D;
    static final double VOID_Y_THRESHOLD = 0.0D;
    static final int AIR_LOW_THRESHOLD = 50;
    static final int HEALING_POTION_MIN = 2;
    static final long POTION_CHECK_INTERVAL = 2400L;
    static final int SURVIVAL_TICK_INTERVAL = 10;
    static final double P_LAVA = 10.0D;
    static final double P_FALL = 9.0D;
    static final double P_MOB = 7.0D;
    static final double P_POISON = 5.0D;
    static final double P_HUNGER = 3.0D;
    static final long NIGHT_START_TIME = 13000L;
    static final long NIGHT_SCAN_INTERVAL = 60L;
    static final double NIGHT_WATCH_RADIUS = 16.0D;
    static final int KIT_FOOD = 16;
    static final int KIT_TORCHES = 32;
    static final int KIT_BUCKETS = 1;
    static final double EMERGENCY_FOOD_PRIORITY = 0.85D;
    static final int BUCKET_MIN = 1;
    static final int ARROW_MIN = 16;
    static final double NARROW_ESCAPE_RATIO = 0.1D;
    static final double SURVIVAL_LEARN_RATE = 0.2D;
    static final String NBT_KEY_SURVIVAL = "survival_data";
    static final long SURVIVAL_STATS_INTERVAL = 12000L;
    static final double SURVIVAL_ROUTINE_PRIORITY = 0.7D;
    static final long SURVIVAL_HEALTH_CHECK_INTERVAL = 6000L;
    static final long SURVIVAL_ROUTINE_INTERVAL = 200L;
    static final int DEATH_GOAL_TRIGGER = 3;
    static final double CLIFF_SCAN_RANGE = 2.0D;
    static final double CLIFF_HEIGHT = 3.0D;
    static final int AIR_WARNING = 50;
    static final int NETHER_LAVA_MARGIN = 2;
    static final int END_VOID_MARGIN = 2;
    static final int MIN_TORCHES_FOR_DANGER = 10;
    static final int MIN_FOOD_FOR_DANGER = 10;
    static final double DANGER_SPEED_MULT = 0.7D;
    static final double HP_CAUTION = 0.5D;
    static final double HP_EAT = 0.25D;
    static final double HP_FLEE = 0.1D;
    static final double CRITICAL_HP = 0.2D;
    static final double EMERGENCY_HP = 0.15D;
    static final double OXYGEN_WARNING = 0.5D;
    static final double OXYGEN_CRITICAL = 0.25D;
    static final double DEATH_AREA_COST = 100.0D;
    static final long DUSK_TIME = 12000L;
    static final int SHELTER_SIZE = 3;
    static final int MIN_FOOD_RESERVE = 5;
    static final int MIN_BLOCK_RESERVE = 16;
    static final int MIN_TORCH_RESERVE = 8;
    static final double SURVIVAL_DANGER_COST_MULT = 3.0D;
    static final double FREEZE_ESCAPE_PRIORITY = 0.8D;
    static final long TORCH_PLACE_DELAY_TICKS = 5L;
    static final int AUTO_TORCH_LIGHT_THRESHOLD = 4;
    static final int AUTO_TORCH_SPACING = 8;
    static final double DOOR_INTERACT_RANGE = 2.0D;
    static final long DOOR_AUTO_CLOSE_DELAY = 40L;
    static final double TRAPDOOR_RANGE = 2.0D;
    static final double LEVER_INTERACT_RANGE = 2.0D;
    static final long WATER_PLACE_DELAY_TICKS = 10L;
    static final long CAMPFIRE_COOK_TIME_TICKS = 600L;
    static final long COMFORT_ACTION_INTERVAL = 200L;
    static final int TORCH_MIN_STOCK = 32;
    static final String NBT_KEY_UTILITY = "utility_data";
    static final long UTILITY_STATS_INTERVAL = 2400L;
    static final long UTILITY_HEALTH_CHECK_INTERVAL = 6000L;
    static final long UTILITY_TICK_INTERVAL = 10L;
    static final long ARMOR_CHECK_INTERVAL = 600L;
    static final double DURABILITY_WARN_RATIO = 0.15D;
    static final double DURABILITY_STOP_RATIO = 0.05D;
    static final long DURABILITY_CHECK_INTERVAL = 200L;
    static final long RESPAWN_CHECK_INTERVAL = 6000L;
    static final int BED_SEARCH_RANGE = 16;
    static final double BED_SCAN_RADIUS = 32.0D;
    static final int FURNACE_INPUT_SLOT = 0;
    static final int FURNACE_FUEL_SLOT = 1;
    static final int FURNACE_OUTPUT_SLOT = 2;
    static final int MAX_UTILITY_RETRIES = 3;
    static final long RETRY_DELAY_TICKS = 60L;
    static final long BOBBER_CHECK_INTERVAL = 5L;
    static final long MAX_FISH_WAIT_TICKS = 1200L;
    static final long FISH_RECAST_DELAY = 40L;
    static final double FISHING_CAST_RANGE = 6.0D;
    static final double BLOCKS_PER_SECOND = 4.3D;
    static final long TRAVEL_REPORT_INTERVAL = 600L;

    private final InventoryController inventoryController;
    private final UtilitySubsystemIntegrator utilitySubIntegrator = new UtilitySubsystemIntegrator();
    private final FoodSelfSufficiency foodSelfSufficiency = new FoodSelfSufficiency();
    private final EquipmentManager equipmentManager = new EquipmentManager();
    private final NightRoutine nightRoutine = new NightRoutine();
    private final EmergencyKit emergencyKit = new EmergencyKit();
    private final SelfSufficiencyReport selfSufficiencyReport = new SelfSufficiencyReport();
    private final HealthRecoveryRoutine healthRecoveryRoutine = new HealthRecoveryRoutine();
    private final AutoEvacuation autoEvacuation = new AutoEvacuation();
    private final ResourceCycleManager resourceCycleManager = new ResourceCycleManager();
    private final NightRoutineController nightRoutineController = new NightRoutineController();
    private final EmergencyKitPreparer emergencyKitPreparer = new EmergencyKitPreparer();
    private final SelfSufficiencyReporter selfSufficiencyReporter = new SelfSufficiencyReporter();
    private final WeatherResponseController weatherResponseController = new WeatherResponseController();
    private final AutoSleepController autoSleepController = new AutoSleepController();
    private final InventoryOrganizer inventoryOrganizer = new InventoryOrganizer();
    private final UtilityFurnaceManager utilityFurnaceManager = new UtilityFurnaceManager();
    private final UtilityInteractionMemory utilityInteractionMemory = new UtilityInteractionMemory();
    private final UtilityJukeboxManager utilityJukeboxManager = new UtilityJukeboxManager();
    private final UtilityPoiAutoRegister utilityPoiAutoRegister = new UtilityPoiAutoRegister();
    private final UtilityFallbackFinder utilityFallbackFinder = new UtilityFallbackFinder();
    private final UtilityReturnNavigator utilityReturnNavigator = new UtilityReturnNavigator();
    private final UtilityChainExecutor utilityChainExecutor = new UtilityChainExecutor();
    private final UtilityBlockInteractor utilityBlockInteractor = new UtilityBlockInteractor();
    private final UtilityLightPlacer utilityLightPlacer = new UtilityLightPlacer();
    private final UtilityWeatherResponse utilityWeatherResponse = new UtilityWeatherResponse();
    private final UtilityEmergencyResponse utilityEmergencyResponse = new UtilityEmergencyResponse();
    private final UtilityEnchantController utilityEnchantController = new UtilityEnchantController();
    private final UtilityAnvilController utilityAnvilController = new UtilityAnvilController();
    private final UtilityBrewingController utilityBrewingController = new UtilityBrewingController();
    private final UtilityCraftingOptimizer utilityCraftingOptimizer = new UtilityCraftingOptimizer();
    private final UtilityChestOrganizer utilityChestOrganizer = new UtilityChestOrganizer();
    private final UtilityGrindstoneEvaluator utilityGrindstoneEvaluator = new UtilityGrindstoneEvaluator();
    private final UtilitySmithingPlanner utilitySmithingPlanner = new UtilitySmithingPlanner();
    private final UtilityStonecutterOptimizer utilityStonecutterOptimizer = new UtilityStonecutterOptimizer();
    private final UtilityLightingPlanner utilityLightingPlanner = new UtilityLightingPlanner();
    private final UtilityRepairAdvisor utilityRepairAdvisor = new UtilityRepairAdvisor();
    private final UtilitySignManager utilitySignManager = new UtilitySignManager();
    private final UtilityXpManager utilityXpManager = new UtilityXpManager();
    private final UtilityMapManager utilityMapManager = new UtilityMapManager();
    private final UtilityCompassManager utilityCompassManager = new UtilityCompassManager();
    private final UtilityClockManager utilityClockManager = new UtilityClockManager();
    private final UtilityEnderChestManager utilityEnderChestManager = new UtilityEnderChestManager();
    private final AutoTorchPlacer autoTorchPlacer = new AutoTorchPlacer();
    private final UtilityRedstoneRegistry utilityRedstoneRegistry = new UtilityRedstoneRegistry();
    private final UtilityDispenserController utilityDispenserController = new UtilityDispenserController();
    private final UtilityHopperManager utilityHopperManager = new UtilityHopperManager();
    private final UtilityPistonController utilityPistonController = new UtilityPistonController();
    private final UtilityRedstoneBuilder utilityRedstoneBuilder = new UtilityRedstoneBuilder();
    private final UtilityRoutinePlanner utilityRoutinePlanner = new UtilityRoutinePlanner();
    private final UtilityPriorityManager utilityPriorityManager = new UtilityPriorityManager();
    private final UtilitySystemCodec utilitySystemCodec = new UtilitySystemCodec();
    private final UtilityAlertSystem utilityAlertSystem = new UtilityAlertSystem();
    private final UtilitySettings utilitySettings = new UtilitySettings();
    private final UtilityHistory utilityHistory = new UtilityHistory();
    private final UtilityFailureReport utilityFailureReport = new UtilityFailureReport();
    private final UtilitySystemHealthCheck utilitySystemHealthCheck = new UtilitySystemHealthCheck();
    private final UtilityLearningTracker utilityLearningTracker = new UtilityLearningTracker();
    private final UtilityEventBus utilityEventBus = new UtilityEventBus();
    private final UtilitySystemManager utilitySystemManager = new UtilitySystemManager();
    private final UtilityReportGenerator utilityReportGenerator = new UtilityReportGenerator();
    private final UtilityBoatNavigation utilityBoatNavigation = new UtilityBoatNavigation();
    private final UtilityMinecartTransport utilityMinecartTransport = new UtilityMinecartTransport();
    private final UtilityBedColorManager utilityBedColorManager = new UtilityBedColorManager();
    private final UtilityRespawnAnchorManager utilityRespawnAnchorManager = new UtilityRespawnAnchorManager();
    private final UtilityCampfireCooking utilityCampfireCooking = new UtilityCampfireCooking();
    private final UtilityItemFrameOrganizer utilityItemFrameOrganizer = new UtilityItemFrameOrganizer();
    private final UtilityFlowerPotPlanner utilityFlowerPotPlanner = new UtilityFlowerPotPlanner();
    private final UtilityMaintenanceSchedule utilityMaintenanceSchedule = new UtilityMaintenanceSchedule();
    private final UtilityResourceBudget utilityResourceBudget = new UtilityResourceBudget();
    private final UtilityBatchProcessor utilityBatchProcessor = new UtilityBatchProcessor();
    private final UtilityAchievements utilityAchievements = new UtilityAchievements();
    private final UtilityFurnaceSelector utilityFurnaceSelector = new UtilityFurnaceSelector();
    private final UtilityCartographyManager utilityCartographyManager = new UtilityCartographyManager();
    private final UtilityFoodStorageManager utilityFoodStorageManager = new UtilityFoodStorageManager();
    private final UtilityFoodSharingController utilityFoodSharingController = new UtilityFoodSharingController();
    private final UtilityFoodQualityRanker utilityFoodQualityRanker = new UtilityFoodQualityRanker();
    private final UtilityFoodSlaughterDecider utilityFoodSlaughterDecider = new UtilityFoodSlaughterDecider();
    private final UtilityFoodEmergencySourcing utilityFoodEmergencySourcing = new UtilityFoodEmergencySourcing();
    private final UtilityFoodStockTarget utilityFoodStockTarget = new UtilityFoodStockTarget();
    private final FoodSecurityReporter foodSecurityReporter = new FoodSecurityReporter();
    private final UtilityBrewingAutoController utilityBrewingAutoController = new UtilityBrewingAutoController();
    private final UtilityXpController utilityXpController = new UtilityXpController();
    private final UtilityDeathPrevention utilityDeathPrevention = new UtilityDeathPrevention();
    private final UtilityRespawnPrep utilityRespawnPrep = new UtilityRespawnPrep();
    private final UtilityThirstSimulator utilityThirstSimulator = new UtilityThirstSimulator();
    private final UtilityTemperatureSimulator utilityTemperatureSimulator = new UtilityTemperatureSimulator();
    private final UtilityNightSurvival utilityNightSurvival = new UtilityNightSurvival();
    private final UtilityAutoEat utilityAutoEat = new UtilityAutoEat();
    private final UtilityResourceAlert utilityResourceAlert = new UtilityResourceAlert();
    private final UtilityDailyRoutine utilityDailyRoutine = new UtilityDailyRoutine();
    private final UtilityWeeklyPlanner utilityWeeklyPlanner = new UtilityWeeklyPlanner();
    private final UtilitySeasonAdapter utilitySeasonAdapter = new UtilitySeasonAdapter();
    private final UtilityMultiBaseManager utilityMultiBaseManager = new UtilityMultiBaseManager();
    private final UtilityExplorationChecklist utilityExplorationChecklist = new UtilityExplorationChecklist();
    private final UtilitySafeReturn utilitySafeReturn = new UtilitySafeReturn();
    private final UtilitySurvivalLearner utilitySurvivalLearner = new UtilitySurvivalLearner();
    private final UtilitySurvivalScorer utilitySurvivalScorer = new UtilitySurvivalScorer();
    private final UtilitySurvivalConfig utilitySurvivalConfig = new UtilitySurvivalConfig();
    private final UtilitySurvivalEventBus utilitySurvivalEventBus = new UtilitySurvivalEventBus();
    private final UtilitySurvivalManager utilitySurvivalManager = new UtilitySurvivalManager();
    private final UtilitySurvivalPotionStock utilitySurvivalPotionStock = new UtilitySurvivalPotionStock();
    private final UtilitySurvivalGoldenApple utilitySurvivalGoldenApple = new UtilitySurvivalGoldenApple();
    private final UtilitySurvivalTotemPriority utilitySurvivalTotemPriority = new UtilitySurvivalTotemPriority();
    private final UtilityShelterUrgencyScorer utilityShelterUrgencyScorer = new UtilityShelterUrgencyScorer();
    private final UtilitySurvivalHostileProtocol utilitySurvivalHostileProtocol = new UtilitySurvivalHostileProtocol();
    private final UtilitySurvivalDrowningPrevention utilitySurvivalDrowningPrevention = new UtilitySurvivalDrowningPrevention();
    private final UtilitySurvivalFallDamagePrevention utilitySurvivalFallDamagePrevention = new UtilitySurvivalFallDamagePrevention();
    private final UtilitySurvivalLavaResponse utilitySurvivalLavaResponse = new UtilitySurvivalLavaResponse();
    private final UtilitySurvivalFireResistance utilitySurvivalFireResistance = new UtilitySurvivalFireResistance();
    private final UtilitySurvivalPoisonResponse utilitySurvivalPoisonResponse = new UtilitySurvivalPoisonResponse();
    private final UtilitySurvivalWaterBucket utilitySurvivalWaterBucket = new UtilitySurvivalWaterBucket();
    private final UtilitySurvivalHungerResponse utilitySurvivalHungerResponse = new UtilitySurvivalHungerResponse();
    private final UtilitySurvivalRaidDefense utilitySurvivalRaidDefense = new UtilitySurvivalRaidDefense();
    private final UtilitySurvivalNetherKit utilitySurvivalNetherKit = new UtilitySurvivalNetherKit();
    private final UtilitySurvivalEndPrep utilitySurvivalEndPrep = new UtilitySurvivalEndPrep();
    private final UtilitySurvivalZombieSiege utilitySurvivalZombieSiege = new UtilitySurvivalZombieSiege();
    private final UtilitySurvivalSpiderAmbush utilitySurvivalSpiderAmbush = new UtilitySurvivalSpiderAmbush();
    private final UtilitySurvivalEndermanPrevention utilitySurvivalEndermanPrevention = new UtilitySurvivalEndermanPrevention();
    private final UtilitySurvivalBlazeDodge utilitySurvivalBlazeDodge = new UtilitySurvivalBlazeDodge();
    private final UtilitySurvivalGhastDeflect utilitySurvivalGhastDeflect = new UtilitySurvivalGhastDeflect();
    private final UtilitySurvivalWitherPrep utilitySurvivalWitherPrep = new UtilitySurvivalWitherPrep();
    private final UtilitySurvivalElderGuardianResponse utilitySurvivalElderGuardianResponse = new UtilitySurvivalElderGuardianResponse();
    private final UtilitySurvivalGuardianDodge utilitySurvivalGuardianDodge = new UtilitySurvivalGuardianDodge();
    private final UtilitySurvivalShulkerDodge utilitySurvivalShulkerDodge = new UtilitySurvivalShulkerDodge();
    private final UtilitySurvivalEvokerResponse utilitySurvivalEvokerResponse = new UtilitySurvivalEvokerResponse();
    private final UtilitySurvivalVindicatorResponse utilitySurvivalVindicatorResponse = new UtilitySurvivalVindicatorResponse();
    private final UtilitySurvivalPillagerResponse utilitySurvivalPillagerResponse = new UtilitySurvivalPillagerResponse();
    private final UtilitySurvivalRavagerResponse utilitySurvivalRavagerResponse = new UtilitySurvivalRavagerResponse();
    private final UtilitySurvivalPhantomResponse utilitySurvivalPhantomResponse = new UtilitySurvivalPhantomResponse();
    private final UtilitySurvivalHoglinResponse utilitySurvivalHoglinResponse = new UtilitySurvivalHoglinResponse();
    private final UtilitySurvivalPiglinManagement utilitySurvivalPiglinManagement = new UtilitySurvivalPiglinManagement();
    private final UtilitySurvivalMagmaCubeResponse utilitySurvivalMagmaCubeResponse = new UtilitySurvivalMagmaCubeResponse();
    private final UtilitySurvivalSlimeResponse utilitySurvivalSlimeResponse = new UtilitySurvivalSlimeResponse();
    private final UtilitySurvivalSilverfishSwarm utilitySurvivalSilverfishSwarm = new UtilitySurvivalSilverfishSwarm();
    private final UtilitySurvivalCaveSpiderPoison utilitySurvivalCaveSpiderPoison = new UtilitySurvivalCaveSpiderPoison();
    private final UtilitySurvivalWitchDodge utilitySurvivalWitchDodge = new UtilitySurvivalWitchDodge();
    private final UtilitySurvivalDrownedTrident utilitySurvivalDrownedTrident = new UtilitySurvivalDrownedTrident();
    private final UtilitySurvivalStraySlowness utilitySurvivalStraySlowness = new UtilitySurvivalStraySlowness();
    private final UtilitySurvivalHuskHunger utilitySurvivalHuskHunger = new UtilitySurvivalHuskHunger();
    private final UtilitySurvivalWardenStealth utilitySurvivalWardenStealth = new UtilitySurvivalWardenStealth();
    private final UtilitySurvivalArmorAlert utilitySurvivalArmorAlert = new UtilitySurvivalArmorAlert();
    private final UtilitySurvivalCreeperDistance utilitySurvivalCreeperDistance = new UtilitySurvivalCreeperDistance();
    private final UtilitySurvivalSkeletonDodge utilitySurvivalSkeletonDodge = new UtilitySurvivalSkeletonDodge();
    private final UtilitySurvivalEnderPearl utilitySurvivalEnderPearl = new UtilitySurvivalEnderPearl();
    private final UtilitySurvivalEvacuationRoute utilitySurvivalEvacuationRoute = new UtilitySurvivalEvacuationRoute();
    private final UtilitySurvivalSupplyChain utilitySurvivalSupplyChain = new UtilitySurvivalSupplyChain();
    private final UtilitySurvivalPerimeterTorch utilitySurvivalPerimeterTorch = new UtilitySurvivalPerimeterTorch();
    private final UtilitySurvivalStormShelter utilitySurvivalStormShelter = new UtilitySurvivalStormShelter();
    private final UtilitySurvivalFreezingResponse utilitySurvivalFreezingResponse = new UtilitySurvivalFreezingResponse();
    private final UtilitySurvivalSuffocationEscape utilitySurvivalSuffocationEscape = new UtilitySurvivalSuffocationEscape();
    private final UtilitySurvivalVoidPrevention utilitySurvivalVoidPrevention = new UtilitySurvivalVoidPrevention();
    private final UtilitySurvivalSwarmResponse utilitySurvivalSwarmResponse = new UtilitySurvivalSwarmResponse();
    private final UtilitySurvivalSkillTracker utilitySurvivalSkillTracker = new UtilitySurvivalSkillTracker();
    private final UtilitySurvivalBriefing utilitySurvivalBriefing = new UtilitySurvivalBriefing();
    private final UtilitySurvivalIntegratorTick utilitySurvivalIntegratorTick = new UtilitySurvivalIntegratorTick();
    private int utilityFailureCount;
    private FarmingTaskController farmingTaskController;
    private AnimalTaskController animalTaskController;
    private TradeTaskController tradeTaskController;
    private final java.util.Map<String, Integer> sharedResourceTable = new java.util.LinkedHashMap<>();
    private final java.util.Map<String, String> latestSystemReports = new java.util.LinkedHashMap<>();
    private final java.util.Map<String, Integer> systemErrorCounts = new java.util.LinkedHashMap<>();
    private String lastUtilityReport = "";
    private double lastTickRuntimeMs;
    private int survivalHungerEstimate = 20;
    private long lastFoodCheckTick = Long.MIN_VALUE;
    private long lastPotionCheckTick = Long.MIN_VALUE;
    private long lastSurvivalTick = Long.MIN_VALUE;
    private long lastHungerDecayTick = Long.MIN_VALUE;
    private long lastNightWatchTick = Long.MIN_VALUE;
    private long lastSurvivalRoutineTick = Long.MIN_VALUE;
    private long lastSurvivalHealthCheckTick = Long.MIN_VALUE;
    private long lastSurvivalStatsTick = Long.MIN_VALUE;
    private long lastSurvivalEventTick = Long.MIN_VALUE;
    private long shieldRaisedUntilTick = Long.MIN_VALUE;
    private final Map<String, Integer> survivalEventCounts = new LinkedHashMap<>();
    private final ArrayDeque<String> recentSurvivalEvents = new ArrayDeque<>();
    private final Map<String, Integer> survivalConsumableUses = new LinkedHashMap<>();
    private final Map<String, Double> survivalLearnedBias = new LinkedHashMap<>();
    private final Map<String, BlockPos> survivalHazardPositions = new LinkedHashMap<>();
    private Map<String, Object> cachedSurvivalStats = Map.of();
    private int survivalSuccessCount;
    private int survivalFailureCount;
    private String lastSurvivalPriority = "";
    private String lastNightRoutineStatus = "";
    private String lastNightWatchStatus = "";
    private String lastExplorationKitStatus = "";
    private String lastConsumableStockStatus = "";
    private String lastSurvivalEmotion = "";
    private String lastSurvivalHealthStatus = "";
    private String lastSurvivalRoutineStatus = "";
    private String lastCraftEmergencyFoodStatus = "";
    private String lastSurvivalGoalStatus = "";
    private String lastCliffStatus = "";
    private String lastAirStatus = "";
    private String lastFreezeStatus = "";
    private String lastDangerTravelStatus = "";
    private String lastEmergencyRouteStatus = "";
    private long lastUtilityExecutionTick = Long.MIN_VALUE;
    private long lastTorchPlaceTick = Long.MIN_VALUE;
    private long lastDoorInteractTick = Long.MIN_VALUE;
    private long lastWaterInteractTick = Long.MIN_VALUE;
    private long lastCampfireCookTick = Long.MIN_VALUE;
    private long lastUtilityStatsTick = Long.MIN_VALUE;
    private long lastUtilityHealthCheckTick = Long.MIN_VALUE;
    private long lastUtilityEventTick = Long.MIN_VALUE;
    private long lastArmorCheckTick = Long.MIN_VALUE;
    private long lastDurabilityCheckTick = Long.MIN_VALUE;
    private long lastRespawnCheckTick = Long.MIN_VALUE;
    private long lastToolSelectTick = Long.MIN_VALUE;
    private final java.util.Deque<String> recentUtilityEvents = new java.util.ArrayDeque<>();
    private final Map<String, Integer> utilityEventCounts = new LinkedHashMap<>();
    private final Map<String, Integer> utilityFailureByAction = new LinkedHashMap<>();
    private final Map<String, Integer> utilityRetryCounts = new LinkedHashMap<>();
    private final Map<String, BlockPos> utilityTrackedPositions = new LinkedHashMap<>();
    private final Map<BlockPos, Long> pendingDoorClosures = new LinkedHashMap<>();
    private Map<String, Object> cachedUtilityStats = Map.of();
    private String lastUtilityEmotion = "";
    private String lastUtilityHealthStatus = "";
    private String lastUtilityExecutionStatus = "";
    private String lastDurabilityStatus = "";
    private String lastRespawnStatus = "";
    private long lastTravelReportTick = Long.MIN_VALUE;
    private String lastToolStatus = "";
    private String lastFishingStatus = "";
    private String lastEatStatus = "";
    private long lastFishingCheckTick = Long.MIN_VALUE;
    private long lastFishingCastTick = Long.MIN_VALUE;
    private long lastFishingRecastTick = Long.MIN_VALUE;
    private long lastSleepCompletionTick = Long.MIN_VALUE;
    private long lastComfortActionTick = Long.MIN_VALUE;
    private int fishingCastCount;
    private int fishingCatchCount;
    private int dangerTravelCount;
    private int dangerTravelDamageCount;
    private int dangerTravelEscapeCount;
    private BlockPos fishingWaterPos;
    private SavedUtilityState savedUtilityState;

    public UtilityTaskController(InventoryController inventoryController) {
        this.inventoryController = inventoryController;
    }

    public void setFarmingTaskController(FarmingTaskController farmingTaskController) {
        this.farmingTaskController = farmingTaskController;
    }

    public void setAnimalTaskController(AnimalTaskController animalTaskController) {
        this.animalTaskController = animalTaskController;
    }

    public void setTradeTaskController(TradeTaskController tradeTaskController) {
        this.tradeTaskController = tradeTaskController;
    }

    public boolean startFishing(CompanionEntity companion, String targetHint) {
        if (companion == null || companion.getBehaviorSettings() == null || companion.getWorld() == null) {
            return false;
        }
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.UTILITY_ASSIST);
        companion.getBehaviorSettings().setRequestedUtilityAction("fish");
        String explicitTarget = parseUtilityTargetPos(targetHint) != null
            ? targetHint
            : (findNearbyFishableWater(companion) == null ? "" : formatPos(findNearbyFishableWater(companion)));
        companion.getBehaviorSettings().setRequestedUtilityTarget(explicitTarget);
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            explicitTarget.isBlank() ? "utility:fishing:queued" : "utility:fishing:queued:pos=" + explicitTarget
        );
        return true;
    }

    public boolean stopFishing(CompanionEntity companion, String reason) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return false;
        }
        boolean active = "fish".equals(companion.getBehaviorSettings().getRequestedUtilityAction())
            || "fishing".equals(companion.getBehaviorSettings().getRequestedUtilityAction())
            || (!this.lastFishingStatus.isBlank() && this.lastFishingStatus.startsWith("utility:fishing:"));
        if (!active) {
            return false;
        }
        resetFishingState(true);
        companion.getNavigation().stop();
        companion.getBehaviorSettings().setRequestedUtilityAction("");
        companion.getBehaviorSettings().setRequestedUtilityTarget("");
        companion.getBehaviorSettings().setCurrentDirective(companion.getBehaviorSettings().resolvePostTaskDirective(companion.getPerceptionSnapshot().isOwnerFarAway()));
        String safeReason = reason == null || reason.isBlank() ? "manual" : normalizeItem(reason);
        companion.getBehaviorSettings().setLastWorkCycleSummary("utility:fishing:stopped:reason=" + safeReason);
        return true;
    }

    public String fishingProgressStatus() {
        return "utility:fishing:progress:catches=" + Math.max(0, this.fishingCatchCount)
            + ":casts=" + Math.max(0, this.fishingCastCount)
            + ":status=" + normalizeItem(this.lastFishingStatus);
    }

    public boolean viewMap(CompanionEntity companion) {
        if (companion == null || companion.getBehaviorSettings() == null || companion.getWorld() == null) {
            return false;
        }
        boolean equipped = equipMainhandFromInventory(companion, "filled_map", 1)
            || equipMainhandFromInventory(companion, "map", 1);
        if (!equipped) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("utility:map:no_map");
            return false;
        }
        companion.swingHand(Hand.MAIN_HAND);
        this.utilityMapManager.trackExploration(companion.getBlockPos(), 0);
        int percent = this.utilityMapManager.getExplorationPercent(0);
        String status = "utility:map:view:percent=" + percent + ":pos=" + formatPos(companion.getBlockPos());
        this.lastUtilityExecutionStatus = status;
        rememberUtilityReport(status);
        companion.getBehaviorSettings().setLastWorkCycleSummary(status);
        return true;
    }

    private void tickViewMap(CompanionEntity companion) {
        if (viewMap(companion)) {
            completeUtilityAction(companion, "view_map", companion.getBehaviorSettings().getLastWorkCycleSummary(), companion.getBlockPos());
            return;
        }
        fail(companion, "utility:map:no_map", "utility:failed:no-map", companion.getBlockPos());
        clear(companion);
    }

    private void tickRaiseShield(CompanionEntity companion, long currentTick) {
        if (!equipOffhandFromInventory(companion, "shield", 1)) {
            fail(companion, "combat:no_shield", "utility:failed:no-shield", companion.getBlockPos());
            clear(companion);
            return;
        }
        companion.setCurrentHand(Hand.OFF_HAND);
        this.shieldRaisedUntilTick = Math.max(this.shieldRaisedUntilTick, currentTick + SHIELD_DURATION_TICKS);
        String status = "combat:shield:raised:manual";
        completeUtilityAction(companion, "raise_shield", status, companion.getBlockPos(), false);
    }

    private void tickLowerShield(CompanionEntity companion) {
        companion.clearActiveItem();
        this.shieldRaisedUntilTick = Long.MIN_VALUE;
        completeUtilityAction(companion, "lower_shield", "combat:shield:lowered", companion.getBlockPos());
    }

    private void tickThrowEnderPearl(CompanionEntity companion) {
        ItemStack pearlStack = this.inventoryController.extractUtilityItem(Items.ENDER_PEARL).orElse(ItemStack.EMPTY);
        if (pearlStack.isEmpty()) {
            fail(companion, "item:not_found:ender_pearl", "utility:failed:no-ender-pearl", companion.getBlockPos());
            clear(companion);
            return;
        }
        companion.equipStack(EquipmentSlot.MAINHAND, pearlStack.copy());
        EnderPearlEntity pearl = new EnderPearlEntity(companion.getWorld(), companion, pearlStack.copy());
        pearl.setPosition(companion.getX(), companion.getEyeY() - 0.1D, companion.getZ());
        pearl.setVelocity(companion, (float) companion.getPitch(), (float) companion.getYaw(), (float) 0.0D, (float) 1.5D, (float) 1.0D);
        companion.getWorld().spawnEntity(pearl);
        companion.swingHand(Hand.MAIN_HAND);
        companion.clearActiveItem();
        completeUtilityAction(companion, "throw_ender_pearl", "utility:throw:ender_pearl", companion.getBlockPos());
    }

    private void tickThrowSplashPotion(CompanionEntity companion) {
        List<ItemStack> extracted = this.inventoryController.extractMatchingStacks("splash_potion", 1);
        if (extracted.isEmpty()) {
            extracted = this.inventoryController.extractMatchingStacks("potion", 1);
        }
        if (extracted.isEmpty() || extracted.getFirst().isEmpty()) {
            fail(companion, "item:not_found:splash_potion", "utility:failed:no-splash-potion", companion.getBlockPos());
            clear(companion);
            return;
        }
        ItemStack potionStack = extracted.getFirst().copy();
        companion.equipStack(EquipmentSlot.MAINHAND, potionStack.copy());
        PotionEntity potion = new PotionEntity(companion.getWorld(), companion, potionStack.copy());
        potion.setPosition(companion.getX(), companion.getEyeY() - 0.1D, companion.getZ());
        potion.setVelocity(companion, (float) companion.getPitch(), (float) companion.getYaw(), (float) 0.0D, (float) 0.75D, (float) 1.0D);
        companion.getWorld().spawnEntity(potion);
        companion.swingHand(Hand.MAIN_HAND);
        companion.clearActiveItem();
        for (int index = 1; index < extracted.size(); index++) {
            this.inventoryController.returnStack(extracted.get(index));
        }
        completeUtilityAction(companion, "throw_splash_potion", "utility:throw:splash_potion", companion.getBlockPos());
    }

    public boolean viewCompass(CompanionEntity companion, BlockPos target, String targetType) {
        if (companion == null || companion.getBehaviorSettings() == null || companion.getWorld() == null || target == null) {
            return false;
        }
        if (!equipMainhandFromInventory(companion, "compass", 1)) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("utility:compass:no_compass");
            return false;
        }
        companion.swingHand(Hand.MAIN_HAND);
        String direction = this.utilityCompassManager.direction(companion.getBlockPos(), target);
        int distance = this.utilityCompassManager.distance(companion.getBlockPos(), target);
        String normalizedTarget = targetType == null || targetType.isBlank() ? "target" : normalizeItem(targetType);
        String status = "utility:compass:view:target=" + normalizedTarget
            + ":direction=" + direction
            + ":distance=" + distance
            + ":pos=" + formatPos(target);
        this.lastUtilityExecutionStatus = status;
        rememberUtilityReport(status);
        companion.getBehaviorSettings().setLastWorkCycleSummary(status);
        return true;
    }

    public void tick(CompanionEntity companion) {
        long startedAt = System.nanoTime();
        try {
            if (companion == null || companion.getWorld() == null || companion.getBehaviorSettings() == null) {
                return;
            }
            long currentTick = Math.max(0L, companion.getWorld().getTime());
            try {
                this.utilitySubIntegrator.tick(companion, currentTick);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[UtilityTaskController] Swallowed exception", e);
            }
            if (this.utilityFailureCount >= MAX_CONTROLLER_ERRORS && Math.floorMod(currentTick, RECOVERY_INTERVAL) != 0L) {
                return;
            }
            tickInternal(companion);
            tickSleepPose(companion, Math.max(0L, companion.getWorld().getTime()));
            if (this.utilityFailureCount > 0) {
                this.utilityFailureCount--;
            }
        } catch (Exception exception) {
            handleUtilityError(companion, "utility_tick", exception, companion == null ? null : companion.getBlockPos());
        } finally {
            this.lastTickRuntimeMs = Math.max(0.0D, (double) (System.nanoTime() - startedAt) / 1_000_000.0D);
        }
    }

    private void tickInternal(CompanionEntity companion) {
        CompanionDirective currentDirective = companion.getBehaviorSettings().getCurrentDirective();
        if (currentDirective != CompanionDirective.UTILITY_ASSIST && currentDirective != CompanionDirective.SURVIVAL_RECOVER) {
            return;
        }
        long currentTick = Math.max(0L, companion.getWorld().getTime());
        if (handlePlayerCommandInterrupt(companion, currentTick)) {
            return;
        }
        if ((this.lastUtilityExecutionTick == Long.MIN_VALUE || currentTick - this.lastUtilityExecutionTick >= UTILITY_TICK_INTERVAL)
            && tickUtilityExecution(companion, currentTick)) {
            this.lastUtilityExecutionTick = currentTick;
            return;
        }
        if (this.lastUtilityExecutionTick == Long.MIN_VALUE || currentTick - this.lastUtilityExecutionTick >= UTILITY_TICK_INTERVAL) {
            this.lastUtilityExecutionTick = currentTick;
        }
        if ((this.lastSurvivalTick == Long.MIN_VALUE || currentTick - this.lastSurvivalTick >= SURVIVAL_TICK_INTERVAL)
            && tickSurvival(companion, currentTick)) {
            this.lastSurvivalTick = currentTick;
            return;
        }
        if (this.lastSurvivalTick == Long.MIN_VALUE || currentTick - this.lastSurvivalTick >= SURVIVAL_TICK_INTERVAL) {
            this.lastSurvivalTick = currentTick;
        }

        String action = companion.getBehaviorSettings().getRequestedUtilityAction();
        if ((action == null || action.isBlank()) && currentDirective == CompanionDirective.SURVIVAL_RECOVER) {
            action = companion.getBehaviorSettings().getRequestedRecoveryMode();
        }
        action = firstNonBlank(action, currentDirective == CompanionDirective.SURVIVAL_RECOVER ? "heal" : "");
        if (!isSupportedAction(action)) {
            clear(companion);
            return;
        }
        if (this.originPosition == null) {
            saveOriginPosition(companion.getBlockPos());
        }

        if ("organize_inventory".equals(action) || "organize_chests".equals(action)) {
            tickOrganizeInventory(companion);
            return;
        }
        if ("enchant".equals(action) || "enchant_item".equals(action)) {
            tickEnchant(companion);
            return;
        }
        if ("brew".equals(action) || "brew_potion".equals(action)) {
            tickBrew(companion);
            return;
        }
        if ("smelt".equals(action) || "smelt_items".equals(action)) {
            tickSmelt(companion);
            return;
        }
        if ("repair".equals(action) || "repair_gear".equals(action)) {
            tickRepair(companion);
            return;
        }
        if ("disenchant_item".equals(action)) {
            tickDisenchant(companion);
            return;
        }
        if ("use_grindstone".equals(action)) {
            tickUseGrindstoneStation(companion);
            return;
        }
        if ("use_stonecutter".equals(action)) {
            tickStonecutter(companion);
            return;
        }
        if ("use_smithing_table".equals(action)) {
            tickUseSmithingTableStation(companion);
            return;
        }
        if ("use_loom".equals(action)) {
            tickUseLoom(companion);
            return;
        }
        if ("use_cartography_table".equals(action)) {
            tickUseCartographyTable(companion);
            return;
        }
        if ("use_hopper_deposit".equals(action) || "use_hopper_withdraw".equals(action)) {
            tickHopperInteraction(companion, action);
            return;
        }
        if ("use_dispenser".equals(action)) {
            tickDispenserInteraction(companion);
            return;
        }
        if ("use_dropper".equals(action)) {
            tickDropperInteraction(companion);
            return;
        }
        if ("use_barrel_deposit".equals(action) || "use_barrel_withdraw".equals(action) || "use_barrel_inspect".equals(action)) {
            tickBarrelInteraction(companion, action);
            return;
        }
        if ("use_lectern".equals(action)) {
            tickLecternInteraction(companion);
            return;
        }
        if ("use_chest_deposit".equals(action) || "use_chest_withdraw".equals(action) || "use_chest_inspect".equals(action)) {
            tickChestInteraction(companion, action);
            return;
        }
        if ("use_ender_chest".equals(action)) {
            tickEnderChestInteraction(companion);
            return;
        }
        if ("use_campfire".equals(action)) {
            tickUseCampfire(companion);
            return;
        }
        if ("use_smoker".equals(action)) {
            tickUseSmoker(companion);
            return;
        }
        if ("use_blast_furnace".equals(action)) {
            tickUseBlastFurnace(companion);
            return;
        }
        if ("ride_entity".equals(action)) {
            tickRideEntity(companion);
            return;
        }
        if ("view_map".equals(action)) {
            tickViewMap(companion);
            return;
        }
        if ("raise_shield".equals(action)) {
            tickRaiseShield(companion, currentTick);
            return;
        }
        if ("lower_shield".equals(action)) {
            tickLowerShield(companion);
            return;
        }
        if ("throw_ender_pearl".equals(action)) {
            tickThrowEnderPearl(companion);
            return;
        }
        if ("throw_splash_potion".equals(action)) {
            tickThrowSplashPotion(companion);
            return;
        }
        if ("dismount".equals(action)) {
            tickDismount(companion);
            return;
        }
        if ("enter_portal".equals(action)) {
            tickEnterPortal(companion);
            return;
        }
        if ("survival_check".equals(action) || "survival_review".equals(action)) {
            tickSurvivalReview(companion);
            return;
        }

        if ("use_bed".equals(action)) {
            tickUseBed(companion);
            return;
        }
        if ("heal".equals(action) || "recover".equals(action) || "recover_to_safety".equals(action)) {
            tickHeal(companion, currentTick);
            return;
        }
        if ("seek_shelter".equals(action) || "secure_shelter".equals(action)) {
            tickSeekShelter(companion, currentTick);
            return;
        }
        if ("warm_at_campfire".equals(action)) {
            tickWarmAtCampfire(companion, currentTick);
            return;
        }
        if ("rest_at_campfire".equals(action)) {
            tickRestAtCampfire(companion, currentTick);
            return;
        }
        if ("admire_flower".equals(action)) {
            tickAdmireFlower(companion, currentTick);
            return;
        }
        if ("arrange_item_frame".equals(action)) {
            tickArrangeItemFrames(companion, currentTick);
            return;
        }
        if ("crouch".equals(action)) {
            tickCrouch(companion, currentTick);
            return;
        }
        if ("sheathe_weapon".equals(action)) {
            tickSheatheWeapon(companion, currentTick);
            return;
        }
        if ("eat".equals(action) || "consume_food".equals(action)) {
            tickEat(companion, currentTick);
            return;
        }
        if ("fuel_furnace".equals(action)) {
            tickFuelFurnace(companion);
            return;
        }
        if ("place_torch".equals(action)) {
            tickPlaceTorch(companion);
            return;
        }
        if ("manage_torch_stock".equals(action)) {
            tickManageTorchStock(companion);
            return;
        }
        if ("place_water".equals(action)) {
            tickPlaceWater(companion);
            return;
        }
        if ("collect_water".equals(action)) {
            tickCollectWater(companion);
            return;
        }
        if ("cook_campfire".equals(action)) {
            tickCookCampfire(companion);
            return;
        }
        if ("fish".equals(action) || "fishing".equals(action)) {
            tickFish(companion);
            return;
        }
        if ("operate_door".equals(action)
            || "operate_trapdoor".equals(action)
            || "operate_fence_gate".equals(action)
            || "operate_lever".equals(action)
            || "operate_button".equals(action)) {
            tickOperateUtilityBlock(companion, action);
            return;
        }
        if ("toggle_block".equals(action)) {
            String toggleTarget = resolvedUtilityTarget(companion.getBehaviorSettings().getRequestedUtilityTarget());
            if ("door".equals(toggleTarget)) {
                tickOperateUtilityBlock(companion, "operate_door");
                return;
            }
            if ("trapdoor".equals(toggleTarget)) {
                tickOperateUtilityBlock(companion, "operate_trapdoor");
                return;
            }
            if ("fence_gate".equals(toggleTarget)) {
                tickOperateUtilityBlock(companion, "operate_fence_gate");
                return;
            }
            if ("lever".equals(toggleTarget)) {
                tickOperateUtilityBlock(companion, "operate_lever");
                return;
            }
            if ("button".equals(toggleTarget)) {
                tickOperateUtilityBlock(companion, "operate_button");
                return;
            }
        }

        BlockPos targetPos = switch (action) {
            case "ring_bell" -> findNearbyBell(companion, companion.getBehaviorSettings().getRequestedUtilityTarget());
            case "play_jukebox" -> findNearbyJukebox(companion);
            default -> findNearbyToggleableBlock(companion, companion.getBehaviorSettings().getRequestedUtilityTarget());
        };
        if (targetPos == null) {
            String fallbackContext = firstNonBlank(this.lastUtilityReport, companion.getBehaviorSettings().getLastWorkCycleSummary());
            String fallbackStatus = this.utilityFallbackFinder.emitCode(
                action,
                this.utilityFallbackFinder.chooseFallback(
                    action,
                    false,
                    this.inventoryController.countMatchingTarget("crafting_table") > 0,
                    fallbackContext,
                    this.utilityFailureCount
                ),
                fallbackContext,
                this.utilityFailureCount
            );
            fail(companion, switch (action) {
                case "ring_bell" -> "utility:bell:no_target";
                case "play_jukebox" -> "utility:jukebox:no_target";
                default -> "utility:toggle:no_target";
            }, fallbackStatus);
            clear(companion);
            return;
        }

        if (companion.squaredDistanceTo(targetPos.getX() + 0.5D, targetPos.getY(), targetPos.getZ() + 0.5D) > 6.25D) {
            if (!startUtilityTravel(companion, targetPos, action, 1.0D)) {
                String blockedStatus = switch (action) {
                    case "ring_bell" -> "utility:bell:blocked";
                    case "play_jukebox" -> "utility:jukebox:blocked";
                    default -> "utility:toggle:blocked";
                };
                fail(companion, blockedStatus, "utility:failed:travel-blocked", targetPos);
                clear(companion);
            }
            return;
        }

        BlockState state = companion.getWorld().getBlockState(targetPos);
        if ("ring_bell".equals(action)) {
            if (!verifyBellInteraction(state.isOf(Blocks.BELL))) {
                fail(companion, "utility:bell:state_invalid", "utility:failed:bell-invalid", targetPos);
                clear(companion);
                return;
            }
            companion.getWorld().playSound(null, targetPos, SoundEvents.BLOCK_BELL_USE, SoundCategory.BLOCKS, (float) 2.0D, (float) 1.0D);
            this.utilityInteractionMemory.remember("bell", targetPos, "rung");
            String bellContext = firstNonBlank(this.lastUtilityReport, "ring_bell");
            companion.getBehaviorSettings().setLastWorkCycleSummary(firstNonBlank(
                this.utilityInteractionMemory.emitCode("bell", targetPos, "rung", bellContext, this.utilityFailureCount),
                this.utilityPoiAutoRegister.emitCode("bell", targetPos, bellContext, this.utilityFailureCount),
                utilityAutomationStatus(companion, "ring_bell", targetPos, state),
                survivalAutomationStatus(companion, "ring_bell", targetPos),
                utilityPlanningStatus(companion, targetPos),
                returnStatus("ring_bell", targetPos)
            ));
            recordUtilitySuccessSurface(
                "ring_bell",
                "bell",
                "bell",
                10,
                companion.getBehaviorSettings().getLastWorkCycleSummary(),
                companion.getWorld().getTime()
            );
            recordUtilityRuntimeResult(
                companion,
                "ring_bell",
                true,
                companion.getBehaviorSettings().getLastWorkCycleSummary(),
                companion.getWorld().getTime()
            );
            updateUtilityDialogueReply(companion, "ring_bell", true, companion.getBehaviorSettings().getLastWorkCycleSummary());
            companion.getMemorySystem().rememberPointOfInterest(utilityBlockPoiKind("bell"), "bell", targetPos, companion.getWorld().getTime());
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Rang nearby bell: " + state.getBlock().getName().getString(),
                2,
                companion.getWorld().getTime(),
                targetPos
            );
            AiCompanionMod.LOGGER.info("Utility result: rang bell at={}", formatPos(targetPos));
            clear(companion);
            return;
        }

        if ("play_jukebox".equals(action)) {
            ItemStack disc = this.inventoryController.extractJukeboxDisc(companion.getBehaviorSettings().getRequestedUtilityTarget());
            if (disc.isEmpty()) {
                fail(companion, "utility:jukebox:no_disc", "utility:failed:no-disc");
                clear(companion);
                return;
            }

            ActionResult result = JukeboxPlayableComponent.tryPlayStack(
                companion.getWorld(),
                targetPos,
                disc,
                companion.getOwnerPlayer()
            );
            BlockState updatedState = companion.getWorld().getBlockState(targetPos);
            if (!verifyJukeboxInteraction(result.isAccepted(), updatedState.isOf(Blocks.JUKEBOX))) {
                this.inventoryController.returnStack(disc);
                fail(companion, "utility:jukebox:playback_rejected", "utility:failed:jukebox-play", targetPos);
                clear(companion);
                return;
            }

            String jukeboxContext = firstNonBlank(this.lastUtilityReport, "play_jukebox");
            companion.getBehaviorSettings().setLastWorkCycleSummary(firstNonBlank(
                this.utilityJukeboxManager.emitCode(targetPos, net.minecraft.registry.Registries.ITEM.getId(disc.getItem()).getPath(), jukeboxContext, this.utilityFailureCount),
                this.utilityPoiAutoRegister.emitCode("jukebox", targetPos, jukeboxContext, this.utilityFailureCount),
                utilityAutomationStatus(companion, "play_jukebox", targetPos, state),
                survivalAutomationStatus(companion, "play_jukebox", targetPos),
                utilityPlanningStatus(companion, targetPos),
                returnStatus("play_jukebox", targetPos)
            ));
            recordUtilitySuccessSurface(
                "play_jukebox",
                "jukebox",
                "jukebox",
                10,
                companion.getBehaviorSettings().getLastWorkCycleSummary(),
                companion.getWorld().getTime()
            );
            recordUtilityRuntimeResult(
                companion,
                "play_jukebox",
                true,
                companion.getBehaviorSettings().getLastWorkCycleSummary(),
                companion.getWorld().getTime()
            );
            updateUtilityDialogueReply(companion, "play_jukebox", true, companion.getBehaviorSettings().getLastWorkCycleSummary());
            companion.getMemorySystem().rememberPointOfInterest(utilityBlockPoiKind("jukebox"), "jukebox", targetPos, companion.getWorld().getTime());
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Started nearby jukebox playback: " + disc.getName().getString(),
                2,
                companion.getWorld().getTime(),
                targetPos
            );
            AiCompanionMod.LOGGER.info("Utility result: started jukebox at={} disc={}", formatPos(targetPos), disc.getName().getString());
            clear(companion);
            return;
        }

        BlockState updated = toggle(state);
        if (updated == state) {
            fail(companion, "utility:toggle:not_supported", "utility:failed:not-toggleable", targetPos);
            clear(companion);
            return;
        }

        companion.getWorld().setBlockState(targetPos, updated);
        BlockState verifiedState = companion.getWorld().getBlockState(targetPos);
        if (!verifyToggleApplied(state, verifiedState)) {
            fail(companion, "utility:toggle:not_verified", "utility:failed:toggle-not-verified", targetPos);
            clear(companion);
            return;
        }
        String interactionState = updated.contains(Properties.OPEN)
            ? (updated.get(Properties.OPEN) ? "open" : "closed")
            : (updated.contains(Properties.POWERED) && updated.get(Properties.POWERED) ? "on" : "off");
        this.utilityInteractionMemory.remember(state.getBlock().getTranslationKey(), targetPos, interactionState);
        String toggleContext = firstNonBlank(this.lastUtilityReport, "toggle_block");
        companion.getBehaviorSettings().setLastWorkCycleSummary(firstNonBlank(
            this.utilityBlockInteractor.emitCode(state.getBlock().getTranslationKey(), targetPos, "toggle", toggleContext, this.utilityFailureCount),
            this.utilityInteractionMemory.emitCode(
                state.getBlock().getTranslationKey(),
                targetPos,
                interactionState,
                toggleContext,
                this.utilityFailureCount
            ),
            this.utilityPoiAutoRegister.emitCode(state.getBlock().getTranslationKey(), targetPos, toggleContext, this.utilityFailureCount),
            utilityAutomationStatus(companion, "toggle_block", targetPos, state),
            survivalAutomationStatus(companion, "toggle_block", targetPos),
            utilityPlanningStatus(companion, targetPos),
            returnStatus("toggle_block", targetPos)
        ));
        recordUtilitySuccessSurface(
            "toggle_block",
            "toggle_block",
            "toggle",
            8,
            companion.getBehaviorSettings().getLastWorkCycleSummary(),
            companion.getWorld().getTime()
        );
        recordUtilityRuntimeResult(
            companion,
            "toggle_block",
            true,
            companion.getBehaviorSettings().getLastWorkCycleSummary(),
            companion.getWorld().getTime()
        );
        updateUtilityDialogueReply(companion, "toggle_block", true, companion.getBehaviorSettings().getLastWorkCycleSummary());
        companion.getMemorySystem().rememberPointOfInterest(utilityBlockPoiKind("toggle_block"), state.getBlock().getTranslationKey(), targetPos, companion.getWorld().getTime());
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            "Toggled nearby utility block: " + state.getBlock().getName().getString(),
            2,
            companion.getWorld().getTime(),
            targetPos
        );
        AiCompanionMod.LOGGER.info("Utility result: toggled block={} at={}", state.getBlock().getTranslationKey(), formatPos(targetPos));
        clear(companion);
    }

    private void tickUseBed(CompanionEntity companion) {
        BlockPos bedPos = resolveBedTarget(companion);
        if (bedPos == null) {
            fail(companion, "utility:bed:no_target", "utility:failed:no-target");
            clear(companion);
            return;
        }
        BlockState bedState = companion.getWorld().getBlockState(bedPos);
        if (!(bedState.getBlock() instanceof BedBlock) || (bedState.contains(Properties.OCCUPIED) && bedState.get(Properties.OCCUPIED))) {
            fail(companion, "utility:bed:occupied", "utility:failed:bed-occupied", bedPos);
            clear(companion);
            return;
        }
        this.autoEvacuation.setHomeBase(bedPos);
        if (companion.squaredDistanceTo(bedPos.getX() + 0.5D, bedPos.getY(), bedPos.getZ() + 0.5D) > 6.25D) {
            if (!startUtilityTravel(companion, bedPos, "use_bed", 1.0D)) {
                fail(companion, "utility:bed:blocked", "utility:failed:bed-blocked", bedPos);
                clear(companion);
            }
            return;
        }
        int nearbyHostiles = companion.getWorld().getEntitiesByClass(
            net.minecraft.entity.mob.HostileEntity.class,
            companion.getBoundingBox().expand(SLEEP_SAFETY_RADIUS),
            entity -> entity.isAlive()
        ).size();
        double healthRatio = companion.getMaxHealth() <= 0.0D ? 1.0D : (double) companion.getHealth() / (double) companion.getMaxHealth();
        if (this.autoEvacuation.shouldEvacuate(healthRatio, nearbyHostiles, canSleepAtTime(companion.getWorld().getTime()))) {
            String evacuationStatus = this.autoEvacuation.emitEvacuationCode(
                this.autoEvacuation.getEvacuationTarget(),
                firstNonBlank(this.lastUtilityReport, "use_bed"),
                this.utilityFailureCount
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary(evacuationStatus);
            recordUtilityRuntimeResult(companion, "use_bed", false, evacuationStatus, companion.getWorld().getTime());
            clear(companion);
            return;
        }
        boolean canSleep = canSleepSafely(canSleepAtTime(companion.getWorld().getTime()), true, nearbyHostiles);
        String weather = companion.getWorld().isThundering() ? "thunder" : (companion.getWorld().isRaining() ? "rain" : "clear");
        String sleepSafety = sleepSafetyStatusCode(canSleep, nearbyHostiles);
        String nightRoutineStatus = currentNightRoutineStatus(companion.getWorld().getTime());
        int torchesNeeded = this.utilityLightPlacer.torchesToPlace(companion.getWorld().getLightLevel(bedPos), DEFAULT_LIGHT_RADIUS);
        String lightStatus = torchesNeeded > 0 && this.inventoryController.countMatchingTarget("torch") > 0
            ? this.utilityLightPlacer.emitCode(torchesNeeded, DEFAULT_LIGHT_RADIUS)
            : "";
        String bedContext = firstNonBlank(this.lastUtilityReport, "use_bed");
        String status = canSleep
            ? firstNonBlank(
                executeSleep(companion, bedPos, companion.getWorld().getTime()),
                nightRoutineStatus,
                wokeUpStatusCode(companion.getWorld().getTime(), companion.getHealth()),
                sleepSafety,
                this.utilityPoiAutoRegister.emitCode("bed", bedPos, bedContext, this.utilityFailureCount),
                utilityPlanningStatus(companion, bedPos),
                returnStatus("use_bed", bedPos)
            )
            : firstNonBlank(
                nightRoutineStatus,
                this.utilityWeatherResponse.emitCode(weather, bedContext, this.utilityFailureCount),
                lightStatus,
                sleepSafety,
                sleepUnsafeStatusCode(nearbyHostiles)
            );
        if (matchesStatusPrefix(status, "utility:sleep:approach:")) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(status);
            rememberUtilityReport(status);
            return;
        }
        if (matchesStatusPrefix(status, "utility:sleep:blocked:")) {
            fail(companion, status, "utility:failed:bed-blocked", bedPos);
            clear(companion);
            return;
        }
        if (!status.isBlank()) {
            status += ":search_range=" + BED_SEARCH_RANGE;
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary(status);
        recordUtilityRuntimeResult(companion, "use_bed", canSleep, status, companion.getWorld().getTime());
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, status, canSleep ? 2 : 1, companion.getWorld().getTime(), bedPos);
        if (canSleep) {
            registerBed(bedPos);
            companion.getMemorySystem().rememberPointOfInterest(utilityBlockPoiKind("bed"), "bed", bedPos, companion.getWorld().getTime());
            java.util.List<String> recoveryInventory = new java.util.ArrayList<>();
            if (this.inventoryController.countMatchingTarget("golden_apple") > 0) {
                recoveryInventory.add("golden_apple");
            }
            if (this.inventoryController.countMatchingTarget("potion") > 0) {
                recoveryInventory.add("potion");
            }
            if (this.inventoryController.countMatchingTarget("cooked_beef") > 0) {
                recoveryInventory.add("cooked_beef");
            }
            if (this.inventoryController.countMatchingTarget("bread") > 0) {
                recoveryInventory.add("bread");
            }
            if (this.inventoryController.countMatchingTarget("carrot") > 0) {
                recoveryInventory.add("carrot");
            }
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                this.healthRecoveryRoutine.getRecoveryAction(healthRatio, recoveryInventory)
                    .map(this.healthRecoveryRoutine::recoveryStatusCode)
                    .orElse(firstNonBlank(
                        wokeUpStatusCode(companion.getWorld().getTime(), companion.getHealth()),
                        this.utilityPoiAutoRegister.emitCode("bed", bedPos, bedContext, this.utilityFailureCount),
                        nightRoutineStatus,
                        utilityAutomationStatus(companion, "use_bed", bedPos, companion.getWorld().getBlockState(bedPos)),
                        survivalAutomationStatus(companion, "use_bed", bedPos),
                        this.autoSleepController.shouldSleep(true, true, 1.0D)
                            ? this.autoSleepController.emitCode(true, bedContext, this.utilityFailureCount)
                            : this.nightRoutineController.emitCode(
                                this.nightRoutineController.planNightActivity(true, canSleepAtTime(companion.getWorld().getTime()), nearbyHostiles),
                                bedContext,
                                this.utilityFailureCount
                            ),
                        utilityPlanningStatus(companion, bedPos),
                        returnStatus("use_bed", bedPos)
                    ))
            );
            recordUtilitySuccessSurface(
                "use_bed",
                "bed",
                "sleep",
                12,
                companion.getBehaviorSettings().getLastWorkCycleSummary(),
                companion.getWorld().getTime()
            );
        }
        clear(companion);
    }

    private void tickEat(CompanionEntity companion, long currentTick) {
        String status = autoEat(companion, currentTick);
        if (status.isBlank()) {
            fail(companion, "utility:eat:no_food", "utility:failed:no-food");
            clear(companion);
            return;
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary(status);
        recordUtilityRuntimeResult(companion, "eat", true, status, currentTick);
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, status, 2, currentTick, companion.getBlockPos());
        recordUtilitySuccessSurface("eat", "food", "eat", 8, status, currentTick);
        clear(companion);
    }

    private void tickHeal(CompanionEntity companion, long currentTick) {
        double healthRatio = companion.getMaxHealth() <= 0.0D ? 1.0D : companion.getHealth() / companion.getMaxHealth();
        String requestedMode = firstNonBlank(companion.getBehaviorSettings().getRequestedRecoveryMode(), "heal");
        String status = firstNonBlank(
            emergencyPotionUse(companion, currentTick),
            handleStatusEmergency(companion, currentTick),
            autoEat(companion, currentTick),
            healthRecoverySupportStatus(companion, currentTick, requestedMode),
            this.healthRecoveryRoutine.getRecoveryAction(healthRatio, recoveryInventory())
                .map(this.healthRecoveryRoutine::recoveryStatusCode)
                .orElse("")
        );
        if (status.isBlank()) {
            fail(companion, "utility:heal:no_recovery_path", "utility:failed:heal-no-recovery");
            clear(companion);
            return;
        }
        completeUtilityAction(companion, "heal", status, companion.getBlockPos());
    }

    private String healthRecoverySupportStatus(CompanionEntity companion, long currentTick, String requestedMode) {
        String safeMode = normalizeItem(firstNonBlank(requestedMode, "heal"));
        if (("recover".equals(safeMode) || "recover_to_safety".equals(safeMode) || "heal".equals(safeMode))
            && (companion.getWorld().isRaining() || companion.getWorld().isThundering() || companion.getFrozenTicks() > 0)) {
            ComfortStatus shelter = secureShelterStatus(companion, currentTick);
            if (!shelter.status().isBlank()) {
                return shelter.status();
            }
        }
        if (("rest".equals(safeMode) || "recover".equals(safeMode) || "heal".equals(safeMode))
            && companion.getHealth() < companion.getMaxHealth()) {
            ComfortStatus comfort = campfireComfortStatus(companion, currentTick, companion.getFrozenTicks() > 0 ? "warm" : "rest");
            if (!comfort.status().isBlank()) {
                return comfort.status();
            }
        }
        String fleeStatus = executeFlee(companion, currentTick);
        if (!fleeStatus.isBlank()) {
            return fleeStatus;
        }
        String shieldStatus = raiseShield(companion, currentTick);
        if (!shieldStatus.isBlank()) {
            return shieldStatus;
        }
        return "";
    }

    private List<String> recoveryInventory() {
        List<String> recoveryInventory = new java.util.ArrayList<>();
        if (this.inventoryController.countMatchingTarget("golden_apple") > 0) {
            recoveryInventory.add("golden_apple");
        }
        if (this.inventoryController.countMatchingTarget("healing_potion") > 0 || this.inventoryController.countMatchingTarget("potion") > 0) {
            recoveryInventory.add("potion");
        }
        if (this.inventoryController.countMatchingTarget("cooked_beef") > 0) {
            recoveryInventory.add("cooked_beef");
        }
        if (this.inventoryController.countMatchingTarget("bread") > 0) {
            recoveryInventory.add("bread");
        }
        if (this.inventoryController.countMatchingTarget("carrot") > 0) {
            recoveryInventory.add("carrot");
        }
        return recoveryInventory;
    }

    private void tickSeekShelter(CompanionEntity companion, long currentTick) {
        ComfortStatus shelter = secureShelterStatus(companion, currentTick);
        if (shelter.status().isBlank()) {
            fail(companion, "utility:weather_shelter:no_target", "utility:failed:weather-shelter");
            clear(companion);
            return;
        }
        if (shelter.status().contains(":move=")) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(shelter.status());
            rememberUtilityReport(shelter.status());
            return;
        }
        String action = "secure_shelter".equals(companion.getBehaviorSettings().getRequestedUtilityAction()) ? "secure_shelter" : "seek_shelter";
        completeUtilityAction(companion, action, shelter.status(), shelter.pos() == null ? companion.getBlockPos() : shelter.pos());
    }

    private void tickWarmAtCampfire(CompanionEntity companion, long currentTick) {
        ComfortStatus comfort = campfireComfortStatus(companion, currentTick, "warm");
        if (comfort.status().isBlank()) {
            fail(companion, "utility:campfire:no_target", "utility:failed:campfire-no-target");
            clear(companion);
            return;
        }
        if (comfort.status().contains(":move=")) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(comfort.status());
            rememberUtilityReport(comfort.status());
            return;
        }
        completeUtilityAction(companion, "warm_at_campfire", comfort.status(), comfort.pos() == null ? companion.getBlockPos() : comfort.pos());
    }

    private void tickRestAtCampfire(CompanionEntity companion, long currentTick) {
        ComfortStatus comfort = campfireComfortStatus(companion, currentTick, "rest");
        if (comfort.status().isBlank()) {
            fail(companion, "utility:campfire:no_target", "utility:failed:campfire-no-target");
            clear(companion);
            return;
        }
        if (comfort.status().contains(":move=")) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(comfort.status());
            rememberUtilityReport(comfort.status());
            return;
        }
        completeUtilityAction(companion, "rest_at_campfire", comfort.status(), comfort.pos() == null ? companion.getBlockPos() : comfort.pos());
    }

    private void tickAdmireFlower(CompanionEntity companion, long currentTick) {
        BlockPos flowerPos = findNearbyFlower(companion);
        if (flowerPos == null) {
            fail(companion, "utility:flower:no_target", "utility:failed:flower-no-target");
            clear(companion);
            return;
        }
        if (companion.squaredDistanceTo(flowerPos.getX() + 0.5D, flowerPos.getY(), flowerPos.getZ() + 0.5D) > 4.0D) {
            companion.getNavigation().startMovingTo(flowerPos.getX() + 0.5D, flowerPos.getY(), flowerPos.getZ() + 0.5D, 1.0D);
            companion.getBehaviorSettings().setLastWorkCycleSummary("utility:flower:move=" + formatPos(flowerPos));
            return;
        }
        companion.getLookControl().lookAt(flowerPos.getX() + 0.5D, flowerPos.getY() + 0.5D, flowerPos.getZ() + 0.5D);
        companion.swingHand(Hand.MAIN_HAND);
        String flowerId = Registries.BLOCK.getId(companion.getWorld().getBlockState(flowerPos).getBlock()).getPath();
        String status = firstNonBlank(
            this.utilityFlowerPotPlanner.planDecoration(nearbyFlowerIds(companion), countNearbyFlowerPots(companion)),
            "utility:flower:admire=" + normalizeItem(flowerId) + ":pos=" + formatPos(flowerPos)
        );
        completeUtilityAction(companion, "admire_flower", status, flowerPos);
    }

    private void tickArrangeItemFrames(CompanionEntity companion, long currentTick) {
        List<ItemFrameEntity> frames = findNearbyItemFrames(companion);
        if (frames.isEmpty()) {
            fail(companion, "utility:item_frame:no_target", "utility:failed:item-frame-no-target");
            clear(companion);
            return;
        }
        List<String> placedItems = new java.util.ArrayList<>();
        List<BlockPos> framePositions = new java.util.ArrayList<>();
        for (ItemFrameEntity frame : frames) {
            if (frame == null || !frame.isAlive()) {
                continue;
            }
            framePositions.add(frame.getBlockPos().toImmutable());
            if (!frame.getHeldItemStack().isEmpty()) {
                placedItems.add(Registries.ITEM.getId(frame.getHeldItemStack().getItem()).getPath());
                continue;
            }
            String candidate = nextFrameItemCandidate();
            ItemStack candidateStack = createItemStackForFrame(candidate);
            if (candidate.isBlank() || candidateStack.isEmpty() || !consumeInventoryItem(candidate, 1)) {
                continue;
            }
            if (!setItemFrameStack(frame, candidateStack.copy())) {
                this.inventoryController.returnStack(candidateStack);
                continue;
            }
            placedItems.add(Registries.ITEM.getId(candidateStack.getItem()).getPath());
        }
        String status = this.utilityItemFrameOrganizer.organizeFrames(placedItems, framePositions);
        if (placedItems.isEmpty()) {
            fail(companion, "utility:item_frame:no_items", status, companion.getBlockPos());
            clear(companion);
            return;
        }
        completeUtilityAction(companion, "arrange_item_frame", status, framePositions.getFirst());
    }

    private void tickCrouch(CompanionEntity companion, long currentTick) {
        companion.setPose(EntityPose.CROUCHING);
        companion.getNavigation().stop();
        String status = "utility:crouch:tick=" + Math.max(0L, currentTick) + ":pos=" + formatPos(companion.getBlockPos());
        completeUtilityAction(companion, "crouch", status, companion.getBlockPos());
    }

    private void tickSheatheWeapon(CompanionEntity companion, long currentTick) {
        ItemStack mainhand = companion.getEquippedStack(EquipmentSlot.MAINHAND);
        if (mainhand.isEmpty()) {
            completeUtilityAction(companion, "sheathe_weapon", "utility:sheathe:empty", companion.getBlockPos());
            return;
        }
        String itemId = Registries.ITEM.getId(mainhand.getItem()).getPath();
        this.inventoryController.returnStack(mainhand.copy());
        companion.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        String status = "utility:sheathe:item=" + itemId + ":tick=" + Math.max(0L, currentTick);
        completeUtilityAction(companion, "sheathe_weapon", status, companion.getBlockPos());
    }

    private void tickFuelFurnace(CompanionEntity companion) {
        BlockPos furnacePos = findNearbyFurnace(companion);
        if (furnacePos == null) {
            String fallbackContext = firstNonBlank(this.lastUtilityReport, companion.getBehaviorSettings().getLastWorkCycleSummary());
            String fallbackStatus = this.utilityFallbackFinder.emitCode(
                "fuel_furnace",
                this.utilityFallbackFinder.chooseFallback(
                    "fuel_furnace",
                    false,
                    this.inventoryController.countMatchingTarget("cobblestone") >= 8,
                    fallbackContext,
                    this.utilityFailureCount
                ),
                fallbackContext,
                this.utilityFailureCount
            );
            fail(companion, "utility:furnace:no_target", fallbackStatus);
            clear(companion);
            return;
        }
        if (companion.squaredDistanceTo(furnacePos.getX() + 0.5D, furnacePos.getY(), furnacePos.getZ() + 0.5D) > 6.25D) {
            if (!startUtilityTravel(companion, furnacePos, "fuel_furnace", 1.0D)) {
                fail(companion, "utility:furnace:blocked", "utility:failed:furnace-travel-blocked", furnacePos);
                clear(companion);
            }
            return;
        }
        BlockEntity blockEntity = companion.getWorld().getBlockEntity(furnacePos);
        if (!(blockEntity instanceof AbstractFurnaceBlockEntity furnace)) {
            fail(companion, "utility:furnace:stale_target", "utility:failed:furnace-stale", furnacePos);
            clear(companion);
            return;
        }
        String furnaceContext = firstNonBlank(this.lastUtilityReport, "fuel_furnace");
        String outputStatus = collectFurnaceOutput(companion, furnacePos, furnace, furnaceContext);
        String inputStatus = loadFurnaceInput(companion, furnacePos, furnace, furnaceContext);
        String queueStatus = loadFurnaceFuel(companion, furnacePos, furnace, furnaceContext);
        java.util.Map<String, Integer> availableFuel = new java.util.LinkedHashMap<>();
        for (String fuel : FUEL_PRIORITY) {
            availableFuel.put(fuel, this.inventoryController.countMatchingTarget(fuel));
        }
        String fuel = selectBestFuel(availableFuel, FUEL_PRIORITY);
        int count = availableFuel.getOrDefault(fuel, 0);
        int retrievedCount = !outputStatus.isBlank() ? 1 : 0;
        String status = count > 0
            ? firstNonBlank(
                outputStatus,
                inputStatus,
                queueStatus,
                this.utilityFurnaceManager.fuelAddedCode(fuel, 1, furnaceContext, this.utilityFailureCount),
                hasSmeltOutput(retrievedCount > 0) ? this.utilityFurnaceManager.retrievedCode("smelt_output", retrievedCount, furnaceContext, this.utilityFailureCount) : "",
                this.utilityChainExecutor.emitCode(
                    "fuel_furnace",
                    "retrieve_output",
                    true,
                    furnaceContext,
                    this.utilityFailureCount
                ),
                this.utilityPoiAutoRegister.emitCode("furnace", furnacePos, furnaceContext, this.utilityFailureCount),
                returnStatus("fuel_furnace", furnacePos),
                needsFuel(count) ? fuelLowStatusCode(count) : furnaceFuelStatusCode(fuel, count),
                "utility:furnace:queued"
            )
            : this.utilityFallbackFinder.emitCode(
                "fuel_furnace",
                this.utilityFallbackFinder.chooseFallback(
                    "fuel_furnace",
                    false,
                    true,
                    firstNonBlank(this.lastUtilityReport, companion.getBehaviorSettings().getLastWorkCycleSummary()),
                    this.utilityFailureCount
                ),
                firstNonBlank(this.lastUtilityReport, companion.getBehaviorSettings().getLastWorkCycleSummary()),
                this.utilityFailureCount
            );
        boolean success = !outputStatus.isBlank() || !inputStatus.isBlank() || !queueStatus.isBlank() || count > 0;
        companion.getBehaviorSettings().setLastWorkCycleSummary(status);
        recordUtilityRuntimeResult(companion, "fuel_furnace", success, status, companion.getWorld().getTime());
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, status, success ? 2 : 1, companion.getWorld().getTime(), furnacePos);
        if (success) {
            enqueueUtilityAction("retrieve_output");
            companion.getMemorySystem().rememberPointOfInterest(utilityBlockPoiKind("furnace"), "furnace", furnacePos, companion.getWorld().getTime());
            ResourceCycleManager.CycleBalance cycleBalance = this.resourceCycleManager.trackCycle("fuel", count, 1);
            java.util.Map<String, Integer> kitInventory = new java.util.LinkedHashMap<>();
            kitInventory.put("food", this.inventoryController.countMatchingTarget("bread")
                + this.inventoryController.countMatchingTarget("cooked_beef")
                + this.inventoryController.countMatchingTarget("cooked_porkchop"));
            kitInventory.put("pickaxe", this.inventoryController.countMatchingTarget("pickaxe"));
            kitInventory.put("sword", this.inventoryController.countMatchingTarget("sword"));
            kitInventory.put("torches", this.inventoryController.countMatchingTarget("torch"));
            EmergencyKitPreparer.KitReport kitReport = this.emergencyKitPreparer.prepareKit(kitInventory);
            SelfSufficiencyReporter.SelfSufficiencyReport report = this.selfSufficiencyReporter.generate(
                kitInventory.get("food"),
                kitInventory.get("pickaxe") + kitInventory.get("sword"),
                this.inventoryController.countMatchingTarget("coal") + this.inventoryController.countMatchingTarget("iron_ingot")
            );
            String weather = companion.getWorld().isThundering() ? "thunder" : (companion.getWorld().isRaining() ? "rain" : "clear");
            String weatherStatus = this.weatherResponseController.emitCode(weather, this.weatherResponseController.respond(weather, true));
            java.util.List<String> junkInventory = new java.util.ArrayList<>();
            for (String itemId : java.util.List.of("glass_bottle", "bowl", "rotten_flesh", "poisonous_potato")) {
                if (this.inventoryController.countMatchingTarget(itemId) > 0) {
                    junkInventory.add(itemId);
                }
            }
            int junkCount = this.inventoryOrganizer.getJunkItems(junkInventory).size();
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                firstNonBlank(
                    this.utilityFurnaceManager.fuelAddedCode(fuel, 1, furnaceContext, this.utilityFailureCount),
                    hasSmeltOutput(retrievedCount > 0) ? this.utilityFurnaceManager.retrievedCode("smelt_output", retrievedCount, furnaceContext, this.utilityFailureCount) : "",
                    this.utilityPoiAutoRegister.emitCode("furnace", furnacePos, furnaceContext, this.utilityFailureCount),
                    utilityAutomationStatus(companion, "fuel_furnace", furnacePos, companion.getWorld().getBlockState(furnacePos)),
                    survivalAutomationStatus(companion, "fuel_furnace", furnacePos),
                    utilityPlanningStatus(companion, furnacePos),
                    !this.resourceCycleManager.isSustainable(cycleBalance) ? this.resourceCycleManager.emitCycleCode(cycleBalance) : "",
                    !kitReport.missing().isEmpty() ? this.emergencyKitPreparer.emitCode(kitReport) : "",
                    !"continue".equals(this.weatherResponseController.respond(weather, true)) ? weatherStatus : "",
                    junkCount > 0 ? this.inventoryOrganizer.emitCode(junkCount) : "",
                    this.selfSufficiencyReporter.toStatusCode(report)
                )
            );
            recordUtilitySuccessSurface(
                "fuel_furnace",
                "furnace",
                "furnace",
                10,
                companion.getBehaviorSettings().getLastWorkCycleSummary(),
                companion.getWorld().getTime()
            );
        }
        clear(companion);
    }

    private boolean tickUtilityExecution(CompanionEntity companion, long currentTick) {
        String closureStatus = processPendingUtilityClosures(companion, currentTick);
        if (!closureStatus.isBlank()) {
            completeUtilityAction(companion, "operate_door", closureStatus, companion.getBlockPos(), false);
            return true;
        }
        if (this.survivalHungerEstimate <= CRITICAL_HUNGER) {
            String eatStatus = autoEat(companion, currentTick);
            if (!eatStatus.isBlank()) {
                completeUtilityAction(companion, "eat", eatStatus, companion.getBlockPos(), false);
                return true;
            }
        }
        String weatherShelterStatus = queueWeatherShelter(companion, currentTick);
        if (!weatherShelterStatus.isBlank()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(weatherShelterStatus);
            rememberUtilityReport(weatherShelterStatus);
            return true;
        }
        String comfortStatus = queueCampfireComfort(companion, currentTick);
        if (!comfortStatus.isBlank()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(comfortStatus);
            rememberUtilityReport(comfortStatus);
            return true;
        }
        String respawnStatus = manageRespawnPoint(companion, currentTick);
        if (!respawnStatus.isBlank()) {
            completeUtilityAction(companion, "use_bed", respawnStatus, companion.getBlockPos(), false);
            return true;
        }
        String durabilityStatus = monitorDurability(companion, currentTick);
        if (!durabilityStatus.isBlank()) {
            completeUtilityAction(companion, "repair_gear", durabilityStatus, companion.getBlockPos(), false);
            return true;
        }
        String armorStatus = autoEquipArmor(companion, currentTick);
        if (!armorStatus.isBlank()) {
            completeUtilityAction(companion, "repair_gear", armorStatus, companion.getBlockPos(), false);
            return true;
        }
        String toolStatus = autoSelectTool(companion, currentTick);
        if (!toolStatus.isBlank()) {
            completeUtilityAction(companion, "repair_gear", toolStatus, companion.getBlockPos(), false);
            return true;
        }
        if (companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()) {
            String autoTorchStatus = autoPlaceTorch(companion, currentTick);
            if (!autoTorchStatus.isBlank()) {
                completeUtilityAction(companion, "place_torch", autoTorchStatus, companion.getBlockPos(), false);
                return true;
            }
        }
        performUtilityHealthCheck(companion, currentTick);
        return false;
    }

    private String executeSleep(CompanionEntity companion, BlockPos bedPos, long currentTick) {
        if (companion == null || companion.getWorld() == null || bedPos == null) {
            return "";
        }
        BlockState bedState = companion.getWorld().getBlockState(bedPos);
        if (!(bedState.getBlock() instanceof BedBlock)) {
            return "";
        }
        if (bedState.contains(Properties.OCCUPIED) && bedState.get(Properties.OCCUPIED)) {
            return "";
        }
        registerBed(bedPos);
        this.utilityTrackedPositions.put("respawn_bed", bedPos.toImmutable());
        this.lastRespawnStatus = "utility:respawn:bed=" + formatPos(bedPos) + ":tick=" + Math.max(0L, currentTick);
        if (companion.squaredDistanceTo(bedPos.getX() + 0.5D, bedPos.getY() + 0.5625D, bedPos.getZ() + 0.5D) > 2.25D) {
            return startUtilityTravel(companion, bedPos, "use_bed", 1.0D)
                ? "utility:sleep:approach:bed=" + formatPos(bedPos)
                : "utility:sleep:blocked:bed=" + formatPos(bedPos);
        }
        // Mark bed as occupied
        try {
            if (bedState.contains(Properties.OCCUPIED)) {
                companion.getWorld().setBlockState(bedPos, bedState.with(Properties.OCCUPIED, true));
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[UtilityTaskController] Swallowed exception", ignored); // Non-critical: bed state update is cosmetic
        }
        // Set owner's spawn point at this bed
        try {
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner != null && companion.getWorld() instanceof ServerWorld serverWorld) {
                owner.setSpawnPoint(serverWorld.getRegistryKey(), bedPos, 0.0F, false, true);
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[UtilityTaskController] Swallowed exception", ignored); // Non-critical: spawn point setting
        }
        companion.setPose(EntityPose.SLEEPING);
        companion.getNavigation().stop();
        // Position companion on the bed
        companion.setPosition(bedPos.getX() + 0.5D, bedPos.getY() + 0.5625D, bedPos.getZ() + 0.5D);
        this.sleepPoseStartTick = currentTick;
        this.lastSleepCompletionTick = currentTick;
        companion.getMemorySystem().setActionCooldown("utility_phantom_reset", currentTick + 24000L);

        return "utility:sleep:bed=" + formatPos(bedPos) + ":safe=true:phantom_reset=true";
    }

    private static final int SLEEP_POSE_DURATION_TICKS = 100;
    private long sleepPoseStartTick = -1L;

    /** Called from the tick loop to restore standing pose after sleep duration. */
    void tickSleepPose(CompanionEntity companion, long currentTick) {
        if (this.sleepPoseStartTick > 0L
            && (currentTick - this.sleepPoseStartTick >= SLEEP_POSE_DURATION_TICKS || !canSleepAtTime(currentTick))) {
            companion.setPose(EntityPose.STANDING);
            // Release the bed's occupied state
            try {
                BlockPos bedPos = this.utilityTrackedPositions.get("respawn_bed");
                if (bedPos != null && companion.getWorld() != null) {
                    BlockState bedState = companion.getWorld().getBlockState(bedPos);
                    if (bedState.getBlock() instanceof BedBlock && bedState.contains(Properties.OCCUPIED) && bedState.get(Properties.OCCUPIED)) {
                        companion.getWorld().setBlockState(bedPos, bedState.with(Properties.OCCUPIED, false));
                    }
                }
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[UtilityTaskController] Swallowed exception", ignored); // Non-critical: bed state cleanup
            }
            this.lastRespawnStatus = "utility:wake_up:tick=" + Math.max(0L, currentTick) + ":phantom_safe=true";
            this.sleepPoseStartTick = -1L;
        }
    }

    private boolean handlePlayerCommandInterrupt(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return false;
        }
        if (shouldInterruptForPlayerCommand(companion, currentTick)) {
            interruptUtilityTask(companion, currentTick);
            return true;
        }
        if (this.savedUtilityState != null
            && !companion.getBehaviorSettings().hasRecentPlayerCommandHold(currentTick)
            && companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()
            && companion.getBehaviorSettings().getRequestedRecoveryMode().isBlank()) {
            return resumeInterruptedUtilityTask(companion, currentTick);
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
        return !firstNonBlank(
            companion.getBehaviorSettings().getRequestedUtilityAction(),
            companion.getBehaviorSettings().getRequestedRecoveryMode()
        ).isBlank();
    }

    private void interruptUtilityTask(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return;
        }
        if (this.savedUtilityState == null) {
            String activeAction = firstNonBlank(
                companion.getBehaviorSettings().getRequestedUtilityAction(),
                companion.getBehaviorSettings().getRequestedRecoveryMode()
            );
            if (!activeAction.isBlank()) {
                BlockPos stationPos = parseUtilityTargetPos(companion.getBehaviorSettings().getRequestedUtilityTarget());
                if (stationPos == null) {
                    stationPos = this.originPosition == null ? companion.getBlockPos() : this.originPosition;
                }
                ItemStack[] materials = new ItemStack[] {
                    companion.getMainHandStack().copy(),
                    companion.getOffHandStack().copy()
                };
                int progress = Math.max(0, this.utilityRetryCounts.getOrDefault(activeAction, 0) + ("fish".equals(activeAction) ? this.fishingCatchCount : 0));
                this.savedUtilityState = new SavedUtilityState(
                    activeAction,
                    companion.getBehaviorSettings().getRequestedUtilityTarget(),
                    stationPos == null ? companion.getBlockPos().toImmutable() : stationPos.toImmutable(),
                    materials,
                    progress,
                    currentTick
                );
            }
        }
        companion.getNavigation().stop();
        companion.getBehaviorSettings().setRequestedUtilityAction("");
        companion.getBehaviorSettings().setRequestedUtilityTarget("");
        companion.getBehaviorSettings().setRequestedRecoveryMode("");
        if (this.savedUtilityState != null) {
            String summary = "utility:interrupt:action=" + this.savedUtilityState.action()
                + ":progress=" + Math.max(0, this.savedUtilityState.progress())
                + ":station=" + formatPos(this.savedUtilityState.stationPos())
                + ":materials=" + describeUtilityMaterials(this.savedUtilityState.materials());
            companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, summary, "interrupted", currentTick);
            companion.getMemorySystem().record(MemoryEventType.OBSERVATION, summary, 1, currentTick, this.savedUtilityState.stationPos());
            rememberUtilityReport(summary);
        }
    }

    private boolean resumeInterruptedUtilityTask(CompanionEntity companion, long currentTick) {
        if (companion == null || this.savedUtilityState == null) {
            return false;
        }
        BlockPos stationPos = this.savedUtilityState.stationPos() == null ? companion.getBlockPos() : this.savedUtilityState.stationPos();
        if (companion.squaredDistanceTo(stationPos.getX() + 0.5D, stationPos.getY(), stationPos.getZ() + 0.5D) > 6.25D) {
            if (!startUtilityTravel(companion, stationPos, "resume_utility", 1.0D)) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("utility:resume:blocked:station=" + formatPos(stationPos));
                this.savedUtilityState = null;
            }
            return true;
        }
        companion.getBehaviorSettings().setRequestedUtilityAction(this.savedUtilityState.action());
        companion.getBehaviorSettings().setRequestedUtilityTarget(
            this.savedUtilityState.target() == null || this.savedUtilityState.target().isBlank()
                ? formatPos(stationPos)
                : this.savedUtilityState.target()
        );
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            "utility:resume:action=" + this.savedUtilityState.action()
                + ":progress=" + Math.max(0, this.savedUtilityState.progress())
                + ":materials=" + describeUtilityMaterials(this.savedUtilityState.materials())
        );
        rememberUtilityReport(companion.getBehaviorSettings().getLastWorkCycleSummary());
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, companion.getBehaviorSettings().getLastWorkCycleSummary(), 1, currentTick, stationPos);
        this.savedUtilityState = null;
        return true;
    }

    private String describeUtilityMaterials(ItemStack[] materials) {
        if (materials == null || materials.length == 0) {
            return "none";
        }
        List<String> tokens = new ArrayList<>();
        for (ItemStack stack : materials) {
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            tokens.add(Registries.ITEM.getId(stack.getItem()).getPath() + "=" + stack.getCount());
        }
        return tokens.isEmpty() ? "none" : String.join(",", tokens);
    }

    private String loadFurnaceFuel(
        CompanionEntity companion,
        BlockPos furnacePos,
        AbstractFurnaceBlockEntity furnace,
        String furnaceContext
    ) {
        if (companion == null || furnace == null || furnacePos == null) {
            return "";
        }
        if (!furnace.getStack(FURNACE_FUEL_SLOT).isEmpty()) {
            return "";
        }
        ItemStack fuel = this.inventoryController.extractFuelItem();
        if (fuel.isEmpty()) {
            return "";
        }
        furnace.setStack(FURNACE_FUEL_SLOT, fuel.copy());
        furnace.markDirty();
        this.utilityTrackedPositions.put("furnace", furnacePos.toImmutable());
        return firstNonBlank(
            this.utilityFurnaceManager.fuelAddedCode(Registries.ITEM.getId(fuel.getItem()).getPath(), fuel.getCount(), furnaceContext, this.utilityFailureCount),
            "utility:furnace:fuel_added=" + fuel.getCount() + ":type=" + Registries.ITEM.getId(fuel.getItem()).getPath()
        );
    }

    private String loadFurnaceInput(
        CompanionEntity companion,
        BlockPos furnacePos,
        AbstractFurnaceBlockEntity furnace,
        String furnaceContext
    ) {
        if (companion == null || furnace == null || furnacePos == null || !furnace.getStack(FURNACE_INPUT_SLOT).isEmpty()) {
            return "";
        }
        String requestedTarget = companion.getBehaviorSettings().getRequestedUtilityTarget();
        ItemStack input = this.inventoryController.extractSmeltInput(requestedTarget == null || requestedTarget.isBlank() ? selectPrimarySmeltTarget() : requestedTarget);
        if (input.isEmpty()) {
            return "";
        }
        furnace.setStack(FURNACE_INPUT_SLOT, input.copy());
        furnace.markDirty();
        this.utilityTrackedPositions.put("furnace_input", furnacePos.toImmutable());
        return "utility:furnace:input=" + Registries.ITEM.getId(input.getItem()).getPath() + ":count=" + input.getCount();
    }

    private String collectFurnaceOutput(
        CompanionEntity companion,
        BlockPos furnacePos,
        AbstractFurnaceBlockEntity furnace,
        String furnaceContext
    ) {
        if (companion == null || furnace == null || furnacePos == null) {
            return "";
        }
        ItemStack output = furnace.getStack(FURNACE_OUTPUT_SLOT);
        if (output == null || output.isEmpty()) {
            return "";
        }
        ItemStack collected = output.copy();
        furnace.setStack(FURNACE_OUTPUT_SLOT, ItemStack.EMPTY);
        furnace.markDirty();
        this.inventoryController.returnStack(collected);
        this.utilityTrackedPositions.put("furnace_output", furnacePos.toImmutable());
        return firstNonBlank(
            this.utilityFurnaceManager.retrievedCode(Registries.ITEM.getId(collected.getItem()).getPath(), collected.getCount(), furnaceContext, this.utilityFailureCount),
            "utility:furnace:retrieved=" + collected.getCount() + ":item=" + Registries.ITEM.getId(collected.getItem()).getPath()
        );
    }

    private String manageRespawnPoint(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        if (this.lastRespawnCheckTick != Long.MIN_VALUE && currentTick - this.lastRespawnCheckTick < RESPAWN_CHECK_INTERVAL) {
            return "";
        }
        this.lastRespawnCheckTick = currentTick;
        BlockPos bedPos = resolveBedTarget(companion);
        if (bedPos != null) {
            registerBed(bedPos);
            this.utilityTrackedPositions.put("respawn_bed", bedPos.toImmutable());
            String status = "utility:respawn:confirmed=" + formatPos(bedPos);
            if (!status.equals(this.lastRespawnStatus)) {
                this.lastRespawnStatus = status;
                return status;
            }
            return "";
        }
        if (this.rememberedBedPos != null) {
            this.rememberedBedPos = null;
            this.utilityTrackedPositions.remove("respawn_bed");
        }
        this.lastRespawnStatus = "utility:respawn:missing";
        return this.lastRespawnStatus;
    }

    private String queueWeatherShelter(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getWorld() == null || !companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()) {
            return "";
        }
        if (!companion.getWorld().isRaining() && !companion.getWorld().isThundering()) {
            return "";
        }
        if (!companion.getWorld().isSkyVisible(companion.getBlockPos())) {
            return "";
        }
        companion.getBehaviorSettings().setRequestedUtilityAction("secure_shelter");
        companion.getBehaviorSettings().setRequestedUtilityTarget(formatPos(companion.getBlockPos()));
        return "utility:weather_shelter:queued:tick=" + Math.max(0L, currentTick);
    }

    private String weatherShelterStatus(CompanionEntity companion, long currentTick) {
        return secureShelterStatus(companion, currentTick).status();
    }

    private ComfortStatus secureShelterStatus(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getWorld() == null) {
            return new ComfortStatus(null, "");
        }
        String weather = companion.getWorld().isThundering() ? "thunder" : (companion.getWorld().isRaining() ? "rain" : "clear");
        BlockPos shelterPos = resolveShelterTarget(companion);
        if (shelterPos == null) {
            return new ComfortStatus(null, this.utilityWeatherResponse.emitCode(weather, firstNonBlank(this.lastUtilityReport, "seek_shelter"), this.utilityFailureCount));
        }
        if (companion.squaredDistanceTo(shelterPos.getX() + 0.5D, shelterPos.getY(), shelterPos.getZ() + 0.5D) > 4.0D) {
            if (!startDangerTravel(companion, shelterPos, "shelter", weather, currentTick)) {
                return new ComfortStatus(shelterPos, "survival:travel:mode=shelter:cause=" + weather + ":blocked=true:target=" + formatPos(shelterPos));
            }
            return new ComfortStatus(shelterPos, "survival:travel:mode=shelter:cause=" + weather + ":target=" + formatPos(shelterPos) + ":anchor=" + shelterAnchorType(companion, shelterPos));
        }
        this.utilityTrackedPositions.put("weather_shelter", shelterPos.toImmutable());
        companion.getMemorySystem().rememberPointOfInterest("shelter", "shelter", shelterPos, currentTick);
        rememberDangerSafeAnchor(companion, shelterPos, currentTick, "shelter");
        String shelterLightStatus = "";
        if (companion.getWorld().getLightLevel(LightType.BLOCK, shelterPos) < AUTO_TORCH_LIGHT_THRESHOLD) {
            AutoTorchPlacer.TorchPlacement placement = resolveTorchPlacement(companion, shelterPos);
            if (placement != null) {
                shelterLightStatus = placeTorch(companion, placement, currentTick, "secure_shelter");
            }
        }
        String comfortStatus = "";
        BlockPos comfortCampfire = findNearbyComfortCampfire(companion);
        if (comfortCampfire != null && companion.getFrozenTicks() > 0) {
            comfortStatus = campfireComfortStatus(companion, currentTick, "warm").status();
        }
        return new ComfortStatus(shelterPos, firstNonBlank(
            comfortStatus,
            shelterLightStatus,
            this.utilityWeatherResponse.emitCode(weather, firstNonBlank(this.lastUtilityReport, "seek_shelter"), this.utilityFailureCount),
            "utility:secure_shelter:secured=" + formatPos(shelterPos) + ":weather=" + weather + ":anchor=" + shelterAnchorType(companion, shelterPos)
        ));
    }

    private BlockPos findNearbyShelterPos(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return null;
        }
        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(center.add(-8, -2, -8), center.add(8, 3, 8))) {
            if (!companion.getWorld().getBlockState(pos).isAir()
                || !companion.getWorld().getBlockState(pos.up()).isAir()
                || companion.getWorld().isSkyVisible(pos)) {
                continue;
            }
            double distance = center.getSquaredDistance(pos);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = pos.toImmutable();
            }
        }
        return best;
    }

    private BlockPos resolveShelterTarget(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return null;
        }
        BlockPos remembered = companion.getMemorySystem().findNearestPointOfInterest("home", companion.getBlockPos(), 96.0D)
            .map(poi -> poi.position().toImmutable())
            .or(() -> companion.getMemorySystem().findNearestPointOfInterest("shelter", companion.getBlockPos(), 96.0D)
                .map(poi -> poi.position().toImmutable()))
            .filter(this::isValidShelterAnchor)
            .orElse(null);
        if (remembered != null) {
            return remembered;
        }
        BlockPos trackedShelter = this.utilityTrackedPositions.get("weather_shelter");
        if (isValidShelterAnchor(trackedShelter)) {
            return trackedShelter.toImmutable();
        }
        BlockPos campfireShelter = findNearbyComfortCampfire(companion);
        if (campfireShelter != null) {
            return campfireShelter;
        }
        return findNearbyShelterPos(companion);
    }

    private boolean isValidShelterAnchor(BlockPos pos) {
        return pos != null;
    }

    private String shelterAnchorType(CompanionEntity companion, BlockPos shelterPos) {
        if (shelterPos == null || companion == null || companion.getWorld() == null) {
            return "none";
        }
        BlockState state = companion.getWorld().getBlockState(shelterPos);
        if (state.isOf(Blocks.CAMPFIRE) || state.isOf(Blocks.SOUL_CAMPFIRE)) {
            return "campfire";
        }
        if (companion.getMemorySystem().findNearestPointOfInterest("home", companion.getBlockPos(), 4.0D)
            .map(poi -> poi.position().equals(shelterPos))
            .orElse(false)) {
            return "home";
        }
        if (companion.getMemorySystem().findNearestPointOfInterest("shelter", companion.getBlockPos(), 4.0D)
            .map(poi -> poi.position().equals(shelterPos))
            .orElse(false)) {
            return "remembered";
        }
        return "nearby_cover";
    }

    private String queueCampfireComfort(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getWorld() == null || !companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()) {
            return "";
        }
        if (this.lastComfortActionTick != Long.MIN_VALUE && currentTick - this.lastComfortActionTick < COMFORT_ACTION_INTERVAL) {
            return "";
        }
        java.util.List<HostileEntity> hostiles = companion.getWorld().getEntitiesByClass(
            HostileEntity.class,
            companion.getBoundingBox().expand(NIGHT_WATCH_RADIUS),
            HostileEntity::isAlive
        );
        if (!hostiles.isEmpty()) {
            return "";
        }
        BlockPos campfirePos = findNearbyComfortCampfire(companion);
        if (campfirePos == null) {
            return "";
        }
        boolean cold = companion.getFrozenTicks() > 0 || companion.getWorld().isRaining() || companion.getWorld().isThundering();
        boolean rest = !cold && currentTick < NIGHT_START_TIME && companion.getHealth() < companion.getMaxHealth();
        if (!cold && !rest) {
            return "";
        }
        this.lastComfortActionTick = currentTick;
        companion.getBehaviorSettings().setRequestedUtilityAction(cold ? "warm_at_campfire" : "rest_at_campfire");
        companion.getBehaviorSettings().setRequestedUtilityTarget(formatPos(campfirePos));
        return "utility:campfire:" + (cold ? "warm" : "rest") + "_queued:pos=" + formatPos(campfirePos) + ":tick=" + Math.max(0L, currentTick);
    }

    private ComfortStatus campfireComfortStatus(CompanionEntity companion, long currentTick, String mode) {
        if (companion == null || companion.getWorld() == null) {
            return new ComfortStatus(null, "");
        }
        BlockPos campfirePos = parseUtilityTargetPos(companion.getBehaviorSettings().getRequestedUtilityTarget());
        if (campfirePos == null || !companionBlockMatchesEither(companion, campfirePos, Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE)) {
            campfirePos = findNearbyComfortCampfire(companion);
        }
        if (campfirePos == null) {
            return new ComfortStatus(null, "");
        }
        if (companion.squaredDistanceTo(campfirePos.getX() + 0.5D, campfirePos.getY(), campfirePos.getZ() + 0.5D) > 6.25D) {
            String cause = "warm".equals(mode) ? "freeze" : "recover";
            if (!startDangerTravel(companion, campfirePos, mode, cause, currentTick)) {
                return new ComfortStatus(campfirePos, "survival:travel:mode=" + mode + ":cause=" + cause + ":blocked=true:target=" + formatPos(campfirePos));
            }
            return new ComfortStatus(campfirePos, "survival:travel:mode=" + mode + ":cause=" + cause + ":target=" + formatPos(campfirePos));
        }
        BlockState state = companion.getWorld().getBlockState(campfirePos);
        boolean lit = !state.contains(Properties.LIT) || state.get(Properties.LIT);
        if (state.contains(Properties.LIT) && !lit) {
            companion.getWorld().setBlockState(campfirePos, state.with(Properties.LIT, true));
            companion.swingHand(Hand.MAIN_HAND);
            lit = true;
        }
        companion.getNavigation().stop();
        companion.getLookControl().lookAt(campfirePos.getX() + 0.5D, campfirePos.getY() + 0.35D, campfirePos.getZ() + 0.5D);
        companion.setPose("rest".equals(mode) ? EntityPose.CROUCHING : EntityPose.STANDING);
        this.utilityTrackedPositions.put("campfire", campfirePos.toImmutable());
        companion.getMemorySystem().rememberPointOfInterest(utilityBlockPoiKind("campfire"), "campfire", campfirePos, currentTick);
        rememberDangerSafeAnchor(companion, campfirePos, currentTick, "campfire");
        if (companion.getWorld() != null) {
            companion.getEmotionController().requestTransition("rest".equals(mode) ? EmotionState.CALM : EmotionState.HAPPY, "utility_runtime", currentTick);
            this.lastUtilityEmotion = "rest".equals(mode) ? "utility:emotion=calm" : "utility:emotion=happy";
        }
        return new ComfortStatus(
            campfirePos,
            "utility:campfire:" + mode + ":lit=" + lit + ":cover=" + (companion.getWorld().isSkyVisible(campfirePos) ? "open" : "covered") + ":pos=" + formatPos(campfirePos)
        );
    }

    private BlockPos findNearbyComfortCampfire(CompanionEntity companion) {
        return findNearbySpecificBlock(companion, Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE);
    }

    private BlockPos findNearbyFlower(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return null;
        }
        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(center.add(-6, -1, -6), center.add(6, 2, 6))) {
            if (!isFlowerBlock(companion.getWorld().getBlockState(pos))) {
                continue;
            }
            double distance = center.getSquaredDistance(pos);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = pos.toImmutable();
            }
        }
        return best;
    }

    private List<String> nearbyFlowerIds(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return List.of();
        }
        List<String> flowers = new java.util.ArrayList<>();
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-6, -1, -6), center.add(6, 2, 6))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (!isFlowerBlock(state)) {
                continue;
            }
            flowers.add(Registries.BLOCK.getId(state.getBlock()).getPath());
            if (flowers.size() >= 6) {
                break;
            }
        }
        return flowers;
    }

    private int countNearbyFlowerPots(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return 0;
        }
        int count = 0;
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-6, -1, -6), center.add(6, 2, 6))) {
            if (companion.getWorld().getBlockState(pos).isOf(Blocks.FLOWER_POT)) {
                count++;
            }
        }
        return count;
    }

    private boolean isFlowerBlock(BlockState state) {
        return state != null && state.isIn(BlockTags.FLOWERS);
    }

    private List<ItemFrameEntity> findNearbyItemFrames(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return List.of();
        }
        return companion.getWorld().getEntitiesByClass(
            ItemFrameEntity.class,
            companion.getBoundingBox().expand(8.0D),
            entity -> entity.isAlive()
        ).stream().sorted(java.util.Comparator.comparingDouble(companion::squaredDistanceTo)).toList();
    }

    private String nextFrameItemCandidate() {
        return this.inventoryController.snapshotStoredItemCounts().entrySet().stream()
            .filter(entry -> entry.getValue() > 0)
            .sorted((left, right) -> Double.compare(
                frameDisplayScore(right.getKey(), right.getValue()),
                frameDisplayScore(left.getKey(), left.getValue())
            ))
            .map(Map.Entry::getKey)
            .map(this::normalizeItem)
            .filter(itemId -> !itemId.isBlank())
            .findFirst()
            .orElse("");
    }

    private double frameDisplayScore(String itemId, int count) {
        net.minecraft.item.Item item = resolveItemById(itemId);
        if (item == Items.AIR) {
            return Double.NEGATIVE_INFINITY;
        }
        double score = Math.max(0, count);
        if (item instanceof net.minecraft.item.BlockItem) {
            score -= 0.5D;
        }
        ItemStack preview = new ItemStack(item);
        if (preview.isDamageable()) {
            score -= 0.25D;
        }
        if (preview.contains(DataComponentTypes.JUKEBOX_PLAYABLE)) {
            score += 1.0D;
        }
        return score;
    }

    private boolean setItemFrameStack(ItemFrameEntity frame, ItemStack stack) {
        if (frame == null || stack == null || stack.isEmpty()) {
            return false;
        }
        try {
            java.lang.reflect.Method method = frame.getClass().getMethod("setHeldItemStack", ItemStack.class, boolean.class);
            method.invoke(frame, stack, true);
            return true;
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }

    private ItemStack createItemStackForFrame(String itemId) {
        net.minecraft.item.Item item = resolveItemById(itemId);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    private net.minecraft.item.Item resolveItemById(String itemId) {
        String normalized = normalizeItem(itemId);
        if (normalized.isBlank()) {
            return Items.AIR;
        }
        try {
            Identifier identifier = Identifier.tryParse(normalized.contains(":") ? normalized : "minecraft:" + normalized);
            return identifier == null ? Items.AIR : Registries.ITEM.getOptionalValue(identifier).orElse(Items.AIR);
        } catch (RuntimeException ignored) {
            return Items.AIR;
        }
    }

    private String autoEquipArmor(CompanionEntity companion, long currentTick) {
        if (companion == null) {
            return "";
        }
        if (this.lastArmorCheckTick != Long.MIN_VALUE && currentTick - this.lastArmorCheckTick < ARMOR_CHECK_INTERVAL) {
            return "";
        }
        this.lastArmorCheckTick = currentTick;
        String equipped = firstNonBlank(
            equipBestArmorSlot(companion, "helmet", EquipmentSlot.HEAD),
            equipBestArmorSlot(companion, "chestplate", EquipmentSlot.CHEST),
            equipBestArmorSlot(companion, "leggings", EquipmentSlot.LEGS),
            equipBestArmorSlot(companion, "boots", EquipmentSlot.FEET)
        );
        return equipped;
    }

    private String equipBestArmorSlot(CompanionEntity companion, String target, EquipmentSlot slot) {
        java.util.List<ItemStack> extracted = this.inventoryController.extractMatchingStacks(target);
        if (extracted.isEmpty()) {
            return "";
        }
        ItemStack current = companion.getEquippedStack(slot);
        ItemStack best = ItemStack.EMPTY;
        int bestScore = armorScore(current);
        boolean selectedFromInventory = false;
        for (ItemStack candidate : extracted) {
            int candidateScore = armorScore(candidate);
            if (candidateScore > bestScore) {
                if (!best.isEmpty() && best != current) {
                    this.inventoryController.returnStack(best.copy());
                }
                best = candidate.copy();
                bestScore = candidateScore;
                selectedFromInventory = true;
            } else {
                this.inventoryController.returnStack(candidate);
            }
        }
        if (!selectedFromInventory || best.isEmpty()) {
            return "";
        }
        if (!current.isEmpty()) {
            this.inventoryController.returnStack(current.copy());
        }
        companion.equipStack(slot, best.copy());
        this.utilityTrackedPositions.put("armor_" + slot.name().toLowerCase(java.util.Locale.ROOT), companion.getBlockPos().toImmutable());
        return "utility:armor:equip=" + Registries.ITEM.getId(best.getItem()).getPath() + ":slot=" + slot.name().toLowerCase(java.util.Locale.ROOT);
    }

    private String autoSelectTool(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        if (this.lastToolSelectTick != Long.MIN_VALUE && currentTick - this.lastToolSelectTick < TORCH_PLACE_DELAY_TICKS) {
            return "";
        }
        BlockPos frontPos = companion.getBlockPos().offset(companion.getHorizontalFacing());
        BlockState frontState = companion.getWorld().getBlockState(frontPos);
        if (frontState == null || frontState.isAir()) {
            return "";
        }
        String blockId = Registries.BLOCK.getId(frontState.getBlock()).getPath();
        java.util.Optional<InventoryController.EquippedItem> bestTool = this.inventoryController.extractBestToolForBlock(blockId, 1);
        if (bestTool.isEmpty()) {
            return "";
        }
        ItemStack currentMainhand = companion.getEquippedStack(EquipmentSlot.MAINHAND);
        if (!currentMainhand.isEmpty()) {
            String currentId = Registries.ITEM.getId(currentMainhand.getItem()).getPath();
            String nextId = Registries.ITEM.getId(bestTool.get().stack().getItem()).getPath();
            if (currentId.equals(nextId)) {
                this.inventoryController.returnStack(bestTool.get().stack().copy());
                return "";
            }
            this.inventoryController.returnStack(currentMainhand.copy());
        }
        companion.equipStack(bestTool.get().slot(), bestTool.get().stack().copy());
        this.lastToolSelectTick = currentTick;
        this.lastToolStatus = "utility:tool:selected=" + Registries.ITEM.getId(bestTool.get().stack().getItem()).getPath() + ":block=" + blockId;
        return this.lastToolStatus;
    }

    private String monitorDurability(CompanionEntity companion, long currentTick) {
        if (companion == null) {
            return "";
        }
        if (this.lastDurabilityCheckTick != Long.MIN_VALUE && currentTick - this.lastDurabilityCheckTick < DURABILITY_CHECK_INTERVAL) {
            return "";
        }
        this.lastDurabilityCheckTick = currentTick;
        for (EquipmentSlot slot : java.util.List.of(EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            ItemStack equipped = companion.getEquippedStack(slot);
            if (equipped.isEmpty() || !equipped.isDamageable() || equipped.getMaxDamage() <= 0) {
                continue;
            }
            double ratio = (double) Math.max(0, equipped.getMaxDamage() - equipped.getDamage()) / (double) equipped.getMaxDamage();
            if (ratio <= DURABILITY_STOP_RATIO) {
                String replacement = replaceLowDurabilityGear(companion, slot, equipped);
                if (!replacement.isBlank()) {
                    this.lastDurabilityStatus = replacement;
                    return replacement;
                }
                this.lastDurabilityStatus = "utility:durability:critical=" + Registries.ITEM.getId(equipped.getItem()).getPath() + ":slot=" + slot.name().toLowerCase(java.util.Locale.ROOT);
                return this.lastDurabilityStatus;
            }
            if (ratio <= DURABILITY_WARN_RATIO) {
                this.lastDurabilityStatus = "utility:durability:warn=" + Registries.ITEM.getId(equipped.getItem()).getPath() + ":slot=" + slot.name().toLowerCase(java.util.Locale.ROOT);
                return this.lastDurabilityStatus;
            }
        }
        this.lastDurabilityStatus = "";
        return "";
    }

    private String replaceLowDurabilityGear(CompanionEntity companion, EquipmentSlot slot, ItemStack equipped) {
        String currentId = equipped == null || equipped.isEmpty() ? "" : Registries.ITEM.getId(equipped.getItem()).getPath();
        String target = slot == EquipmentSlot.HEAD ? "helmet"
            : slot == EquipmentSlot.CHEST ? "chestplate"
            : slot == EquipmentSlot.LEGS ? "leggings"
            : slot == EquipmentSlot.FEET ? "boots"
            : currentId.contains("axe") ? "axe"
            : currentId.contains("shovel") ? "shovel"
            : currentId.contains("hoe") ? "hoe"
            : currentId.contains("sword") ? "sword"
            : "pickaxe";
        java.util.List<ItemStack> extracted = this.inventoryController.extractMatchingStacks(target);
        if (extracted.isEmpty()) {
            return "";
        }
        ItemStack replacement = extracted.getFirst();
        for (int index = 1; index < extracted.size(); index++) {
            this.inventoryController.returnStack(extracted.get(index));
        }
        this.inventoryController.returnStack(equipped.copy());
        companion.equipStack(slot, replacement.copy());
        return "utility:durability:replaced=" + Registries.ITEM.getId(replacement.getItem()).getPath() + ":slot=" + slot.name().toLowerCase(java.util.Locale.ROOT);
    }

    private int armorScore(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        String itemId = Registries.ITEM.getId(stack.getItem()).getPath();
        int materialScore = itemId.contains("netherite") ? 5
            : itemId.contains("diamond") ? 4
            : itemId.contains("iron") ? 3
            : itemId.contains("chainmail") ? 2
            : itemId.contains("gold") ? 1
            : itemId.contains("leather") ? 1
            : 0;
        int remaining = stack.isDamageable() ? Math.max(0, stack.getMaxDamage() - stack.getDamage()) : 1000;
        return materialScore * 1000 + remaining;
    }

    private void tickPlaceTorch(CompanionEntity companion) {
        BlockPos requestedPos = parseUtilityTargetPos(companion.getBehaviorSettings().getRequestedUtilityTarget());
        AutoTorchPlacer.TorchPlacement placement = requestedPos == null
            ? resolveTorchPlacement(companion, companion.getBlockPos())
            : resolveTorchPlacement(companion, requestedPos);
        if (placement == null) {
            fail(companion, "utility:torch:no_target", "utility:failed:torch-no-target");
            clear(companion);
            return;
        }
        String status = placeTorch(companion, placement, companion.getWorld().getTime(), "manual_torch");
        if (status.isBlank()) {
            fail(companion, "utility:torch:not_placed", "utility:failed:torch-not-placed", placement.pos());
            clear(companion);
            return;
        }
        completeUtilityAction(companion, "place_torch", status, placement.pos());
    }

    private void tickManageTorchStock(CompanionEntity companion) {
        int torchCount = this.inventoryController.countMatchingTarget("torch");
        String torchContext = firstNonBlank(this.lastUtilityReport, "manage_torch_stock");
        String summary;
        if (torchCount >= TORCH_MIN_STOCK) {
            summary = "utility:torch_stock:ok=" + torchCount;
        } else if (this.inventoryController.countMatchingTarget("coal") > 0 && this.inventoryController.countMatchingTarget("stick") > 0) {
            summary = this.inventoryController.craftRecipe("torch")
                .map(stack -> {
                    this.inventoryController.returnStack(stack);
                    this.utilityTrackedPositions.put("torch_stock", companion.getBlockPos().toImmutable());
                    return "utility:torch_stock:crafted=" + stack.getCount() + ":total=" + this.inventoryController.countMatchingTarget("torch");
                })
                .orElse("");
        } else if (this.tradeTaskController != null) {
            summary = this.tradeTaskController.requestCommodity("torch", Math.max(1, TORCH_MIN_STOCK - torchCount), "utility");
        } else {
            summary = "";
        }
        summary = firstNonBlank(
            summary,
            this.utilityLightPlacer.emitCode(0, companion.getWorld().getLightLevel(companion.getBlockPos()), "torch"),
            this.utilityFallbackFinder.emitCode(
                "manage_torch_stock",
                this.utilityFallbackFinder.chooseFallback(
                    "manage_torch_stock",
                    false,
                    this.inventoryController.countMatchingTarget("coal") > 0,
                    torchContext,
                    this.utilityFailureCount
                ),
                torchContext,
                this.utilityFailureCount
            )
        );
        completeUtilityAction(companion, "manage_torch_stock", summary, companion.getBlockPos());
    }

    private void tickPlaceWater(CompanionEntity companion) {
        long currentTick = companion.getWorld().getTime();
        if (currentTick - this.lastWaterInteractTick < WATER_PLACE_DELAY_TICKS) {
            return;
        }
        BlockPos targetPos = parseUtilityTargetPos(companion.getBehaviorSettings().getRequestedUtilityTarget());
        BlockPos waterPos = targetPos == null ? findNearbyWaterPlacement(companion) : targetPos;
        if (waterPos == null) {
            fail(companion, "utility:water:no_target", "utility:failed:water-no-target");
            clear(companion);
            return;
        }
        String status = placeWater(companion, waterPos, currentTick);
        if (status.isBlank()) {
            fail(companion, "utility:water:not_placed", "utility:failed:water-not-placed", waterPos);
            clear(companion);
            return;
        }
        completeUtilityAction(companion, "place_water", status, waterPos);
    }

    private void tickCollectWater(CompanionEntity companion) {
        long currentTick = companion.getWorld().getTime();
        if (currentTick - this.lastWaterInteractTick < WATER_PLACE_DELAY_TICKS) {
            return;
        }
        BlockPos targetPos = parseUtilityTargetPos(companion.getBehaviorSettings().getRequestedUtilityTarget());
        BlockPos waterPos = targetPos == null ? findNearbyWaterSource(companion) : targetPos;
        if (waterPos == null) {
            fail(companion, "utility:water:no_source", "utility:failed:water-no-source");
            clear(companion);
            return;
        }
        String status = collectWater(companion, waterPos, currentTick);
        if (status.isBlank()) {
            fail(companion, "utility:water:not_collected", "utility:failed:water-not-collected", waterPos);
            clear(companion);
            return;
        }
        completeUtilityAction(companion, "collect_water", status, waterPos);
    }

    private void tickCookCampfire(CompanionEntity companion) {
        BlockPos campfirePos = findNearbySpecificBlock(companion, Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE);
        if (campfirePos == null) {
            fail(companion, "utility:campfire:no_target", "utility:failed:campfire-no-target");
            clear(companion);
            return;
        }
        String status = cookOnCampfire(companion, campfirePos, companion.getWorld().getTime());
        if (status.isBlank()) {
            fail(companion, "utility:campfire:not_cooked", "utility:failed:campfire-not-cooked", campfirePos);
            clear(companion);
            return;
        }
        completeUtilityAction(companion, "cook_campfire", status, campfirePos);
    }

    private void tickFish(CompanionEntity companion) {
        long currentTick = companion.getWorld().getTime();
        BlockPos waterPos = resolveFishingWaterTarget(companion);
        if (waterPos == null) {
            resetFishingState(false);
            fail(companion, "utility:fishing:no_target", "utility:failed:fishing-no-target");
            clear(companion);
            return;
        }
        if (!ensureFishingRodEquipped(companion)) {
            resetFishingState(false);
            fail(companion, "utility:fishing:no_rod", "utility:failed:fishing-no-rod", waterPos);
            clear(companion);
            return;
        }
        if (companion.squaredDistanceTo(waterPos.getX() + 0.5D, waterPos.getY(), waterPos.getZ() + 0.5D) > FISHING_CAST_RANGE * FISHING_CAST_RANGE) {
            companion.getNavigation().startMovingTo(waterPos.getX() + 0.5D, waterPos.getY(), waterPos.getZ() + 0.5D, 1.0D);
            return;
        }
        FishingRuntimeState state = tickFishingRuntime(companion, waterPos, currentTick);
        if (!state.status().isBlank()) {
            this.lastFishingStatus = state.status();
            rememberUtilityReport(state.status());
            companion.getBehaviorSettings().setLastWorkCycleSummary(state.status());
        }
        if (state.terminalFailure()) {
            fail(companion, state.status(), "utility:failed:fishing-runtime", waterPos);
            clear(companion);
            return;
        }
        if (!state.terminalSuccess()) {
            return;
        }
        completeUtilityAction(companion, "fish", state.status(), waterPos);
    }

    private void tickOperateUtilityBlock(CompanionEntity companion, String action) {
        String normalizedAction = action == null || action.isBlank() ? "toggle_block" : action;
        BlockPos targetPos = switch (normalizedAction) {
            case "operate_door" -> findNearbyUtilityBlockByTarget(companion, "door");
            case "operate_trapdoor" -> findNearbyUtilityBlockByTarget(companion, "trapdoor");
            case "operate_fence_gate" -> findNearbyUtilityBlockByTarget(companion, "fence_gate");
            case "operate_lever" -> findNearbyUtilityBlockByTarget(companion, "lever");
            case "operate_button" -> findNearbyUtilityBlockByTarget(companion, "button");
            default -> null;
        };
        if (targetPos == null) {
            fail(companion, "utility:block:no_target", "utility:failed:block-no-target");
            clear(companion);
            return;
        }
        double range = ("operate_door".equals(normalizedAction) || "operate_trapdoor".equals(normalizedAction) || "operate_fence_gate".equals(normalizedAction))
            ? DOOR_INTERACT_RANGE
            : LEVER_INTERACT_RANGE;
        if (companion.squaredDistanceTo(targetPos.getX() + 0.5D, targetPos.getY(), targetPos.getZ() + 0.5D) > range * range) {
            companion.getNavigation().startMovingTo(targetPos.getX() + 0.5D, targetPos.getY(), targetPos.getZ() + 0.5D, 1.0D);
            return;
        }
        String status = switch (normalizedAction) {
            case "operate_door" -> operateDoor(companion, targetPos, companion.getWorld().getTime());
            case "operate_trapdoor" -> operateTrapdoor(companion, targetPos, companion.getWorld().getTime());
            case "operate_fence_gate" -> operateFenceGate(companion, targetPos, companion.getWorld().getTime());
            case "operate_lever" -> operateLever(companion, targetPos, companion.getWorld().getTime());
            case "operate_button" -> operateButton(companion, targetPos, companion.getWorld().getTime());
            default -> "";
        };
        if (status.isBlank()) {
            fail(companion, "utility:block:not_operated", "utility:failed:block-not-operated", targetPos);
            clear(companion);
            return;
        }
        completeUtilityAction(companion, normalizedAction, status, targetPos);
    }

    private String autoPlaceTorch(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        if (currentTick - this.lastTorchPlaceTick < TORCH_PLACE_DELAY_TICKS) {
            return "";
        }
        if (this.inventoryController.countMatchingTarget("torch") <= 0) {
            return "";
        }
        BlockPos currentPos = companion.getBlockPos();
        if (companion.getWorld().getLightLevel(LightType.BLOCK, currentPos) > AUTO_TORCH_LIGHT_THRESHOLD) {
            return "";
        }
        BlockPos lastTorchPos = this.utilityTrackedPositions.get("last_torch");
        if (lastTorchPos != null && lastTorchPos.getManhattanDistance(currentPos) < AUTO_TORCH_SPACING) {
            return "";
        }
        AutoTorchPlacer.TorchPlacement placement = resolveTorchPlacement(companion, currentPos);
        if (placement == null) {
            return "";
        }
        return placeTorch(companion, placement, currentTick, "auto_torch");
    }

    private String executeChestStorage(CompanionEntity companion, String context) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        Inventory storage = findNearbyStorageInventory(companion);
        BlockPos storagePos = findNearbyStoragePos(companion);
        if (storage == null || storagePos == null) {
            return "";
        }
        String stationStatus = ensureUtilityStationAccess(companion, storagePos, "organize_inventory", "chest");
        if (!stationStatus.isBlank()) {
            return stationStatus;
        }
        int beforeMoved = this.inventoryController.totalItemCount();
        boolean deposited = false;
        for (String itemId : java.util.List.of("cobblestone", "dirt", "gravel", "rotten_flesh", "glass_bottle", "bowl", "poisonous_potato")) {
            deposited |= this.inventoryController.storeMatchingInInventory(storage, itemId, 0);
        }
        boolean withdrew = false;
        if (this.inventoryController.countMatchingTarget("torch") < TORCH_MIN_STOCK) {
            withdrew |= this.inventoryController.retrieveMatchingFromInventory(storage, "torch", TORCH_MIN_STOCK - this.inventoryController.countMatchingTarget("torch"));
        }
        if (this.inventoryController.countMatchingTarget("coal") + this.inventoryController.countMatchingTarget("charcoal") < 8) {
            withdrew |= this.inventoryController.retrieveMatchingFromInventory(storage, "coal", 4);
        }
        if (this.inventoryController.countMatchingTarget("bread") + this.inventoryController.countMatchingTarget("cooked_beef") < 8) {
            withdrew |= this.inventoryController.retrieveMatchingFromInventory(storage, "bread", 4);
        }
        if (!deposited && !withdrew) {
            return "";
        }
        this.utilityTrackedPositions.put("storage", storagePos.toImmutable());
        rememberViewedStorage(companion, storagePos, storage);
        int afterMoved = this.inventoryController.totalItemCount();
        int delta = Math.max(1, Math.abs(beforeMoved - afterMoved));
        return firstNonBlank(
            this.utilityChestOrganizer.emitCode(1, delta, context, this.utilityFailureCount),
            this.utilityPoiAutoRegister.emitCode("chest", storagePos, context, this.utilityFailureCount),
            "utility:chest_transfer:delta=" + delta + ":pos=" + formatPos(storagePos)
        );
    }

    private String useComposter(CompanionEntity companion, String context) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        BlockPos composterPos = findNearbySpecificBlock(companion, Blocks.COMPOSTER);
        if (composterPos == null) {
            return "";
        }
        BlockState state = companion.getWorld().getBlockState(composterPos);
        if (!state.contains(Properties.LEVEL_8)) {
            return "";
        }
        int level = state.get(Properties.LEVEL_8);
        if (level >= 7) {
            companion.getWorld().setBlockState(composterPos, state.with(Properties.LEVEL_8, 0));
            this.inventoryController.returnStack(new ItemStack(Items.BONE_MEAL));
            this.utilityTrackedPositions.put("composter", composterPos.toImmutable());
            return "utility:composter:bone_meal=1:pos=" + formatPos(composterPos);
        }
        String compostItem = firstNonBlank(
            consumeOptionalItem("wheat_seeds"),
            consumeOptionalItem("beetroot_seeds"),
            consumeOptionalItem("wheat"),
            consumeOptionalItem("carrot"),
            consumeOptionalItem("potato")
        );
        if (compostItem.isBlank()) {
            return "";
        }
        companion.getWorld().setBlockState(composterPos, state.with(Properties.LEVEL_8, Math.min(7, level + 1)));
        this.utilityTrackedPositions.put("composter", composterPos.toImmutable());
        return "utility:composter:item=" + compostItem + ":level=" + Math.min(7, level + 1) + ":pos=" + formatPos(composterPos);
    }

    private String executeEnchantAtTable(CompanionEntity companion, String itemId, String enchantment, int level, String context) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        BlockPos tablePos = findNearbySpecificBlock(companion, Blocks.ENCHANTING_TABLE);
        if (tablePos == null) {
            return "";
        }
        String stationStatus = ensureUtilityStationAccess(companion, tablePos, "enchant", "enchanting_table");
        if (!stationStatus.isBlank()) {
            return stationStatus;
        }
        int bookshelves = companion.getWorld() instanceof ServerWorld serverWorld
            ? this.utilityEnchantController.optimizeBookshelfPlacement(tablePos, serverWorld)
            : 0;
        int lapisCost = Math.max(1, Math.min(3, level / 10));
        if (!this.utilityEnchantController.canEnchant(level, lapisCost, bookshelves)) {
            return this.utilityEnchantController.emitBookshelfCode(bookshelves);
        }
        if (!consumeInventoryItem("lapis_lazuli", lapisCost)) {
            return "";
        }
        if ("book".equals(normalizeItem(itemId)) && consumeInventoryItem("book", 1)) {
            this.inventoryController.returnStack(new ItemStack(Items.ENCHANTED_BOOK));
        }
        companion.swingHand(Hand.MAIN_HAND);
        this.utilityTrackedPositions.put("enchanting_table", tablePos.toImmutable());
        return firstNonBlank(
            this.utilityEnchantController.emitCode(itemId, enchantment, level, context, this.utilityFailureCount),
            "utility:enchant:item=" + normalizeItem(itemId) + ":enchantment=" + normalizeItem(enchantment) + ":lapis=" + lapisCost
        );
    }

    private String executeBrewingAtStand(CompanionEntity companion, String potionId, int batch, String context) {
        if (companion == null || companion.getWorld() == null || batch <= 0) {
            return "";
        }
        BlockPos brewingPos = findNearbySpecificBlock(companion, Blocks.BREWING_STAND);
        if (brewingPos == null) {
            return "";
        }
        String stationStatus = ensureUtilityStationAccess(companion, brewingPos, "brew_potion", "brewing_stand");
        if (!stationStatus.isBlank()) {
            return stationStatus;
        }
        UtilityBrewingController.BrewingRecipe recipe = this.utilityBrewingController.getRecipe(potionId);
        int safeBatch = Math.max(1, Math.min(3, batch));
        if (!consumeInventoryItem(recipe.ingredient(), safeBatch)) {
            return "";
        }
        if (!consumeInventoryItem("glass_bottle", safeBatch)) {
            this.inventoryController.returnStack(new ItemStack(resolveIngredientItem(recipe.ingredient()), safeBatch));
            return "";
        }
        if (this.inventoryController.countMatchingTarget("blaze_powder") > 0) {
            consumeInventoryItem("blaze_powder", 1);
        }
        companion.swingHand(Hand.MAIN_HAND);
        this.inventoryController.returnStack(new ItemStack(Items.POTION, safeBatch));
        this.utilityTrackedPositions.put("brewing_stand", brewingPos.toImmutable());
        return firstNonBlank(
            this.utilityBrewingController.emitCode(potionId, safeBatch, context, this.utilityFailureCount),
            "utility:brewing:potion=" + normalizeItem(potionId) + ":count=" + safeBatch + ":pos=" + formatPos(brewingPos)
        );
    }

    private String executeAnvilRepair(CompanionEntity companion, String itemId, String context) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        BlockPos anvilPos = findNearbySpecificBlock(companion, Blocks.ANVIL, Blocks.CHIPPED_ANVIL, Blocks.DAMAGED_ANVIL);
        if (anvilPos == null) {
            return "";
        }
        String stationStatus = ensureUtilityStationAccess(companion, anvilPos, "repair_gear", "anvil");
        if (!stationStatus.isBlank()) {
            return stationStatus;
        }
        ItemStack mainhand = companion.getEquippedStack(EquipmentSlot.MAINHAND);
        if (mainhand.isEmpty() || !mainhand.isDamageable() || !this.utilityRepairAdvisor.shouldRepair(mainhand)) {
            return "";
        }
        String material = repairMaterialFor(mainhand);
        if (material.isBlank() || !consumeInventoryItem(material, 1)) {
            return "";
        }
        ItemStack repaired = mainhand.copy();
        repaired.setDamage(Math.max(0, repaired.getDamage() - Math.max(1, repaired.getMaxDamage() / 2)));
        companion.swingHand(Hand.MAIN_HAND);
        companion.equipStack(EquipmentSlot.MAINHAND, repaired);
        this.utilityTrackedPositions.put("anvil", anvilPos.toImmutable());
        int cost = new UtilityAnvilController().calculateRepairCost(itemId, mainhand.getDamage(), 1);
        return firstNonBlank(
            this.utilityAnvilController.emitCode(normalizeItem(itemId), cost, true, context, this.utilityFailureCount),
            "utility:anvil:repaired=" + normalizeItem(itemId) + ":cost=" + cost + ":pos=" + formatPos(anvilPos)
        );
    }

    private String useGrindstone(CompanionEntity companion, String itemId, String context) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        BlockPos grindstonePos = findNearbySpecificBlock(companion, Blocks.GRINDSTONE);
        if (grindstonePos == null) {
            return "";
        }
        String stationStatus = ensureUtilityStationAccess(companion, grindstonePos, "repair_gear", "grindstone");
        if (!stationStatus.isBlank()) {
            return stationStatus;
        }
        if (!consumeInventoryItem("enchanted_book", 1)) {
            return "";
        }
        companion.swingHand(Hand.MAIN_HAND);
        this.inventoryController.returnStack(new ItemStack(Items.BOOK));
        this.inventoryController.returnStack(new ItemStack(Items.EXPERIENCE_BOTTLE));
        this.utilityTrackedPositions.put("grindstone", grindstonePos.toImmutable());
        return firstNonBlank(
            this.utilityGrindstoneEvaluator.emitCode(itemId, this.utilityGrindstoneEvaluator.getXpValue(java.util.List.of("curse")), true, context, this.utilityFailureCount),
            "utility:grindstone:item=" + normalizeItem(itemId) + ":xp=1:pos=" + formatPos(grindstonePos)
        );
    }

    private String useSmithingTable(CompanionEntity companion, String itemId, String context) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        BlockPos smithingPos = findNearbySpecificBlock(companion, Blocks.SMITHING_TABLE);
        if (smithingPos == null) {
            return "";
        }
        String stationStatus = ensureUtilityStationAccess(companion, smithingPos, "repair_gear", "smithing_table");
        if (!stationStatus.isBlank()) {
            return stationStatus;
        }
        String normalizedItem = normalizeItem(itemId);
        if (!normalizedItem.contains("diamond") || !consumeInventoryItem(normalizedItem, 1)) {
            return "";
        }
        if (!consumeInventoryItem("netherite_ingot", 1) || !consumeInventoryItem("netherite_upgrade_smithing_template", 1)) {
            this.inventoryController.returnStack(createItemStackFor(normalizedItem, 1));
            return "";
        }
        ItemStack upgraded = upgradeSmithingResult(normalizedItem);
        if (upgraded.isEmpty()) {
            return "";
        }
        this.inventoryController.returnStack(upgraded);
        this.utilityTrackedPositions.put("smithing_table", smithingPos.toImmutable());
        return firstNonBlank(
            this.utilitySmithingPlanner.emitCode(normalizedItem, true, 1, context, this.utilityFailureCount),
            "utility:smithing:upgraded=" + Registries.ITEM.getId(upgraded.getItem()).getPath() + ":pos=" + formatPos(smithingPos)
        );
    }

    private String useStonecutter(CompanionEntity companion, String itemId, String context) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        BlockPos stonecutterPos = findNearbySpecificBlock(companion, Blocks.STONECUTTER);
        if (stonecutterPos == null) {
            return "";
        }
        String stationStatus = ensureUtilityStationAccess(companion, stonecutterPos, "repair_gear", "stonecutter");
        if (!stationStatus.isBlank()) {
            return stationStatus;
        }
        String input = this.inventoryController.countMatchingTarget("stone") > 0 ? "stone" : (this.inventoryController.countMatchingTarget("cobblestone") > 0 ? "cobblestone" : "");
        if (input.isBlank() || !consumeInventoryItem(input, 1)) {
            return "";
        }
        companion.swingHand(Hand.MAIN_HAND);
        ItemStack output = new ItemStack("slab".equals(normalizeItem(itemId)) ? Items.STONE_BRICK_SLAB : Items.STONE_BRICKS);
        this.inventoryController.returnStack(output);
        this.utilityTrackedPositions.put("stonecutter", stonecutterPos.toImmutable());
        return firstNonBlank(
            this.utilityStonecutterOptimizer.optimizeRecipe(input, Registries.ITEM.getId(output.getItem()).getPath(), context, this.utilityFailureCount),
            "utility:stonecutter:output=" + Registries.ITEM.getId(output.getItem()).getPath() + ":pos=" + formatPos(stonecutterPos)
        );
    }

    private String useLoom(CompanionEntity companion, String itemId, String context) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        BlockPos loomPos = findNearbySpecificBlock(companion, Blocks.LOOM);
        if (loomPos == null) {
            return "";
        }
        String stationStatus = ensureUtilityStationAccess(companion, loomPos, "use_loom", "loom");
        if (!stationStatus.isBlank()) {
            return stationStatus;
        }
        if (!consumeInventoryItem("banner", 1)) {
            return "";
        }
        if (this.inventoryController.countMatchingTarget("red_dye") > 0) {
            consumeInventoryItem("red_dye", 1);
        }
        this.inventoryController.returnStack(new ItemStack(Items.WHITE_BANNER));
        companion.swingHand(Hand.MAIN_HAND);
        this.utilityTrackedPositions.put("loom", loomPos.toImmutable());
        return "utility:loom:item=" + normalizeItem(itemId) + ":pos=" + formatPos(loomPos);
    }

    private String useCartographyTable(CompanionEntity companion, String itemId, String context) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        BlockPos cartographyPos = findNearbySpecificBlock(companion, Blocks.CARTOGRAPHY_TABLE);
        if (cartographyPos == null) {
            return "";
        }
        String stationStatus = ensureUtilityStationAccess(companion, cartographyPos, "use_cartography_table", "cartography_table");
        if (!stationStatus.isBlank()) {
            return stationStatus;
        }
        if (!consumeInventoryItem("map", 1)) {
            return "";
        }
        if (!consumeInventoryItem("paper", 1)) {
            this.inventoryController.returnStack(new ItemStack(Items.MAP));
            return "";
        }
        this.inventoryController.returnStack(new ItemStack(Items.MAP, 2));
        companion.swingHand(Hand.MAIN_HAND);
        this.utilityTrackedPositions.put("cartography_table", cartographyPos.toImmutable());
        return firstNonBlank(
            this.utilityCartographyManager.emitCode(this.utilityCartographyManager.planMapCreation(companion.getBlockPos(), 1), context, this.utilityFailureCount),
            "utility:cartography:item=" + normalizeItem(itemId) + ":pos=" + formatPos(cartographyPos)
        );
    }

    private String useLectern(CompanionEntity companion, String itemId, String context) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        BlockPos lecternPos = findNearbySpecificBlock(companion, Blocks.LECTERN);
        if (lecternPos == null) {
            return "";
        }
        String stationStatus = ensureUtilityStationAccess(companion, lecternPos, "use_lectern", "lectern");
        if (!stationStatus.isBlank()) {
            return stationStatus;
        }
        BlockState state = companion.getWorld().getBlockState(lecternPos);
        if (state.contains(Properties.HAS_BOOK) && state.get(Properties.HAS_BOOK)) {
            companion.swingHand(Hand.MAIN_HAND);
            this.utilityTrackedPositions.put("lectern", lecternPos.toImmutable());
            return "utility:lectern:occupied:pos=" + formatPos(lecternPos);
        }
        boolean consumed = !this.inventoryController.extractUtilityItem(Items.WRITTEN_BOOK).isEmpty()
            || !this.inventoryController.extractUtilityItem(Items.WRITABLE_BOOK).isEmpty()
            || consumeInventoryItem("book", 1);
        if (!consumed) {
            return "";
        }
        if (state.contains(Properties.HAS_BOOK)) {
            companion.getWorld().setBlockState(lecternPos, state.with(Properties.HAS_BOOK, true));
        }
        companion.swingHand(Hand.MAIN_HAND);
        this.utilityTrackedPositions.put("lectern", lecternPos.toImmutable());
        return "utility:lectern:item=" + normalizeItem(itemId) + ":pos=" + formatPos(lecternPos);
    }

    private String useEnderChest(CompanionEntity companion, String itemId, String context) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        BlockPos enderChestPos = findNearbySpecificBlock(companion, Blocks.ENDER_CHEST);
        if (enderChestPos == null) {
            return "";
        }
        String stationStatus = ensureUtilityStationAccess(companion, enderChestPos, "use_ender_chest", "ender_chest");
        if (!stationStatus.isBlank()) {
            return stationStatus;
        }
        companion.swingHand(Hand.MAIN_HAND);
        this.utilityTrackedPositions.put("ender_chest", enderChestPos.toImmutable());
        return "utility:ender_chest:item=" + normalizeItem(firstNonBlank(itemId, "valuable")) + ":pos=" + formatPos(enderChestPos);
    }

    private void tickContainerInteraction(CompanionEntity companion, String action, BlockPos stationPos, String stationType) {
        String summary = firstNonBlank(
            operateContainerInventory(companion, action, stationPos, stationType),
            "utility:" + normalizeItem(stationType) + ":not_found"
        );
        if (isUtilityStationBlockedStatus(summary)) {
            fail(companion, summary, "utility:failed:" + normalizeItem(stationType) + "-station", stationPos);
            return;
        }
        if (stationPos == null) {
            fail(companion, summary, "utility:failed:no-" + normalizeItem(stationType));
            return;
        }
        if (isUtilityStationPendingStatus(summary)) {
            continueUtilityAction(companion, action, summary, stationPos);
            return;
        }
        completeUtilityAction(companion, action, summary, stationPos);
    }

    private String operateContainerInventory(CompanionEntity companion, String action, BlockPos stationPos, String stationType) {
        if (companion == null || companion.getWorld() == null || stationPos == null) {
            return "";
        }
        String stationStatus = ensureUtilityStationAccess(companion, stationPos, action, stationType);
        if (!stationStatus.isBlank()) {
            return stationStatus;
        }
        BlockEntity blockEntity = companion.getWorld().getBlockEntity(stationPos);
        if (!(blockEntity instanceof Inventory inventory)) {
            return "utility:station:stale:type=" + normalizeItem(stationType) + ":pos=" + formatPos(stationPos);
        }
        String mode = action.endsWith("_inspect") ? "inspect" : action.endsWith("_withdraw") ? "withdraw" : "deposit";
        String target = firstNonBlank(companion.getBehaviorSettings().getRequestedUtilityTarget(), defaultContainerTarget(stationType, mode));
        boolean moved = false;
        String summary;
        if ("inspect".equals(mode)) {
            rememberViewedStorage(companion, stationPos, inventory);
            summary = inventoryContentsStatus(stationType, stationPos, inventory);
        } else if ("withdraw".equals(mode)) {
            if (inventoryItemCount(inventory) <= 0) {
                return "utility:" + normalizeItem(stationType) + ":empty:pos=" + formatPos(stationPos);
            }
            moved = this.inventoryController.retrieveMatchingFromInventory(inventory, target, 4);
            summary = moved
                ? "utility:" + normalizeItem(stationType) + ":withdraw:item=" + normalizeItem(target) + ":pos=" + formatPos(stationPos)
                : "utility:" + normalizeItem(stationType) + ":empty:pos=" + formatPos(stationPos);
        } else {
            if (target.isBlank() || this.inventoryController.countMatchingTarget(target) <= 0) {
                return "utility:" + normalizeItem(stationType) + ":no_item";
            }
            moved = this.inventoryController.storeMatchingInInventory(inventory, target, stationType.equals("dispenser") || stationType.equals("dropper") ? 1 : 4);
            summary = moved
                ? "utility:" + normalizeItem(stationType) + ":deposit:item=" + normalizeItem(target) + ":pos=" + formatPos(stationPos)
                : "utility:" + normalizeItem(stationType) + ":full:pos=" + formatPos(stationPos);
        }
        companion.swingHand(Hand.MAIN_HAND);
        this.utilityTrackedPositions.put(normalizeItem(stationType), stationPos.toImmutable());
        return summary;
    }

    private void tickSmeltAtSpecificStation(CompanionEntity companion, String action, String stationType, BlockPos stationPos, String target) {
        String summary = firstNonBlank(
            executeSmeltAtSpecificStation(companion, stationPos, action, stationType, target, firstNonBlank(this.lastUtilityReport, action)),
            "utility:" + normalizeItem(stationType) + ":not_found"
        );
        if (isUtilityStationBlockedStatus(summary)) {
            fail(companion, summary, "utility:failed:" + normalizeItem(stationType) + "-station", stationPos);
            return;
        }
        if (stationPos == null) {
            fail(companion, summary, "utility:failed:no-" + normalizeItem(stationType));
            return;
        }
        if (isUtilityStationPendingStatus(summary)) {
            continueUtilityAction(companion, action, summary, stationPos);
            return;
        }
        completeUtilityAction(companion, action, summary, stationPos);
    }

    private String executeSmeltAtSpecificStation(CompanionEntity companion, BlockPos furnacePos, String action, String stationType, String requestedTarget, String context) {
        if (companion == null || companion.getWorld() == null || furnacePos == null) {
            return "";
        }
        String stationStatus = ensureUtilityStationAccess(companion, furnacePos, action, stationType);
        if (!stationStatus.isBlank()) {
            return stationStatus;
        }
        BlockEntity blockEntity = companion.getWorld().getBlockEntity(furnacePos);
        if (!(blockEntity instanceof AbstractFurnaceBlockEntity furnace)) {
            return "utility:station:stale:type=" + normalizeItem(stationType) + ":pos=" + formatPos(furnacePos);
        }
        String outputStatus = collectFurnaceOutput(companion, furnacePos, furnace, context);
        String inputStatus = loadFurnaceInput(companion, furnacePos, furnace, context);
        String fuelStatus = loadFurnaceFuel(companion, furnacePos, furnace, context);
        this.utilityTrackedPositions.put(normalizeItem(stationType), furnacePos.toImmutable());
        return firstNonBlank(
            outputStatus,
            inputStatus,
            fuelStatus,
            "utility:" + normalizeItem(stationType) + ":waiting:item=" + normalizeItem(requestedTarget) + ":pos=" + formatPos(furnacePos)
        );
    }

    private String executeSmeltAtStation(CompanionEntity companion, String requestedTarget, String context) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        BlockPos furnacePos = findNearbyFurnace(companion);
        if (furnacePos == null) {
            return "";
        }
        String stationStatus = ensureUtilityStationAccess(companion, furnacePos, "smelt_items", "furnace");
        if (!stationStatus.isBlank()) {
            return stationStatus;
        }
        BlockEntity blockEntity = companion.getWorld().getBlockEntity(furnacePos);
        if (!(blockEntity instanceof AbstractFurnaceBlockEntity furnace)) {
            return "utility:station:stale:type=furnace:pos=" + formatPos(furnacePos);
        }
        String outputStatus = collectFurnaceOutput(companion, furnacePos, furnace, context);
        String inputStatus = loadFurnaceInput(companion, furnacePos, furnace, context);
        String fuelStatus = loadFurnaceFuel(companion, furnacePos, furnace, context);
        if (!outputStatus.isBlank() || !inputStatus.isBlank() || !fuelStatus.isBlank()) {
            companion.getMemorySystem().rememberPointOfInterest(utilityBlockPoiKind("furnace"), "furnace", furnacePos, companion.getWorld().getTime());
            return firstNonBlank(
                outputStatus,
                inputStatus,
                fuelStatus,
                this.utilityPoiAutoRegister.emitCode("furnace", furnacePos, context, this.utilityFailureCount)
            );
        }
        String target = requestedTarget == null || requestedTarget.isBlank() ? selectPrimarySmeltTarget() : requestedTarget;
        return "utility:smelt:waiting:item=" + normalizeItem(target) + ":pos=" + formatPos(furnacePos);
    }

    private Inventory findNearbyStorageInventory(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return null;
        }
        BlockPos pos = findNearbyStoragePos(companion);
        if (pos == null) {
            return null;
        }
        BlockEntity blockEntity = companion.getWorld().getBlockEntity(pos);
        if (blockEntity instanceof ChestBlockEntity chest) {
            return chest;
        }
        if (blockEntity instanceof BarrelBlockEntity barrel) {
            return barrel;
        }
        return null;
    }

    private BlockPos findNearbyStoragePos(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return null;
        }
        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(center.add(-6, -2, -6), center.add(6, 2, 6))) {
            BlockEntity blockEntity = companion.getWorld().getBlockEntity(pos);
            if (!(blockEntity instanceof ChestBlockEntity) && !(blockEntity instanceof BarrelBlockEntity)) {
                continue;
            }
            double dist = center.getSquaredDistance(pos);
            if (dist < bestDist) {
                bestDist = dist;
                best = pos.toImmutable();
            }
        }
        return best;
    }

    private String ensureUtilityStationAccess(CompanionEntity companion, BlockPos stationPos, String action, String stationType) {
        if (companion == null || companion.getWorld() == null || stationPos == null) {
            return "";
        }
        if (companion.squaredDistanceTo(stationPos.getX() + 0.5D, stationPos.getY(), stationPos.getZ() + 0.5D) <= 6.25D) {
            return "";
        }
        double healthRatio = companion.getMaxHealth() <= 0.0D ? 1.0D : companion.getHealth() / companion.getMaxHealth();
        int hostileCount = companion.getWorld().getEntitiesByClass(
            HostileEntity.class,
            companion.getBoundingBox().expand(FLEE_MOB_RANGE),
            hostile -> hostile != null && hostile.isAlive() && companion.canSee(hostile)
        ).size();
        int foodCount = survivalFoodInventory().values().stream().mapToInt(Integer::intValue).sum();
        int torchCount = this.inventoryController.countMatchingTarget("torch") + this.inventoryController.countMatchingTarget("lantern");
        int blockCount = countEmergencyBlockReserve();
        String survivalState = survivalStateLevel(companion, healthRatio, hostileCount, foodCount, blockCount, torchCount);
        double speed = "critical".equals(survivalState) || "danger".equals(survivalState) ? DANGER_SPEED_MULT : 1.0D;
        return startUtilityTravel(companion, stationPos, action, speed)
            ? "utility:station:move:action="
                + action
                + ":type="
                + normalizeItem(stationType)
                + ":target="
                + formatPos(stationPos)
                + ":survival="
                + survivalState
                + ":eta="
                + estimateTravelSeconds(companion.getBlockPos(), stationPos)
            : "utility:station:blocked:action="
                + action
                + ":type="
                + normalizeItem(stationType)
                + ":target="
                + formatPos(stationPos)
                + ":survival="
                + survivalState;
    }

    private boolean isUtilityStationPendingStatus(String status) {
        if (status == null || status.isBlank()) {
            return false;
        }
        return matchesStatusPrefix(status, "utility:station:move")
            || matchesStatusPrefix(status, "utility:smelt:waiting")
            || matchesStatusPrefix(status, "utility:fishing:waiting");
    }

    private boolean isUtilityStationBlockedStatus(String status) {
        if (status == null || status.isBlank()) {
            return false;
        }
        return matchesStatusPrefix(status, "utility:station:blocked")
            || matchesStatusPrefix(status, "utility:station:stale");
    }

    private void continueUtilityAction(CompanionEntity companion, String action, String status, BlockPos pos) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return;
        }
        long currentTime = companion.getWorld() == null ? 0L : companion.getWorld().getTime();
        String safeAction = action == null || action.isBlank() ? "utility" : action;
        String safeStatus = status == null || status.isBlank() ? "utility:in_progress" : status;
        companion.getBehaviorSettings().setLastWorkCycleSummary(safeStatus);
        this.lastUtilityExecutionStatus = safeStatus;
        rememberUtilityReport(safeStatus);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, safeStatus, safeAction + "_in_progress", currentTime);
        if (pos != null) {
            companion.getMemorySystem().record(MemoryEventType.OBSERVATION, safeStatus, 1, currentTime, pos);
        }
    }

    private void rememberViewedStorage(CompanionEntity companion, BlockPos storagePos, Inventory storage) {
        if (companion == null || companion.getWorld() == null || storagePos == null || storage == null) {
            return;
        }
        Map<String, Integer> interesting = new LinkedHashMap<>();
        for (int slot = 0; slot < storage.size(); slot++) {
            ItemStack stack = storage.getStack(slot);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            String itemId = Registries.ITEM.getId(stack.getItem()).getPath();
            if ("diamond".equals(itemId) || "emerald".equals(itemId) || "iron_ingot".equals(itemId) || "bread".equals(itemId) || "torch".equals(itemId)) {
                interesting.merge(itemId, stack.getCount(), Integer::sum);
            }
        }
        if (interesting.isEmpty()) {
            return;
        }
        String topItem = interesting.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("item");
        String status = "utility:storage:view:top=" + normalizeItem(topItem) + ":types=" + interesting.size() + ":pos=" + formatPos(storagePos);
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, status, 2, companion.getWorld().getTime(), storagePos);
    }

    private String consumeOptionalItem(String itemId) {
        return consumeInventoryItem(itemId, 1) ? normalizeItem(itemId) : "";
    }

    private FishingRuntimeState tickFishingRuntime(CompanionEntity companion, BlockPos waterPos, long currentTick) {
        if (companion == null || companion.getWorld() == null || waterPos == null) {
            return FishingRuntimeState.failure("utility:fishing:no_target");
        }
        if (!isFishableWater(companion, waterPos)) {
            resetFishingState(false);
            return FishingRuntimeState.failure("utility:fishing:water_missing");
        }
        String fishingContext = firstNonBlank(this.lastUtilityReport, companion.getBehaviorSettings().getLastWorkCycleSummary(), "fish");
        if (this.fishingWaterPos == null
            || !this.fishingWaterPos.equals(waterPos)
            || this.lastFishingCastTick == Long.MIN_VALUE) {
            return FishingRuntimeState.inProgress(beginFishingCast(companion, waterPos, currentTick, fishingContext));
        }
        if (this.lastFishingCheckTick != Long.MIN_VALUE && currentTick - this.lastFishingCheckTick < BOBBER_CHECK_INTERVAL) {
            return FishingRuntimeState.inProgress(this.lastFishingStatus);
        }
        this.lastFishingCheckTick = currentTick;
        long elapsed = Math.max(0L, currentTick - this.lastFishingCastTick);
        if (elapsed >= MAX_FISH_WAIT_TICKS) {
            this.lastFishingRecastTick = currentTick;
            return FishingRuntimeState.inProgress(beginFishingCast(companion, waterPos, currentTick, fishingContext));
        }
        long biteDelay = fishingBiteDelay(companion, waterPos);
        if (elapsed < biteDelay) {
            return FishingRuntimeState.inProgress("utility:fishing:waiting:elapsed=" + elapsed + ":target=" + biteDelay + ":pos=" + formatPos(waterPos));
        }
        ItemStack catchStack = createFishingCatch(companion, waterPos, currentTick);
        if (catchStack.isEmpty()) {
            resetFishingState(false);
            return FishingRuntimeState.failure("utility:fishing:empty_reel");
        }
        this.inventoryController.returnStack(catchStack.copy());
        companion.getLookControl().lookAt(waterPos.getX() + 0.5D, waterPos.getY() + 0.5D, waterPos.getZ() + 0.5D);
        companion.swingHand(Hand.MAIN_HAND);
        this.utilityTrackedPositions.put("fishing_loot", waterPos.toImmutable());
        this.fishingCatchCount += Math.max(1, catchStack.getCount());
        this.lastFishingRecastTick = currentTick;
        String catchId = Registries.ITEM.getId(catchStack.getItem()).getPath();
        boolean treasure = isFishingTreasure(catchId);
        String status = "utility:fishing:caught=" + catchId
            + ":count=" + catchStack.getCount()
            + ":treasure=" + treasure
            + ":pos=" + formatPos(waterPos);
        resetFishingState(false);
        return FishingRuntimeState.success(status);
    }

    private String beginFishingCast(CompanionEntity companion, BlockPos waterPos, long currentTick, String context) {
        String castStatus = AutoFisher.startFishing(waterPos, companion.getWorld()::getBlockState);
        if (castStatus.isBlank()) {
            return "utility:fishing:invalid_target:pos=" + formatPos(waterPos);
        }
        companion.getLookControl().lookAt(waterPos.getX() + 0.5D, waterPos.getY() + 0.25D, waterPos.getZ() + 0.5D);
        companion.swingHand(Hand.MAIN_HAND);
        this.fishingWaterPos = waterPos.toImmutable();
        this.lastFishingCastTick = currentTick;
        this.lastFishingCheckTick = currentTick;
        this.lastFishingRecastTick = currentTick;
        this.fishingCastCount++;
        this.utilityTrackedPositions.put("fishing_water", waterPos.toImmutable());
        return "utility:fishing:cast:pos=" + formatPos(waterPos)
            + ":timeout=" + AutoFisher.FISHING_TIMEOUT_TICKS
            + ":context=" + normalizeItem(context);
    }

    private boolean ensureFishingRodEquipped(CompanionEntity companion) {
        ItemStack currentMainhand = companion.getEquippedStack(EquipmentSlot.MAINHAND);
        if (!currentMainhand.isEmpty() && Registries.ITEM.getId(currentMainhand.getItem()).getPath().contains("fishing_rod")) {
            return true;
        }
        return equipMainhandFromInventory(companion, "fishing_rod", 1);
    }

    private BlockPos resolveFishingWaterTarget(CompanionEntity companion) {
        BlockPos explicit = parseUtilityTargetPos(companion == null ? "" : companion.getBehaviorSettings().getRequestedUtilityTarget());
        if (explicit != null && companion != null && isFishableWater(companion, explicit)) {
            return explicit;
        }
        if (companion != null && this.fishingWaterPos != null && isFishableWater(companion, this.fishingWaterPos)) {
            return this.fishingWaterPos.toImmutable();
        }
        return findNearbyFishableWater(companion);
    }

    private BlockPos findNearbyFishableWater(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return null;
        }
        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(center.add(-8, -2, -8), center.add(8, 2, 8))) {
            if (!isFishableWater(companion, pos)) {
                continue;
            }
            double distance = center.getSquaredDistance(pos);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = pos.toImmutable();
            }
        }
        return best;
    }

    private boolean isFishableWater(CompanionEntity companion, BlockPos pos) {
        if (companion == null || companion.getWorld() == null || pos == null) {
            return false;
        }
        return companion.getWorld().getBlockState(pos).isOf(Blocks.WATER) && companion.getWorld().getBlockState(pos.up()).isAir();
    }

    private long fishingBiteDelay(CompanionEntity companion, BlockPos waterPos) {
        long base = 120L + Math.floorMod((long) waterPos.getX() * 11L + (long) waterPos.getY() * 7L + (long) waterPos.getZ() * 13L, 160L);
        if (companion.getWorld().isRaining()) {
            base -= 20L;
        }
        if (companion.getWorld().isThundering()) {
            base -= 30L;
        }
        return Math.max(40L, base);
    }

    private ItemStack createFishingCatch(CompanionEntity companion, BlockPos waterPos, long currentTick) {
        int safeCount = companion.getWorld().isRaining() ? 2 : 1;
        int roll = Math.floorMod((int) (currentTick + waterPos.asLong() + companion.getId() * 31L), 100);
        if (roll >= 94) {
            return switch (Math.floorMod((int) (currentTick + companion.getId()), 3)) {
                case 0 -> new ItemStack(Items.NAME_TAG);
                case 1 -> new ItemStack(Items.NAUTILUS_SHELL);
                default -> new ItemStack(Items.ENCHANTED_BOOK);
            };
        }
        if (roll >= 82) {
            return switch (Math.floorMod((int) (currentTick + waterPos.getX()), 3)) {
                case 0 -> new ItemStack(Items.BOWL);
                case 1 -> new ItemStack(Items.LEATHER);
                default -> new ItemStack(Items.STICK);
            };
        }
        return switch (Math.floorMod((int) (currentTick + waterPos.getZ()), 4)) {
            case 0 -> new ItemStack(Items.COD, safeCount);
            case 1 -> new ItemStack(Items.SALMON, safeCount);
            case 2 -> new ItemStack(Items.TROPICAL_FISH, 1);
            default -> new ItemStack(Items.PUFFERFISH, 1);
        };
    }

    private boolean isFishingTreasure(String itemId) {
        String normalized = normalizeItem(itemId);
        return "name_tag".equals(normalized) || "nautilus_shell".equals(normalized) || "enchanted_book".equals(normalized);
    }

    private void resetFishingState(boolean clearStatus) {
        this.fishingWaterPos = null;
        this.lastFishingCheckTick = Long.MIN_VALUE;
        this.lastFishingCastTick = Long.MIN_VALUE;
        this.lastFishingRecastTick = Long.MIN_VALUE;
        this.utilityTrackedPositions.remove("fishing_water");
        if (clearStatus) {
            this.lastFishingStatus = "";
        }
    }

    private net.minecraft.item.Item resolveIngredientItem(String ingredient) {
        return switch (normalizeItem(ingredient)) {
            case "glistering_melon_slice" -> Items.GLISTERING_MELON_SLICE;
            case "blaze_powder" -> Items.BLAZE_POWDER;
            case "magma_cream" -> Items.MAGMA_CREAM;
            case "sugar" -> Items.SUGAR;
            case "nether_wart" -> Items.NETHER_WART;
            default -> Items.AIR;
        };
    }

    private String repairMaterialFor(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "";
        }
        String itemId = Registries.ITEM.getId(stack.getItem()).getPath();
        if (itemId.contains("iron")) {
            return "iron_ingot";
        }
        if (itemId.contains("diamond")) {
            return "diamond";
        }
        if (itemId.contains("netherite")) {
            return "netherite_ingot";
        }
        return itemId.contains("stone") ? "cobblestone" : "";
    }

    private ItemStack upgradeSmithingResult(String itemId) {
        return switch (normalizeItem(itemId)) {
            case "diamond_sword" -> new ItemStack(Items.NETHERITE_SWORD);
            case "diamond_pickaxe" -> new ItemStack(Items.NETHERITE_PICKAXE);
            case "diamond_chestplate" -> new ItemStack(Items.NETHERITE_CHESTPLATE);
            default -> ItemStack.EMPTY;
        };
    }

    private ItemStack createItemStackFor(String itemId, int count) {
        net.minecraft.item.Item item = switch (normalizeItem(itemId)) {
            case "diamond_sword" -> Items.DIAMOND_SWORD;
            case "diamond_pickaxe" -> Items.DIAMOND_PICKAXE;
            case "diamond_chestplate" -> Items.DIAMOND_CHESTPLATE;
            case "book" -> Items.BOOK;
            default -> Items.AIR;
        };
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item, Math.max(1, count));
    }

    private String preferredSmithingTarget() {
        if (this.inventoryController.countMatchingTarget("diamond_pickaxe") > 0) {
            return "diamond_pickaxe";
        }
        if (this.inventoryController.countMatchingTarget("diamond_sword") > 0) {
            return "diamond_sword";
        }
        if (this.inventoryController.countMatchingTarget("diamond_chestplate") > 0) {
            return "diamond_chestplate";
        }
        return "diamond_pickaxe";
    }

    private String preferredCookingTarget() {
        return firstNonBlank(
            firstInventoryFood("beef"),
            firstInventoryFood("porkchop"),
            firstInventoryFood("chicken"),
            firstInventoryFood("potato"),
            "beef"
        );
    }

    private String preferredOreSmeltTarget() {
        return firstNonBlank(
            this.inventoryController.countMatchingTarget("iron_ore") > 0 ? "iron_ore" : "",
            this.inventoryController.countMatchingTarget("gold_ore") > 0 ? "gold_ore" : "",
            this.inventoryController.countMatchingTarget("raw_iron") > 0 ? "raw_iron" : "",
            "iron_ore"
        );
    }

    private String defaultContainerTarget(String stationType, String mode) {
        if ("withdraw".equals(mode)) {
            return switch (normalizeItem(stationType)) {
                case "hopper", "dispenser", "dropper" -> "arrow";
                default -> firstNonBlank(
                    this.inventoryController.countMatchingTarget("bread") <= 0 ? "bread" : "",
                    this.inventoryController.countMatchingTarget("torch") <= 0 ? "torch" : "",
                    "coal"
                );
            };
        }
        return switch (normalizeItem(stationType)) {
            case "dispenser", "dropper" -> this.inventoryController.countMatchingTarget("arrow") > 0 ? "arrow" : "torch";
            case "hopper" -> this.inventoryController.countMatchingTarget("cobblestone") > 0 ? "cobblestone" : "dirt";
            default -> this.inventoryController.countMatchingTarget("cobblestone") > 0 ? "cobblestone" : "dirt";
        };
    }

    private String inventoryContentsStatus(String stationType, BlockPos pos, Inventory inventory) {
        java.util.List<String> contents = new java.util.ArrayList<>();
        for (int slot = 0; slot < inventory.size() && contents.size() < 4; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            contents.add(Registries.ITEM.getId(stack.getItem()).getPath() + "x" + stack.getCount());
        }
        String joined = contents.isEmpty() ? "empty" : String.join("|", contents);
        return "utility:" + normalizeItem(stationType) + ":inspect:items=" + joined + ":pos=" + formatPos(pos);
    }

    private int inventoryItemCount(Inventory inventory) {
        if (inventory == null) {
            return 0;
        }
        int total = 0;
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack != null && !stack.isEmpty()) {
                total += stack.getCount();
            }
        }
        return Math.max(0, total);
    }

    private String processPendingUtilityClosures(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getWorld() == null || this.pendingDoorClosures.isEmpty()) {
            return "";
        }
        for (Map.Entry<BlockPos, Long> entry : new LinkedHashMap<>(this.pendingDoorClosures).entrySet()) {
            BlockPos pos = entry.getKey();
            long dueTick = entry.getValue() == null ? Long.MAX_VALUE : entry.getValue();
            if (pos == null || currentTick < dueTick) {
                continue;
            }
            BlockState state = companion.getWorld().getBlockState(pos);
            this.pendingDoorClosures.remove(pos);
            if (!state.contains(Properties.OPEN) || !state.get(Properties.OPEN)) {
                continue;
            }
            companion.getWorld().setBlockState(pos, state.with(Properties.OPEN, false));
            this.utilityTrackedPositions.put("last_auto_closed", pos.toImmutable());
            return "utility:door:auto_closed:pos=" + formatPos(pos);
        }
        return "";
    }

    private String placeTorch(CompanionEntity companion, AutoTorchPlacer.TorchPlacement placement, long currentTick, String reason) {
        if (companion == null || companion.getWorld() == null || placement == null) {
            return "";
        }
        if (currentTick - this.lastTorchPlaceTick < TORCH_PLACE_DELAY_TICKS) {
            return "";
        }
        BlockPos pos = placement.pos();
        if (!companion.getWorld().getBlockState(pos).isAir()) {
            return "";
        }
        if (!hasDirectBlockLineOfSight(companion, pos)) {
            companion.getNavigation().startMovingTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 1.0D);
            return "utility:torch:reposition:line_of_sight:pos=" + formatPos(pos);
        }
        if (!consumeInventoryItem("torch", 1)) {
            return "";
        }
        companion.getWorld().setBlockState(pos, placement.state());
        companion.swingHand(Hand.MAIN_HAND);
        this.lastTorchPlaceTick = currentTick;
        this.utilityTrackedPositions.put("last_torch", pos.toImmutable());
        this.utilityTrackedPositions.put("last_light_anchor", companion.getBlockPos().toImmutable());
        incrementSurvivalConsumableUse("torch", 1);
        String context = firstNonBlank(this.lastUtilityReport, reason, "place_torch");
        return firstNonBlank(
            this.utilityLightPlacer.emitCode(1, companion.getWorld().getLightLevel(pos), "torch"),
            this.utilityPoiAutoRegister.emitCode("torch", pos, context, this.utilityFailureCount),
            "utility:torch:placed=1:mode=" + placement.mode() + ":pos=" + formatPos(pos)
        );
    }

    private AutoTorchPlacer.TorchPlacement resolveTorchPlacement(CompanionEntity companion, BlockPos anchorPos) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld world) || anchorPos == null) {
            return null;
        }
        return this.autoTorchPlacer.findTorchPlacementDetailed(companion, world, anchorPos, AUTO_TORCH_SPACING).orElse(null);
    }

    private String operateDoor(CompanionEntity companion, BlockPos doorPos, long currentTick) {
        return operateOpenableBlock(companion, doorPos, currentTick, "door", DOOR_AUTO_CLOSE_DELAY);
    }

    private String operateTrapdoor(CompanionEntity companion, BlockPos trapdoorPos, long currentTick) {
        return operateOpenableBlock(companion, trapdoorPos, currentTick, "trapdoor", 0L);
    }

    private String operateFenceGate(CompanionEntity companion, BlockPos fenceGatePos, long currentTick) {
        return operateOpenableBlock(companion, fenceGatePos, currentTick, "fence_gate", 0L);
    }

    private String operateOpenableBlock(CompanionEntity companion, BlockPos pos, long currentTick, String blockType, long autoCloseDelay) {
        if (companion == null || companion.getWorld() == null || pos == null) {
            return "";
        }
        if (currentTick - this.lastDoorInteractTick < TORCH_PLACE_DELAY_TICKS) {
            return "";
        }
        if (!hasDirectBlockLineOfSight(companion, pos)) {
            companion.getNavigation().startMovingTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 1.0D);
            return "utility:" + blockType + ":reposition:line_of_sight:pos=" + formatPos(pos);
        }
        BlockState state = companion.getWorld().getBlockState(pos);
        if (!state.contains(Properties.OPEN)) {
            return "";
        }
        boolean nextOpen = !state.get(Properties.OPEN);
        companion.getWorld().setBlockState(pos, state.with(Properties.OPEN, nextOpen));
        companion.swingHand(Hand.MAIN_HAND);
        this.lastDoorInteractTick = currentTick;
        this.utilityTrackedPositions.put(blockType, pos.toImmutable());
        this.utilityInteractionMemory.remember(blockType, pos, nextOpen ? "open" : "closed");
        if (nextOpen && autoCloseDelay > 0L) {
            this.pendingDoorClosures.put(pos.toImmutable(), currentTick + autoCloseDelay);
        } else {
            this.pendingDoorClosures.remove(pos);
        }
        String context = firstNonBlank(this.lastUtilityReport, blockType, "toggle_block");
        return firstNonBlank(
            this.utilityBlockInteractor.emitCode(blockType, pos, nextOpen ? "open" : "close", context, this.utilityFailureCount),
            this.utilityInteractionMemory.emitCode(blockType, pos, nextOpen ? "open" : "closed", context, this.utilityFailureCount),
            this.utilityPoiAutoRegister.emitCode(blockType, pos, context, this.utilityFailureCount),
            "utility:" + blockType + ":" + (nextOpen ? "open" : "closed") + ":pos=" + formatPos(pos)
        );
    }

    private String operateLever(CompanionEntity companion, BlockPos leverPos, long currentTick) {
        return operatePoweredBlock(companion, leverPos, currentTick, "lever", true);
    }

    private String operateButton(CompanionEntity companion, BlockPos buttonPos, long currentTick) {
        return operatePoweredBlock(companion, buttonPos, currentTick, "button", false);
    }

    private String operatePoweredBlock(CompanionEntity companion, BlockPos pos, long currentTick, String blockType, boolean rememberState) {
        if (companion == null || companion.getWorld() == null || pos == null) {
            return "";
        }
        if (currentTick - this.lastDoorInteractTick < TORCH_PLACE_DELAY_TICKS) {
            return "";
        }
        if (!hasDirectBlockLineOfSight(companion, pos)) {
            companion.getNavigation().startMovingTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 1.0D);
            return "utility:" + blockType + ":reposition:line_of_sight:pos=" + formatPos(pos);
        }
        BlockState state = companion.getWorld().getBlockState(pos);
        if (!state.contains(Properties.POWERED)) {
            return "";
        }
        boolean nextPowered = !state.get(Properties.POWERED);
        companion.getWorld().setBlockState(pos, state.with(Properties.POWERED, nextPowered));
        companion.swingHand(Hand.MAIN_HAND);
        this.lastDoorInteractTick = currentTick;
        this.utilityTrackedPositions.put(blockType, pos.toImmutable());
        if (rememberState) {
            recordLeverState(pos.toImmutable(), nextPowered);
        }
        this.utilityInteractionMemory.remember(blockType, pos, nextPowered ? "on" : "off");
        String context = firstNonBlank(this.lastUtilityReport, blockType, "toggle_block");
        return firstNonBlank(
            this.utilityBlockInteractor.emitCode(blockType, pos, nextPowered ? "power_on" : "power_off", context, this.utilityFailureCount),
            this.utilityInteractionMemory.emitCode(blockType, pos, nextPowered ? "on" : "off", context, this.utilityFailureCount),
            this.utilityPoiAutoRegister.emitCode(blockType, pos, context, this.utilityFailureCount),
            "utility:" + blockType + ":" + (nextPowered ? "on" : "off") + ":pos=" + formatPos(pos)
        );
    }

    private String placeWater(CompanionEntity companion, BlockPos pos, long currentTick) {
        if (companion == null || companion.getWorld() == null || pos == null) {
            return "";
        }
        if (!companion.getWorld().getBlockState(pos).isAir()) {
            return "";
        }
        if (!consumeInventoryItem("water_bucket", 1)) {
            return "";
        }
        companion.getWorld().setBlockState(pos, Blocks.WATER.getDefaultState());
        companion.swingHand(Hand.MAIN_HAND);
        this.inventoryController.returnStack(new ItemStack(Items.BUCKET));
        this.lastWaterInteractTick = currentTick;
        this.utilityTrackedPositions.put("last_water_place", pos.toImmutable());
        incrementSurvivalConsumableUse("water_bucket", 1);
        return "utility:water:placed:pos=" + formatPos(pos);
    }

    private String collectWater(CompanionEntity companion, BlockPos pos, long currentTick) {
        if (companion == null || companion.getWorld() == null || pos == null) {
            return "";
        }
        BlockState state = companion.getWorld().getBlockState(pos);
        if (!state.isOf(Blocks.WATER) || !consumeInventoryItem("bucket", 1)) {
            return "";
        }
        companion.getWorld().setBlockState(pos, Blocks.AIR.getDefaultState());
        companion.swingHand(Hand.MAIN_HAND);
        this.inventoryController.returnStack(new ItemStack(Items.WATER_BUCKET));
        this.lastWaterInteractTick = currentTick;
        this.utilityTrackedPositions.put("last_water_collect", pos.toImmutable());
        return "utility:water:collected:pos=" + formatPos(pos);
    }

    private String cookOnCampfire(CompanionEntity companion, BlockPos campfirePos, long currentTick) {
        if (companion == null || companion.getWorld() == null || campfirePos == null) {
            return "";
        }
        if (currentTick - this.lastCampfireCookTick < TORCH_PLACE_DELAY_TICKS) {
            return "";
        }
        BlockState state = companion.getWorld().getBlockState(campfirePos);
        if (!(state.isOf(Blocks.CAMPFIRE) || state.isOf(Blocks.SOUL_CAMPFIRE))) {
            return "";
        }
        if (state.contains(Properties.LIT) && !state.get(Properties.LIT)) {
            companion.getWorld().setBlockState(campfirePos, state.with(Properties.LIT, true));
            state = companion.getWorld().getBlockState(campfirePos);
        }
        String rawFood = firstNonBlank(
            firstInventoryFood("beef"),
            firstInventoryFood("porkchop"),
            firstInventoryFood("chicken"),
            firstInventoryFood("potato")
        );
        if (rawFood.isBlank() || !consumeInventoryItem(rawFood, 1)) {
            return "";
        }
        ItemStack cooked = cookedCampfireOutput(rawFood);
        if (cooked.isEmpty()) {
            this.inventoryController.returnStack(new ItemStack(resolveRawFoodItem(rawFood)));
            return "";
        }
        this.inventoryController.returnStack(cooked);
        companion.swingHand(Hand.MAIN_HAND);
        this.lastCampfireCookTick = currentTick;
        this.utilityTrackedPositions.put("campfire", campfirePos.toImmutable());
        String context = firstNonBlank(this.lastUtilityReport, "cook_campfire");
        return firstNonBlank(
            this.utilityCampfireCooking.planCampfireCooking(List.of(rawFood), UtilityCampfireCooking.CAMPFIRE_SLOTS, context, this.utilityFailureCount),
            "utility:campfire:cooked=" + Registries.ITEM.getId(cooked.getItem()).getPath() + ":count=" + cooked.getCount() + ":pos=" + formatPos(campfirePos)
        );
    }

    private BlockPos findNearbyUtilityBlockByTarget(CompanionEntity companion, String target) {
        if (companion == null || companion.getWorld() == null) {
            return null;
        }
        String resolvedTarget = resolvedUtilityTarget(target);
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            String translationKey = state.getBlock().getTranslationKey();
            if ("door".equals(resolvedTarget) && translationKey.contains("door") && !translationKey.contains("trapdoor")) {
                return pos.toImmutable();
            }
            if ("trapdoor".equals(resolvedTarget) && translationKey.contains("trapdoor")) {
                return pos.toImmutable();
            }
            if ("fence_gate".equals(resolvedTarget) && translationKey.contains("fence_gate")) {
                return pos.toImmutable();
            }
            if ("lever".equals(resolvedTarget) && state.isOf(Blocks.LEVER)) {
                return pos.toImmutable();
            }
            if ("button".equals(resolvedTarget) && translationKey.contains("button")) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private BlockPos findNearbyWaterPlacement(CompanionEntity companion) {
        BlockPos explicit = parseUtilityTargetPos(companion == null ? "" : companion.getBehaviorSettings().getRequestedUtilityTarget());
        if (explicit != null) {
            return explicit;
        }
        return findTorchPlacementPos(companion, companion.getBlockPos());
    }

    private BlockPos findNearbyWaterSource(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return null;
        }
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            if (companion.getWorld().getBlockState(pos).isOf(Blocks.WATER)) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private BlockPos parseUtilityTargetPos(String requestedTarget) {
        if (requestedTarget == null || requestedTarget.isBlank()) {
            return null;
        }
        String[] parts = requestedTarget.split(",");
        if (parts.length != 3) {
            return null;
        }
        try {
            int x = Integer.parseInt(parts[0].trim());
            int y = Integer.parseInt(parts[1].trim());
            int z = Integer.parseInt(parts[2].trim());
            return new BlockPos(x, y, z);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private String resolvedUtilityTarget(String requestedTarget) {
        String resolvedBlock = RegistryLexicon.resolveBlock(requestedTarget);
        String normalized = normalizeItem(requestedTarget);
        if ("fence_gate".equals(resolvedBlock) || "fence_gate".equals(normalized) || "gate".equals(normalized)) {
            return "fence_gate";
        }
        if ("trapdoor".equals(resolvedBlock) || "trapdoor".equals(normalized)) {
            return "trapdoor";
        }
        if ("door".equals(resolvedBlock) || "door".equals(normalized)) {
            return "door";
        }
        if ("lever".equals(resolvedBlock) || "lever".equals(normalized)) {
            return "lever";
        }
        if ("button".equals(resolvedBlock) || "button".equals(normalized)) {
            return "button";
        }
        if ("torch".equals(resolvedBlock) || "torch".equals(normalized)) {
            return "torch";
        }
        return normalized;
    }

    private String firstInventoryFood(String target) {
        return this.inventoryController.countMatchingTarget(target) > 0 ? target : "";
    }

    private ItemStack cookedCampfireOutput(String rawFood) {
        return switch (normalizeItem(rawFood)) {
            case "beef", "raw_beef" -> new ItemStack(Items.COOKED_BEEF);
            case "porkchop", "raw_porkchop" -> new ItemStack(Items.COOKED_PORKCHOP);
            case "chicken", "raw_chicken" -> new ItemStack(Items.COOKED_CHICKEN);
            case "potato" -> new ItemStack(Items.BAKED_POTATO);
            default -> ItemStack.EMPTY;
        };
    }

    private net.minecraft.item.Item resolveRawFoodItem(String rawFood) {
        return switch (normalizeItem(rawFood)) {
            case "beef", "raw_beef" -> Items.BEEF;
            case "porkchop", "raw_porkchop" -> Items.PORKCHOP;
            case "chicken", "raw_chicken" -> Items.CHICKEN;
            case "potato" -> Items.POTATO;
            default -> Items.AIR;
        };
    }

    String receiveFarmingSignal(int fieldCount, int foodStock) {
        return "utility:farm_signal:fields=" + Math.max(0, fieldCount) + ":food=" + Math.max(0, foodStock);
    }

    int currentErrorCount() {
        return Math.max(0, this.utilityFailureCount);
    }

    double lastTickRuntimeMs() {
        return this.lastTickRuntimeMs;
    }

    private boolean isSupportedAction(String action) {
        if (action == null || action.isBlank()) {
            return false;
        }
        return "toggle_block".equals(action)
            || "operate_door".equals(action)
            || "operate_trapdoor".equals(action)
            || "operate_fence_gate".equals(action)
            || "operate_lever".equals(action)
            || "operate_button".equals(action)
            || "ring_bell".equals(action)
            || "play_jukebox".equals(action)
            || "use_bed".equals(action)
            || "heal".equals(action)
            || "recover".equals(action)
            || "recover_to_safety".equals(action)
            || "secure_shelter".equals(action)
            || "seek_shelter".equals(action)
            || "warm_at_campfire".equals(action)
            || "rest_at_campfire".equals(action)
            || "admire_flower".equals(action)
            || "arrange_item_frame".equals(action)
            || "crouch".equals(action)
            || "sheathe_weapon".equals(action)
            || "eat".equals(action)
            || "consume_food".equals(action)
            || "fuel_furnace".equals(action)
            || "place_torch".equals(action)
            || "manage_torch_stock".equals(action)
            || "place_water".equals(action)
            || "collect_water".equals(action)
            || "cook_campfire".equals(action)
            || "fish".equals(action)
            || "fishing".equals(action)
            || "organize_inventory".equals(action)
            || "organize_chests".equals(action)
            || "enchant".equals(action)
            || "enchant_item".equals(action)
            || "brew".equals(action)
            || "brew_potion".equals(action)
            || "smelt".equals(action)
            || "smelt_items".equals(action)
            || "repair".equals(action)
            || "repair_gear".equals(action)
            || "disenchant_item".equals(action)
            || "use_grindstone".equals(action)
            || "use_stonecutter".equals(action)
            || "use_smithing_table".equals(action)
            || "use_loom".equals(action)
            || "use_cartography_table".equals(action)
            || "use_hopper_deposit".equals(action)
            || "use_hopper_withdraw".equals(action)
            || "use_dispenser".equals(action)
            || "use_dropper".equals(action)
            || "use_barrel_deposit".equals(action)
            || "use_barrel_withdraw".equals(action)
            || "use_barrel_inspect".equals(action)
            || "use_lectern".equals(action)
            || "use_chest_deposit".equals(action)
            || "use_chest_withdraw".equals(action)
            || "use_chest_inspect".equals(action)
            || "use_ender_chest".equals(action)
            || "use_campfire".equals(action)
            || "use_smoker".equals(action)
            || "use_blast_furnace".equals(action)
            || "ride_entity".equals(action)
            || "view_map".equals(action)
            || "raise_shield".equals(action)
            || "lower_shield".equals(action)
            || "throw_ender_pearl".equals(action)
            || "throw_splash_potion".equals(action)
            || "dismount".equals(action)
            || "enter_portal".equals(action)
            || "survival_check".equals(action)
            || "survival_review".equals(action);
    }

    private boolean tickSurvival(CompanionEntity companion, long currentTick) {
        if (this.lastHungerDecayTick == Long.MIN_VALUE || currentTick - this.lastHungerDecayTick >= FOOD_CHECK_INTERVAL) {
            int decay = companion.hasStatusEffect(StatusEffects.HUNGER) ? 2 : 1;
            this.survivalHungerEstimate = Math.max(0, this.survivalHungerEstimate - decay);
            this.lastHungerDecayTick = currentTick;
        }
        String priorityStatus = evaluateSurvivalPriority(companion, currentTick);
        String emergencyStatus = emergencyStatusForPriority(companion, currentTick, priorityStatus);
        if (!emergencyStatus.isBlank()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(emergencyStatus);
            rememberUtilityReport(emergencyStatus);
            recordUtilityRuntimeResult(companion, "survival_auto", true, emergencyStatus, currentTick);
            getSurvivalStats(currentTick);
            return true;
        }

        String routeStatus = manageSurvivalRoute(companion, currentTick);
        String maintenanceStatus = firstNonBlank(
            routeStatus,
            createSurvivalGoal(inferredSurvivalDeathPressure(), companion, currentTick),
            nightRoutine(companion, currentTick),
            nightWatch(companion, currentTick),
            checkExplorationKit(companion, currentTick),
            craftEmergencyFood(companion, currentTick),
            manageConsumableStock(companion, currentTick),
            monitorFoodStock(companion, currentTick),
            queueEmergencyFishing(companion, currentTick),
            autoCookFood(companion, currentTick),
            maintainHealingPotionStock(companion, currentTick),
            survivalRoutine(companion, currentTick),
            performSurvivalHealthCheck(companion, currentTick)
        );
        getSurvivalStats(currentTick);
        if (!maintenanceStatus.isBlank() && companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(maintenanceStatus);
            rememberUtilityReport(maintenanceStatus);
            return true;
        }
        return false;
    }

    private String manageSurvivalRoute(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getWorld() == null || companion.getBehaviorSettings() == null) {
            return "";
        }
        BlockPos currentPos = companion.getBlockPos();
        double healthRatio = companion.getMaxHealth() <= 0.0D ? 1.0D : companion.getHealth() / companion.getMaxHealth();
        int foodCount = survivalFoodInventory().values().stream().mapToInt(Integer::intValue).sum();
        int torchCount = this.inventoryController.countMatchingTarget("torch") + this.inventoryController.countMatchingTarget("lantern");
        int blockCount = countEmergencyBlockReserve();
        int hostileCount = companion.getWorld().getEntitiesByClass(
            HostileEntity.class,
            companion.getBoundingBox().expand(FLEE_MOB_RANGE),
            hostile -> hostile != null && hostile.isAlive() && companion.canSee(hostile)
        ).size();
        boolean duskReturn = shouldReturnAtDusk(companion, currentTick);
        String state = survivalStateLevel(companion, healthRatio, hostileCount, foodCount, blockCount, torchCount);
        BlockPos safeAnchor = selectEmergencyAnchor(companion, currentPos);
        cacheEmergencyRoute(companion, safeAnchor, currentTick, state, duskReturn, hostileCount);
        if (safeAnchor == null) {
            this.lastEmergencyRouteStatus = "";
            return "";
        }
        String anchorKind = emergencyAnchorKind(companion, safeAnchor);
        String baseStatus = "survival:route:state="
            + state
            + ":anchor="
            + anchorKind
            + ":target="
            + formatPos(safeAnchor)
            + ":hostiles="
            + hostileCount
            + ":food="
            + foodCount
            + ":torch="
            + torchCount
            + ":blocks="
            + blockCount
            + ":cost_mult="
            + String.format(Locale.ROOT, "%.1f", SURVIVAL_DANGER_COST_MULT);
        if (duskReturn) {
            String duskStatus = baseStatus + ":mode=return_before_night:eta=" + estimateTravelSeconds(currentPos, safeAnchor);
            this.lastEmergencyRouteStatus = duskStatus;
            if (companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()) {
                companion.getBehaviorSettings().setRequestedUtilityAction(hasBedAnchor(companion, safeAnchor) ? "use_bed" : "secure_shelter");
                companion.getBehaviorSettings().setRequestedUtilityTarget(formatPos(safeAnchor));
            }
            recordSurvivalEvent(companion, "route_dusk", duskStatus, currentTick, safeAnchor);
            return duskStatus;
        }
        if ("critical".equals(state)) {
            if (companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()) {
                companion.getBehaviorSettings().setRequestedUtilityAction(healthRatio <= CRITICAL_HP || hostileCount > 0 ? "recover_to_safety" : "survival_check");
                companion.getBehaviorSettings().setRequestedUtilityTarget(formatPos(safeAnchor));
            }
            String criticalStatus = baseStatus + ":mode=critical_retreat:eta=" + estimateTravelSeconds(currentPos, safeAnchor);
            this.lastEmergencyRouteStatus = criticalStatus;
            recordSurvivalEvent(companion, "route_critical", criticalStatus, currentTick, safeAnchor);
            return criticalStatus;
        }
        if (foodCount < MIN_FOOD_RESERVE || blockCount < MIN_BLOCK_RESERVE || torchCount < MIN_TORCH_RESERVE) {
            String reserveStatus = baseStatus + ":mode=reserve_warning";
            this.lastEmergencyRouteStatus = reserveStatus;
            recordSurvivalEvent(companion, "route_reserve", reserveStatus, currentTick, safeAnchor);
            return reserveStatus;
        }
        this.lastEmergencyRouteStatus = "";
        return "";
    }

    private String evaluateSurvivalPriority(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        BlockPos currentPos = companion.getBlockPos();
        boolean lavaRisk = companion.isOnFire()
            || companion.getWorld().getBlockState(currentPos).isOf(Blocks.LAVA)
            || companion.getWorld().getBlockState(currentPos.down()).isOf(Blocks.LAVA);
        boolean fallRisk = companion.fallDistance >= FALL_HEIGHT_THRESHOLD;
        int hostileCount = companion.getWorld().getEntitiesByClass(
            HostileEntity.class,
            companion.getBoundingBox().expand(FLEE_MOB_RANGE),
            HostileEntity::isAlive
        ).size();
        boolean poisonRisk = companion.hasStatusEffect(StatusEffects.POISON) || companion.hasStatusEffect(StatusEffects.WITHER);
        boolean hungerRisk = this.utilityAutoEat.shouldEat(this.survivalHungerEstimate);
        String topType = "";
        double topScore = 0.0D;
        if (lavaRisk && P_LAVA > topScore) {
            topType = "lava";
            topScore = P_LAVA;
        }
        if (fallRisk && P_FALL > topScore) {
            topType = "fall";
            topScore = P_FALL;
        }
        double mobScore = hostileCount <= 0 ? 0.0D : P_MOB + Math.min(2.0D, hostileCount * 0.25D);
        if (mobScore > topScore) {
            topType = "mob";
            topScore = mobScore;
        }
        if (poisonRisk && P_POISON > topScore) {
            topType = "poison";
            topScore = P_POISON;
        }
        if (hungerRisk && P_HUNGER > topScore) {
            topType = "hunger";
            topScore = P_HUNGER;
        }
        if (topType.isBlank()) {
            this.lastSurvivalPriority = "";
            return "";
        }
        String status = "survival:priority:type=" + topType + ":score=" + Math.round(topScore * 10.0D) + ":tick=" + currentTick;
        this.lastSurvivalPriority = status;
        this.latestSystemReports.put("survival_priority", status);
        logSurvivalDebug("priority", status);
        return status;
    }

    private int countEmergencyBlockReserve() {
        return this.inventoryController.countMatchingTarget("cobblestone")
            + this.inventoryController.countMatchingTarget("stone")
            + this.inventoryController.countMatchingTarget("netherrack")
            + this.inventoryController.countMatchingTarget("dirt");
    }

    private String survivalStateLevel(CompanionEntity companion, double healthRatio, int hostileCount, int foodCount, int blockCount, int torchCount) {
        if (companion == null) {
            return "safe";
        }
        if (healthRatio <= CRITICAL_HP
            || this.survivalHungerEstimate <= 0
            || hostileCount >= 3
            || foodCount < MIN_FOOD_RESERVE
            || blockCount < MIN_BLOCK_RESERVE / 2) {
            return "critical";
        }
        if (healthRatio <= HP_CAUTION
            || hostileCount > 0
            || torchCount < MIN_TORCH_RESERVE
            || foodCount < MIN_FOOD_FOR_DANGER
            || blockCount < MIN_BLOCK_RESERVE) {
            return "danger";
        }
        if (companion.getWorld() != null && (companion.getWorld().isThundering() || isDangerTravelContext(companion, firstNonBlank(companion.getBehaviorSettings().getRequestedUtilityAction(), "utility"), companion.getWorld().getRegistryKey().getValue().getPath(), hostileCount))) {
            return "caution";
        }
        return "safe";
    }

    private boolean shouldReturnAtDusk(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getWorld() == null) {
            return false;
        }
        long timeOfDay = Math.floorMod(companion.getWorld().getTime(), 24000L);
        if (timeOfDay < DUSK_TIME || timeOfDay >= NIGHT_START_TIME) {
            return false;
        }
        BlockPos anchor = selectEmergencyAnchor(companion, companion.getBlockPos());
        return anchor != null && estimateTravelSeconds(companion.getBlockPos(), anchor) >= Math.max(1L, (NIGHT_START_TIME - timeOfDay) / 20L);
    }

    private BlockPos selectEmergencyAnchor(CompanionEntity companion, BlockPos currentPos) {
        if (companion == null || companion.getWorld() == null) {
            return null;
        }
        BlockPos safeAnchor = this.utilityTrackedPositions.get("danger_safe_anchor");
        if (isSafeTravelAnchor(companion, safeAnchor)) {
            return safeAnchor.toImmutable();
        }
        BlockPos bed = resolveBedTarget(companion);
        if (bed != null && isSafeTravelAnchor(companion, bed)) {
            return bed.toImmutable();
        }
        BlockPos shelter = resolveShelterTarget(companion);
        if (isSafeTravelAnchor(companion, shelter)) {
            return shelter.toImmutable();
        }
        if (this.originPosition != null && isSafeTravelAnchor(companion, this.originPosition)) {
            return this.originPosition.toImmutable();
        }
        return currentPos == null ? null : currentPos.toImmutable();
    }

    private void cacheEmergencyRoute(CompanionEntity companion, BlockPos anchor, long currentTick, String state, boolean duskReturn, int hostileCount) {
        if (companion == null || anchor == null) {
            return;
        }
        this.utilityTrackedPositions.put("escape_route_anchor", anchor.toImmutable());
        String status = "survival:route_cache:state="
            + normalizeItem(firstNonBlank(state, "safe"))
            + ":anchor="
            + emergencyAnchorKind(companion, anchor)
            + ":target="
            + formatPos(anchor)
            + ":hostiles="
            + hostileCount
            + ":dusk="
            + duskReturn;
        this.latestSystemReports.put("survival_route", status);
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, status, "critical".equals(state) ? 3 : 1, currentTick, anchor);
    }

    private String emergencyAnchorKind(CompanionEntity companion, BlockPos anchor) {
        if (anchor == null) {
            return "none";
        }
        if (hasBedAnchor(companion, anchor)) {
            return "bed";
        }
        BlockPos safeAnchor = this.utilityTrackedPositions.get("danger_safe_anchor");
        if (safeAnchor != null && safeAnchor.equals(anchor)) {
            return "safe_anchor";
        }
        if (this.originPosition != null && this.originPosition.equals(anchor)) {
            return "origin";
        }
        return shelterAnchorType(companion, anchor);
    }

    private boolean hasBedAnchor(CompanionEntity companion, BlockPos anchor) {
        if (companion == null || anchor == null) {
            return false;
        }
        BlockPos bed = resolveBedTarget(companion);
        return bed != null && bed.equals(anchor);
    }

    private String emergencyStatusForPriority(CompanionEntity companion, long currentTick, String priorityStatus) {
        String priorityType = extractStatusValue(priorityStatus, "type", "");
        return switch (priorityType) {
            case "lava" -> firstNonBlank(
                handleStatusEmergency(companion, currentTick),
                waterBucketClutch(companion, currentTick),
                emergencyPotionUse(companion, currentTick),
                executeFlee(companion, currentTick),
                autoEquipTotem(companion, currentTick)
            );
            case "fall" -> firstNonBlank(
                detectCliff(companion, currentTick),
                waterBucketClutch(companion, currentTick),
                handleSuffocationOrVoid(companion, currentTick),
                emergencyPotionUse(companion, currentTick),
                autoEquipTotem(companion, currentTick)
            );
            case "mob" -> firstNonBlank(
                autoEquipTotem(companion, currentTick),
                raiseShield(companion, currentTick),
                executeFlee(companion, currentTick),
                emergencyPotionUse(companion, currentTick)
            );
            case "poison" -> firstNonBlank(
                handleStatusEmergency(companion, currentTick),
                handleFreezing(companion, currentTick),
                manageAir(companion, currentTick),
                emergencyPotionUse(companion, currentTick),
                autoEquipTotem(companion, currentTick)
            );
            case "hunger" -> firstNonBlank(
                autoEat(companion, currentTick),
                craftEmergencyFood(companion, currentTick),
                monitorFoodStock(companion, currentTick)
            );
            default -> firstNonBlank(
                autoEquipTotem(companion, currentTick),
                handleStatusEmergency(companion, currentTick),
                handleSuffocationOrVoid(companion, currentTick),
                manageAir(companion, currentTick),
                handleFreezing(companion, currentTick),
                detectCliff(companion, currentTick),
                waterBucketClutch(companion, currentTick),
                emergencyPotionUse(companion, currentTick),
                raiseShield(companion, currentTick),
                executeFlee(companion, currentTick),
                autoEat(companion, currentTick)
            );
        };
    }

    private String createSurvivalGoal(int deathCount) {
        return createSurvivalGoal(deathCount, null, this.lastSurvivalTick == Long.MIN_VALUE ? 0L : this.lastSurvivalTick);
    }

    private String createSurvivalGoal(int deathCount, CompanionEntity companion, long currentTick) {
        int safeDeathCount = Math.max(0, deathCount);
        if (safeDeathCount < DEATH_GOAL_TRIGGER) {
            this.lastSurvivalGoalStatus = "";
            return "";
        }
        String goal = this.inventoryController.countMatchingTarget("healing_potion") + this.inventoryController.countMatchingTarget("potion") < HEALING_POTION_MIN
            ? "stock_potions"
            : armorDurabilityFloor(companion) < 60
                ? "upgrade_armor"
                : "secure_base";
        if (companion != null && companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()) {
            companion.getBehaviorSettings().setRequestedUtilityAction(switch (goal) {
                case "stock_potions" -> "brew_potion";
                case "upgrade_armor" -> "repair_gear";
                default -> "survival_check";
            });
            companion.getBehaviorSettings().setRequestedUtilityTarget(goal);
        }
        String status = "survival:goal:type=" + goal + ":deaths=" + safeDeathCount + ":trigger=" + DEATH_GOAL_TRIGGER;
        if (status.equals(this.lastSurvivalGoalStatus)) {
            return "";
        }
        this.lastSurvivalGoalStatus = status;
        if (companion != null) {
            recordSurvivalEvent(companion, "survival_goal", status, currentTick, companion.getBlockPos());
        }
        return status;
    }

    private String queueEmergencyFishing(CompanionEntity companion, long currentTick) {
        if (companion == null
            || companion.getWorld() == null
            || !companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()
            || this.inventoryController.countMatchingTarget("fishing_rod") <= 0) {
            return "";
        }
        int foodCount = survivalFoodInventory().values().stream().mapToInt(Integer::intValue).sum();
        if (foodCount > FOOD_CRITICAL) {
            return "";
        }
        BlockPos waterPos = findNearbyFishableWater(companion);
        if (waterPos == null) {
            return "";
        }
        companion.getBehaviorSettings().setRequestedUtilityAction("fish");
        companion.getBehaviorSettings().setRequestedUtilityTarget(formatPos(waterPos));
        this.lastFishingStatus = "utility:fishing:queued:pos=" + formatPos(waterPos) + ":tick=" + currentTick;
        return this.lastFishingStatus;
    }

    private String detectCliff(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        Vec3d forward = survivalForwardVector(companion);
        if (forward.lengthSquared() < 0.0001D) {
            return "";
        }
        BlockPos currentPos = companion.getBlockPos();
        BlockPos scanPos = currentPos.add(
            (int) Math.round(forward.x * CLIFF_SCAN_RANGE),
            0,
            (int) Math.round(forward.z * CLIFF_SCAN_RANGE)
        );
        int dropHeight = cliffDropHeight(companion, scanPos);
        if (dropHeight < (int) Math.round(CLIFF_HEIGHT)) {
            this.lastCliffStatus = "";
            return "";
        }
        companion.getNavigation().stop();
        BlockPos sidestep = currentPos.add((int) Math.signum(-forward.z), 0, (int) Math.signum(forward.x));
        if (companion.getWorld().getBlockState(sidestep).isAir() && !companion.getWorld().getBlockState(sidestep.down()).isAir()) {
            startDangerTravel(companion, sidestep, "sidestep", "cliff", currentTick);
        } else if (this.originPosition != null) {
            startDangerTravel(companion, this.originPosition, "retreat", "cliff", currentTick);
        }
        String status = "survival:cliff:drop=" + dropHeight + ":scan=" + formatPos(scanPos);
        if (status.equals(this.lastCliffStatus)) {
            return "";
        }
        this.lastCliffStatus = status;
        recordSurvivalEvent(companion, "cliff_detected", status, currentTick, scanPos);
        return status;
    }

    private String manageAir(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getWorld() == null || companion.getAir() >= AIR_WARNING) {
            this.lastAirStatus = "";
            return "";
        }
        BlockPos currentPos = companion.getBlockPos();
        BlockPos bubblePos = findNearbySpecificBlock(companion, Blocks.BUBBLE_COLUMN);
        if (bubblePos != null) {
            startDangerTravel(companion, bubblePos, "bubble_column", "air", currentTick);
            String status = "survival:air:mode=bubble_column:air=" + companion.getAir() + ":pos=" + formatPos(bubblePos);
            if (status.equals(this.lastAirStatus)) {
                return "";
            }
            this.lastAirStatus = status;
            recordSurvivalEvent(companion, "air_manage", status, currentTick, bubblePos);
            return status;
        }
        companion.setVelocity(companion.getVelocity().x, Math.max(companion.getVelocity().y, 0.35D), companion.getVelocity().z);
        String status = "survival:air:mode=surface:air=" + companion.getAir()
            + ":critical=" + (companion.getAir() <= (int) Math.round(companion.getMaxAir() * OXYGEN_CRITICAL));
        if (status.equals(this.lastAirStatus)) {
            return "";
        }
        this.lastAirStatus = status;
        recordSurvivalEvent(companion, "air_manage", status, currentTick, currentPos);
        return status;
    }

    private String handleFreezing(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getWorld() == null || companion.getFrozenTicks() <= 0) {
            this.lastFreezeStatus = "";
            return "";
        }
        ItemStack feet = companion.getEquippedStack(EquipmentSlot.FEET);
        String feetId = feet.isEmpty() ? "" : Registries.ITEM.getId(feet.getItem()).getPath();
        boolean wearingLeatherBoots = feetId.contains("leather_boots");
        if (!wearingLeatherBoots && this.inventoryController.countMatchingTarget("leather_boots") > 0) {
            equipMainhandFromInventory(companion, "leather_boots", 1);
            ItemStack mainhand = companion.getEquippedStack(EquipmentSlot.MAINHAND);
            if (!mainhand.isEmpty()) {
                companion.equipStack(EquipmentSlot.FEET, mainhand.copy());
                companion.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }
            wearingLeatherBoots = true;
        }
        BlockPos warmPos = firstNonNull(
            findNearbySpecificBlock(companion, Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE),
            findNearbySpecificBlock(companion, Blocks.FURNACE, Blocks.BLAST_FURNACE, Blocks.SMOKER),
            findNearbySpecificBlock(companion, Blocks.TORCH)
        );
        if (warmPos != null) {
            startDangerTravel(companion, warmPos, "warm_source", "freeze", currentTick);
        } else if (this.originPosition != null) {
            startDangerTravel(companion, this.originPosition, "retreat", "freeze", currentTick);
        }
        if (companion.getWorld().getBlockState(companion.getBlockPos()).isOf(Blocks.POWDER_SNOW)) {
            companion.swingHand(Hand.MAIN_HAND);
            companion.getWorld().breakBlock(companion.getBlockPos(), false);
        }
        String status = "survival:freeze:escape=" + (warmPos != null ? "warm_source" : "retreat")
            + ":boots=" + wearingLeatherBoots
            + ":priority=" + Math.round(FREEZE_ESCAPE_PRIORITY * 100.0D);
        if (status.equals(this.lastFreezeStatus)) {
            return "";
        }
        this.lastFreezeStatus = status;
        recordSurvivalEvent(companion, "freeze_escape", status, currentTick, warmPos == null ? companion.getBlockPos() : warmPos);
        return status;
    }

    private String nightRoutine(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getWorld() == null || Math.floorMod(companion.getWorld().getTime(), 24000L) < NIGHT_START_TIME) {
            return "";
        }
        BlockPos bedPos = resolveBedTarget(companion);
        BlockPos anchorPos = bedPos == null ? companion.getBlockPos() : bedPos;
        List<HostileEntity> hostiles = companion.getWorld().getEntitiesByClass(
            HostileEntity.class,
            companion.getBoundingBox().expand(SLEEP_SAFETY_RADIUS),
            HostileEntity::isAlive
        );
        int closedDoors = closeNearbyOpenShelterDoors(companion, anchorPos);
        String lightStatus = ensureNightLighting(companion, anchorPos, currentTick);
        boolean canSleep = bedPos != null && hostiles.isEmpty();
        boolean queuedSleep = false;
        if (canSleep && companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()) {
            companion.getBehaviorSettings().setRequestedUtilityAction("use_bed");
            companion.getBehaviorSettings().setRequestedUtilityTarget("night_routine");
            queuedSleep = true;
        }
        String context = firstNonBlank(this.lastUtilityReport, this.lastSurvivalPriority, "survival_night");
        String planStatus = this.nightRoutineController.emitCode(
            this.nightRoutineController.planNightActivity(bedPos != null, true, hostiles.size()),
            context,
            this.utilityFailureCount
        );
        String status = firstNonBlank(
            closedDoors > 0 ? "survival:night_routine:doors_closed=" + closedDoors + ":priority=" + SURVIVAL_ROUTINE_PRIORITY : "",
            lightStatus,
            queuedSleep ? this.utilityNightSurvival.executeNightRoutine(companion.getWorld().getTime(), anchorPos, context, this.utilityFailureCount) : ""
        );
        this.lastNightRoutineStatus = status.isBlank() ? planStatus : status;
        if (!status.isBlank()) {
            this.lastNightRoutineStatus = status;
            recordSurvivalEvent(companion, "night_routine", status, currentTick, anchorPos);
        }
        return status;
    }

    private String nightWatch(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getWorld() == null || Math.floorMod(companion.getWorld().getTime(), 24000L) < NIGHT_START_TIME) {
            return "";
        }
        if (this.lastNightWatchTick != Long.MIN_VALUE && currentTick - this.lastNightWatchTick < NIGHT_SCAN_INTERVAL) {
            return "";
        }
        this.lastNightWatchTick = currentTick;
        List<HostileEntity> hostiles = companion.getWorld().getEntitiesByClass(
            HostileEntity.class,
            companion.getBoundingBox().expand(NIGHT_WATCH_RADIUS),
            HostileEntity::isAlive
        );
        if (hostiles.isEmpty()) {
            this.lastNightWatchStatus = "";
            return "";
        }
        HostileEntity nearest = hostiles.stream()
            .min(java.util.Comparator.comparingDouble(companion::squaredDistanceTo))
            .orElse(null);
        String hostileId = nearest == null ? "hostile" : Registries.ENTITY_TYPE.getId(nearest.getType()).getPath();
        companion.getBehaviorSettings().setRequestedCombatTarget(normalizeItem(hostileId));
        companion.getBehaviorSettings().setRequestedCombatNearbyOnly(true);
        String status = "survival:night_watch:hostiles=" + hostiles.size()
            + ":type=" + normalizeItem(hostileId)
            + ":anchor=" + formatPos(companion.getBlockPos());
        this.lastNightWatchStatus = status;
        recordSurvivalEvent(companion, "night_watch_alert", status, currentTick, nearest == null ? companion.getBlockPos() : nearest.getBlockPos());
        return status;
    }

    private String checkExplorationKit(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return "";
        }
        boolean explorationMode = companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.EXPLORE_AREA
            || !companion.getBehaviorSettings().getRequestedExplorationTarget().isBlank();
        if (!explorationMode) {
            return "";
        }
        int foodCount = survivalFoodInventory().values().stream().mapToInt(Integer::intValue).sum();
        int torchCount = this.inventoryController.countMatchingTarget("torch");
        int bucketCount = this.inventoryController.countMatchingTarget("bucket") + this.inventoryController.countMatchingTarget("water_bucket");
        boolean hasWeapon = this.inventoryController.countMatchingTarget("sword") > 0 || this.inventoryController.countMatchingTarget("bow") > 0;
        boolean ready = foodCount >= KIT_FOOD && torchCount >= KIT_TORCHES && bucketCount >= KIT_BUCKETS && hasWeapon;
        if (ready) {
            this.lastExplorationKitStatus = "survival:explore_kit:ready=true";
            return "";
        }
        if (this.tradeTaskController != null) {
            if (foodCount < KIT_FOOD) {
                this.tradeTaskController.requestCommodity("bread", KIT_FOOD - foodCount, "survival_explore_food");
            }
            if (torchCount < KIT_TORCHES) {
                this.tradeTaskController.requestCommodity("torch", KIT_TORCHES - torchCount, "survival_explore_torch");
            }
            if (bucketCount < KIT_BUCKETS) {
                this.tradeTaskController.requestCommodity("bucket", KIT_BUCKETS - bucketCount, "survival_explore_bucket");
            }
        }
        if (companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()) {
            companion.getBehaviorSettings().setRequestedUtilityAction("survival_check");
            companion.getBehaviorSettings().setRequestedUtilityTarget("exploration_kit");
        }
        List<String> missing = new java.util.ArrayList<>();
        if (foodCount < KIT_FOOD) {
            missing.add("food");
        }
        if (torchCount < KIT_TORCHES) {
            missing.add("torches");
        }
        if (bucketCount < KIT_BUCKETS) {
            missing.add("bucket");
        }
        if (!hasWeapon) {
            missing.add("weapon");
        }
        String status = "survival:explore_kit:ready=false:missing="
            + (missing.isEmpty() ? "none" : String.join(",", missing))
            + ":food=" + foodCount
            + ":torches=" + torchCount
            + ":bucket=" + bucketCount;
        this.lastExplorationKitStatus = status;
        recordSurvivalEvent(companion, "exploration_kit", status, currentTick, companion.getBlockPos());
        return status;
    }

    private String craftEmergencyFood(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        int foodCount = survivalFoodInventory().values().stream().mapToInt(Integer::intValue).sum();
        if (foodCount >= FOOD_LOW) {
            return "";
        }
        int wheatCount = this.inventoryController.countMatchingTarget("wheat");
        if (wheatCount >= 3) {
            int craftCount = Math.max(1, Math.min(3, wheatCount / 3));
            if (consumeInventoryItem("wheat", craftCount * 3)) {
                this.inventoryController.returnStack(new ItemStack(Items.BREAD, craftCount));
                String status = "survival:emergency_food:craft=bread:count=" + craftCount + ":priority=" + Math.round(EMERGENCY_FOOD_PRIORITY * 100.0D);
                this.lastCraftEmergencyFoodStatus = status;
                recordSurvivalEvent(companion, "emergency_food_craft", status, currentTick, companion.getBlockPos());
                return status;
            }
        }
        int rawFood = this.inventoryController.countMatchingTarget("beef")
            + this.inventoryController.countMatchingTarget("porkchop")
            + this.inventoryController.countMatchingTarget("chicken")
            + this.inventoryController.countMatchingTarget("potato");
        if (rawFood > 0 && findNearbyFurnace(companion) != null) {
            if (companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()) {
                companion.getBehaviorSettings().setRequestedUtilityAction("fuel_furnace");
                companion.getBehaviorSettings().setRequestedUtilityTarget("emergency_food");
            }
            String status = "survival:emergency_food:plan=cook:raw=" + rawFood;
            this.lastCraftEmergencyFoodStatus = status;
            recordSurvivalEvent(companion, "emergency_food_cook", status, currentTick, companion.getBlockPos());
            return status;
        }
        if (foodCount < FOOD_CRITICAL) {
            BlockPos foragePos = findEmergencyForageBlock(companion);
            if (foragePos != null) {
                companion.swingHand(Hand.MAIN_HAND);
                companion.getWorld().breakBlock(foragePos, true);
                String status = "survival:emergency_food:plan=forage:pos=" + formatPos(foragePos);
                this.lastCraftEmergencyFoodStatus = status;
                recordSurvivalEvent(companion, "emergency_food_forage", status, currentTick, foragePos);
                return status;
            }
        }
        return "";
    }

    private String manageConsumableStock(CompanionEntity companion, long currentTick) {
        if (companion == null) {
            return "";
        }
        int torchCount = this.inventoryController.countMatchingTarget("torch");
        if (torchCount < TORCH_MIN_STOCK) {
            if (companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()) {
                companion.getBehaviorSettings().setRequestedUtilityAction("manage_torch_stock");
                companion.getBehaviorSettings().setRequestedUtilityTarget("torch");
            }
            String status = "survival:consumable:item=torch:action=queue:count=" + torchCount;
            this.lastConsumableStockStatus = status;
            return status;
        }
        int bucketCount = this.inventoryController.countMatchingTarget("bucket") + this.inventoryController.countMatchingTarget("water_bucket");
        if (bucketCount < BUCKET_MIN) {
            if (this.inventoryController.countMatchingTarget("iron_ingot") >= 3 && consumeInventoryItem("iron_ingot", 3)) {
                this.inventoryController.returnStack(new ItemStack(Items.BUCKET));
                incrementSurvivalConsumableUse("bucket_crafted", 1);
                String status = "survival:consumable:item=bucket:action=craft:count=1";
                this.lastConsumableStockStatus = status;
                recordSurvivalEvent(companion, "consumable_bucket", status, currentTick, companion.getBlockPos());
                return status;
            }
            if (this.tradeTaskController != null) {
                this.tradeTaskController.requestCommodity("bucket", BUCKET_MIN - bucketCount, "survival_bucket_stock");
            }
            if (this.inventoryController.countMatchingTarget("bucket") > 0
                && findNearbyWaterSource(companion) != null
                && companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()) {
                companion.getBehaviorSettings().setRequestedUtilityAction("collect_water");
                companion.getBehaviorSettings().setRequestedUtilityTarget("water");
            }
            if (companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()) {
                companion.getBehaviorSettings().setRequestedUtilityAction("survival_check");
                companion.getBehaviorSettings().setRequestedUtilityTarget("consumable_stock");
            }
            String status = "survival:consumable:item=bucket:action=request:count=" + bucketCount;
            this.lastConsumableStockStatus = status;
            return status;
        }
        int bowCount = this.inventoryController.countMatchingTarget("bow") + this.inventoryController.countMatchingTarget("crossbow");
        int arrowCount = this.inventoryController.countMatchingTarget("arrow");
        if (bowCount > 0 && arrowCount < ARROW_MIN) {
            int craftSets = Math.min(
                this.inventoryController.countMatchingTarget("flint"),
                Math.min(this.inventoryController.countMatchingTarget("stick"), this.inventoryController.countMatchingTarget("feather"))
            );
            int neededSets = (int) Math.ceil((ARROW_MIN - arrowCount) / 4.0D);
            if (craftSets > 0) {
                int usedSets = Math.max(1, Math.min(craftSets, neededSets));
                if (consumeInventoryItem("flint", usedSets)
                    && consumeInventoryItem("stick", usedSets)
                    && consumeInventoryItem("feather", usedSets)) {
                    int craftedArrows = usedSets * 4;
                    this.inventoryController.returnStack(new ItemStack(Items.ARROW, craftedArrows));
                    incrementSurvivalConsumableUse("arrow_crafted", craftedArrows);
                    String status = "survival:consumable:item=arrow:action=craft:count=" + craftedArrows;
                    this.lastConsumableStockStatus = status;
                    recordSurvivalEvent(companion, "consumable_arrow", status, currentTick, companion.getBlockPos());
                    return status;
                }
            }
            if (this.tradeTaskController != null) {
                this.tradeTaskController.requestCommodity("arrow", Math.max(1, ARROW_MIN - arrowCount), "survival_arrow_stock");
            }
            if (companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()) {
                companion.getBehaviorSettings().setRequestedUtilityAction("survival_check");
                companion.getBehaviorSettings().setRequestedUtilityTarget("consumable_stock");
            }
            String status = "survival:consumable:item=arrow:action=request:count=" + arrowCount;
            this.lastConsumableStockStatus = status;
            return status;
        }
        this.lastConsumableStockStatus = "";
        return "";
    }

    private String autoEat(CompanionEntity companion, long currentTick) {
        Map<String, Integer> availableFood = survivalFoodInventory();
        int foodCount = availableFood.values().stream().mapToInt(Integer::intValue).sum();
        if (this.survivalHungerEstimate > FOOD_CRITICAL && foodCount <= FOOD_CRITICAL) {
            this.survivalHungerEstimate = FOOD_CRITICAL;
        }
        if (!this.utilityAutoEat.shouldEat(this.survivalHungerEstimate) || availableFood.isEmpty()) {
            return "";
        }
        FoodChoice foodChoice = selectFoodChoice(companion);
        if (foodChoice == null || foodChoice.itemId().isBlank() || !consumeInventoryItem(foodChoice.itemId(), 1)) {
            return "";
        }
        int restored = Math.max(1, foodChoice.hunger());
        this.survivalHungerEstimate = Math.min(20, this.survivalHungerEstimate + restored);
        healCompanion(companion, foodHealingValue(foodChoice.itemId()));
        companion.addFood(restored, foodChoice.saturation());
        companion.setCurrentHand(Hand.MAIN_HAND);
        companion.swingHand(Hand.MAIN_HAND);
        incrementSurvivalConsumableUse(foodChoice.itemId(), 1);
        String status = this.utilityAutoEat.emitCode(foodChoice.itemId(), restored, firstNonBlank(this.lastUtilityReport, "survival_auto"), this.utilityFailureCount)
            + ":duration="
            + EAT_DURATION_TICKS;
        status += ":saturation=" + Math.round(foodChoice.saturation() * 100.0D);
        this.lastEatStatus = status;
        recordSurvivalEvent(companion, "eat", status, currentTick, companion.getBlockPos());
        return status;
    }

    private FoodChoice selectFoodChoice(CompanionEntity companion) {
        List<ItemStack> extracted = this.inventoryController.extractMatchingStacks("");
        FoodChoice best = null;
        int hungerMissing = Math.max(1, 20 - this.survivalHungerEstimate);
        for (ItemStack stack : extracted) {
            if (stack == null || stack.isEmpty() || !stack.contains(DataComponentTypes.FOOD)) {
                continue;
            }
            FoodComponent food = stack.get(DataComponentTypes.FOOD);
            if (food == null) {
                continue;
            }
            String itemId = Registries.ITEM.getId(stack.getItem()).getPath();
            int hunger = Math.max(1, foodNutrition(food));
            double saturation = Math.max(0.0D, foodSaturation(food));
            double score = foodSelectionScore(itemId, hunger, saturation, hungerMissing);
            if (best == null || score > best.score()) {
                best = new FoodChoice(itemId, hunger, saturation, score);
            }
        }
        extracted.forEach(this.inventoryController::returnStack);
        return best;
    }

    private double foodSelectionScore(String itemId, int hunger, double saturation, int hungerMissing) {
        int safeHunger = Math.max(1, hunger);
        int safeMissing = Math.max(1, hungerMissing);
        double wastePenalty = Math.max(0, safeHunger - safeMissing) * 0.25D;
        double urgencyBonus = this.survivalHungerEstimate <= CRITICAL_HUNGER ? Math.min(4.0D, safeHunger) : Math.min(2.0D, safeHunger);
        double varietyBias = "golden_apple".equals(itemId) && this.survivalHungerEstimate > CRITICAL_HUNGER ? -2.0D : 0.0D;
        return Math.min(safeMissing, safeHunger) + saturation + urgencyBonus + varietyBias - wastePenalty;
    }

    private int foodNutrition(FoodComponent food) {
        if (food == null) {
            return 0;
        }
        for (String methodName : List.of("nutrition", "getNutrition", "hunger", "getHunger")) {
            try {
                java.lang.reflect.Method method = food.getClass().getMethod(methodName);
                Object result = method.invoke(food);
                if (result instanceof Number number) {
                    return Math.max(0, number.intValue());
                }
            } catch (ReflectiveOperationException ignored) {
                // Try the next compatible accessor.
            }
        }
        return 0;
    }

    private double foodSaturation(FoodComponent food) {
        if (food == null) {
            return 0.0D;
        }
        for (String methodName : List.of("saturation", "getSaturation", "saturationModifier", "getSaturationModifier")) {
            try {
                java.lang.reflect.Method method = food.getClass().getMethod(methodName);
                Object result = method.invoke(food);
                if (result instanceof Number number) {
                    return Math.max(0.0D, number.doubleValue());
                }
            } catch (ReflectiveOperationException ignored) {
                // Try the next compatible accessor.
            }
        }
        return 0.0D;
    }

    private String monitorFoodStock(CompanionEntity companion, long currentTick) {
        if (this.lastFoodCheckTick != Long.MIN_VALUE && currentTick - this.lastFoodCheckTick < FOOD_CHECK_INTERVAL) {
            return "";
        }
        this.lastFoodCheckTick = currentTick;
        Map<String, Integer> availableFood = survivalFoodInventory();
        int totalFood = availableFood.values().stream().mapToInt(Integer::intValue).sum();
        if (totalFood < FOOD_CRITICAL) {
            if (this.tradeTaskController != null) {
                this.tradeTaskController.requestCommodity("bread", FOOD_LOW, "survival_food_critical");
            }
            if (companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()) {
                companion.getBehaviorSettings().setRequestedUtilityAction("survival_check");
            }
            return "survival:food_stock:state=critical:count=" + totalFood;
        }
        if (totalFood < FOOD_LOW) {
            if (this.tradeTaskController != null) {
                this.tradeTaskController.requestCommodity("bread", FOOD_LOW - totalFood, "survival_food_low");
            }
            return "survival:food_stock:state=low:count=" + totalFood;
        }
        return "";
    }

    private String autoCookFood(CompanionEntity companion, long currentTick) {
        int rawFood = this.inventoryController.countMatchingTarget("beef")
            + this.inventoryController.countMatchingTarget("porkchop")
            + this.inventoryController.countMatchingTarget("chicken")
            + this.inventoryController.countMatchingTarget("potato");
        if (rawFood < RAW_FOOD_COOK_THRESHOLD) {
            return "";
        }
        if (companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()) {
            if (findNearbySpecificBlock(companion, Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE) != null) {
                companion.getBehaviorSettings().setRequestedUtilityAction("cook_campfire");
                companion.getBehaviorSettings().setRequestedUtilityTarget("campfire");
            } else if (findNearbyFurnace(companion) != null) {
                companion.getBehaviorSettings().setRequestedUtilityAction("fuel_furnace");
                companion.getBehaviorSettings().setRequestedUtilityTarget("coal");
            }
        }
        String cookTarget = "cook_campfire".equals(companion.getBehaviorSettings().getRequestedUtilityAction()) ? "campfire" : "furnace";
        String status = "survival:auto_cook:raw_food=" + rawFood + ":target=" + cookTarget;
        recordSurvivalEvent(companion, "cook_prepare", status, currentTick, companion.getBlockPos());
        return status;
    }

    private String emergencyPotionUse(CompanionEntity companion, long currentTick) {
        double healthRatio = companion.getMaxHealth() <= 0.0D ? 1.0D : companion.getHealth() / companion.getMaxHealth();
        if (healthRatio >= EMERGENCY_HEALTH_RATIO) {
            return "";
        }
        if (equipMainhandFromInventory(companion, "healing_potion", 1) || equipMainhandFromInventory(companion, "potion", 1)) {
            companion.heal((float) 8.0D);
            companion.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 120, 1));
            companion.setCurrentHand(Hand.MAIN_HAND);
            companion.swingHand(Hand.MAIN_HAND);
            incrementSurvivalConsumableUse("healing_potion", 1);
            String status = "survival:emergency_potion:type=healing:health=" + Math.round(healthRatio * 100.0D);
            recordSurvivalEvent(companion, "emergency_potion", status, currentTick, companion.getBlockPos());
            return status;
        }
        if (equipMainhandFromInventory(companion, "golden_apple", 1)) {
            companion.heal((float) 4.0D);
            companion.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 200, 1));
            companion.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 400, 0));
            companion.setCurrentHand(Hand.MAIN_HAND);
            companion.swingHand(Hand.MAIN_HAND);
            incrementSurvivalConsumableUse("golden_apple", 1);
            String status = "survival:emergency_food:type=golden_apple:health=" + Math.round(healthRatio * 100.0D);
            recordSurvivalEvent(companion, "golden_apple", status, currentTick, companion.getBlockPos());
            return status;
        }
        return "";
    }

    private String autoEquipTotem(CompanionEntity companion, long currentTick) {
        ItemStack offhand = companion.getEquippedStack(EquipmentSlot.OFFHAND);
        String offhandId = offhand.isEmpty() ? "" : Registries.ITEM.getId(offhand.getItem()).getPath();
        if ("totem_of_undying".equals(offhandId) || this.inventoryController.countMatchingTarget("totem_of_undying") <= 0) {
            return "";
        }
        if (!equipOffhandFromInventory(companion, "totem_of_undying", 1)) {
            return "";
        }
        incrementSurvivalConsumableUse("totem_of_undying", 1);
        String status = "survival:totem:equip=offhand";
        recordSurvivalEvent(companion, "totem_equip", status, currentTick, companion.getBlockPos());
        return status;
    }

    private String executeFlee(CompanionEntity companion, long currentTick) {
        double healthRatio = companion.getMaxHealth() <= 0.0D ? 1.0D : companion.getHealth() / companion.getMaxHealth();
        if (healthRatio >= FLEE_HEALTH_RATIO) {
            return "";
        }
        java.util.List<HostileEntity> hostiles = companion.getWorld().getEntitiesByClass(
            HostileEntity.class,
            companion.getBoundingBox().expand(FLEE_MOB_RANGE),
            hostile -> hostile.isAlive() && companion.canSee(hostile)
        );
        if (hostiles.isEmpty()) {
            return "";
        }
        double avgX = hostiles.stream().mapToDouble(HostileEntity::getX).average().orElse(companion.getX());
        double avgZ = hostiles.stream().mapToDouble(HostileEntity::getZ).average().orElse(companion.getZ());
        Vec3d away = new Vec3d(companion.getX() - avgX, 0.0D, companion.getZ() - avgZ);
        if (away.lengthSquared() < 0.0001D) {
            away = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        Vec3d fleeVector = away.normalize().multiply(FLEE_MOB_RANGE);
        BlockPos fleeTarget = selectFleeTarget(companion, fleeVector, avgX, avgZ);
        startDangerTravel(companion, fleeTarget, "evacuate", "hostiles", currentTick);
        companion.setVelocity(fleeVector.x * 0.1D, Math.max(companion.getVelocity().y, 0.1D), fleeVector.z * 0.1D);
        String status = "survival:flee:hostiles=" + hostiles.size() + ":target=" + formatPos(fleeTarget);
        recordSurvivalEvent(companion, "flee", status, currentTick, fleeTarget);
        return status;
    }

    private BlockPos selectFleeTarget(CompanionEntity companion, Vec3d fleeVector, double avgX, double avgZ) {
        BlockPos safeAnchor = this.utilityTrackedPositions.get("danger_safe_anchor");
        if (isSaferThanCurrent(companion, safeAnchor, avgX, avgZ)) {
            return safeAnchor.toImmutable();
        }
        BlockPos shelterPos = resolveShelterTarget(companion);
        if (isSaferThanCurrent(companion, shelterPos, avgX, avgZ)) {
            return shelterPos.toImmutable();
        }
        BlockPos baseTarget = companion.getBlockPos().add((int) Math.round(fleeVector.x), 0, (int) Math.round(fleeVector.z));
        if (!companion.getWorld().getBlockState(baseTarget.down()).isAir()) {
            return baseTarget;
        }
        return this.originPosition == null ? baseTarget : this.originPosition.toImmutable();
    }

    private boolean isSaferThanCurrent(CompanionEntity companion, BlockPos candidate, double avgX, double avgZ) {
        if (companion == null || companion.getWorld() == null || candidate == null) {
            return false;
        }
        double currentDistance = companion.getPos().squaredDistanceTo(avgX, companion.getY(), avgZ);
        double candidateDistance = Vec3d.ofCenter(candidate).squaredDistanceTo(avgX, candidate.getY(), avgZ);
        return candidateDistance > currentDistance + 4.0D && !companion.getWorld().getBlockState(candidate.down()).isAir();
    }

    private String waterBucketClutch(CompanionEntity companion, long currentTick) {
        if (companion.fallDistance < FALL_HEIGHT_THRESHOLD || this.inventoryController.countMatchingTarget("water_bucket") <= 0) {
            return "";
        }
        BlockPos landingPos = companion.getBlockPos().down();
        if (!companion.getWorld().getBlockState(landingPos).isAir() || !companion.getWorld().getBlockState(landingPos.up()).isAir()) {
            return "";
        }
        companion.getWorld().setBlockState(landingPos, Blocks.WATER.getDefaultState());
        companion.fallDistance = (float) 0.0D;
        incrementSurvivalConsumableUse("water_bucket", 1);
        String status = "survival:water_bucket_clutch:pos=" + formatPos(landingPos);
        recordSurvivalEvent(companion, "water_bucket_clutch", status, currentTick, landingPos);
        return status;
    }

    private String raiseShield(CompanionEntity companion, long currentTick) {
        if (currentTick < this.shieldRaisedUntilTick) {
            return "";
        }
        java.util.List<ProjectileEntity> projectiles = companion.getWorld().getEntitiesByClass(
            ProjectileEntity.class,
            companion.getBoundingBox().expand(SHIELD_RAISE_DISTANCE),
            projectile -> projectile != null && projectile.isAlive()
        );
        if (projectiles.isEmpty() || this.inventoryController.countMatchingTarget("shield") <= 0) {
            return "";
        }
        if (!equipOffhandFromInventory(companion, "shield", 1)) {
            return "";
        }
        companion.setCurrentHand(Hand.OFF_HAND);
        this.shieldRaisedUntilTick = currentTick + SHIELD_DURATION_TICKS;
        String status = "survival:shield:raised:projectiles=" + projectiles.size() + ":duration=" + SHIELD_DURATION_TICKS;
        recordSurvivalEvent(companion, "shield_raise", status, currentTick, companion.getBlockPos());
        return status;
    }

    private String handleStatusEmergency(CompanionEntity companion, long currentTick) {
        if (companion.isOnFire()) {
            BlockPos waterPos = companion.getBlockPos();
            if (companion.getWorld().getBlockState(waterPos).isAir()) {
                companion.getWorld().setBlockState(waterPos, Blocks.WATER.getDefaultState());
            }
            companion.extinguish();
            incrementSurvivalConsumableUse("water_bucket", 1);
            String status = "survival:status_emergency:type=fire:priority=" + FIRE_RESPONSE_PRIORITY;
            recordSurvivalEvent(companion, "fire_response", status, currentTick, waterPos);
            return status;
        }
        if (companion.hasStatusEffect(StatusEffects.POISON) || companion.hasStatusEffect(StatusEffects.WITHER)) {
            if (equipMainhandFromInventory(companion, "milk_bucket", 1)) {
                companion.removeStatusEffect(StatusEffects.POISON);
                companion.removeStatusEffect(StatusEffects.WITHER);
                companion.setCurrentHand(Hand.MAIN_HAND);
                companion.swingHand(Hand.MAIN_HAND);
                incrementSurvivalConsumableUse("milk_bucket", 1);
                String status = "survival:status_emergency:type=cleanse";
                recordSurvivalEvent(companion, "cleanse", status, currentTick, companion.getBlockPos());
                return status;
            }
        }
        return "";
    }

    private String handleSuffocationOrVoid(CompanionEntity companion, long currentTick) {
        BlockPos currentPos = companion.getBlockPos();
        if (!companion.getWorld().getBlockState(currentPos).isAir() && !companion.getWorld().getBlockState(currentPos.up()).isAir()) {
            companion.swingHand(Hand.MAIN_HAND);
            companion.getWorld().breakBlock(currentPos.up(), true);
            String status = "survival:suffocation_escape:pos=" + formatPos(currentPos.up());
            recordSurvivalEvent(companion, "suffocation_escape", status, currentTick, currentPos.up());
            return status;
        }
        if (companion.getY() < VOID_Y_THRESHOLD) {
            if (this.inventoryController.countMatchingTarget("ender_pearl") > 0) {
                consumeInventoryItem("ender_pearl", 1);
                if (this.originPosition != null) {
                    companion.getNavigation().startMovingTo(this.originPosition.getX() + 0.5D, this.originPosition.getY(), this.originPosition.getZ() + 0.5D, 1.25D);
                }
                companion.setVelocity(companion.getVelocity().x, 0.7D, companion.getVelocity().z);
                incrementSurvivalConsumableUse("ender_pearl", 1);
                String status = "survival:void_escape:method=ender_pearl";
                recordSurvivalEvent(companion, "void_escape", status, currentTick, currentPos);
                return status;
            }
        }
        if (companion.isSubmergedInWater() && companion.getAir() < AIR_LOW_THRESHOLD) {
            companion.setVelocity(companion.getVelocity().x, Math.max(companion.getVelocity().y, 0.3D), companion.getVelocity().z);
            String status = "survival:air_escape:air=" + companion.getAir();
            recordSurvivalEvent(companion, "air_escape", status, currentTick, currentPos);
            return status;
        }
        return "";
    }

    private String maintainHealingPotionStock(CompanionEntity companion, long currentTick) {
        if (this.lastPotionCheckTick != Long.MIN_VALUE && currentTick - this.lastPotionCheckTick < POTION_CHECK_INTERVAL) {
            return "";
        }
        this.lastPotionCheckTick = currentTick;
        int potionCount = this.inventoryController.countMatchingTarget("healing_potion") + this.inventoryController.countMatchingTarget("potion");
        if (potionCount >= HEALING_POTION_MIN) {
            return "";
        }
        if (this.tradeTaskController != null) {
            this.tradeTaskController.requestCommodity("healing_potion", HEALING_POTION_MIN - potionCount, "survival_potion_stock");
        }
        if (companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()) {
            companion.getBehaviorSettings().setRequestedUtilityAction("brew_potion");
            companion.getBehaviorSettings().setRequestedUtilityTarget("healing");
        }
        return "survival:potion_stock:state=low:count=" + potionCount;
    }

    private Map<String, Integer> survivalFoodInventory() {
        Map<String, Integer> inventory = new LinkedHashMap<>();
        for (String itemId : java.util.List.of("golden_apple", "cooked_beef", "cooked_porkchop", "bread", "carrot", "potato")) {
            int count = this.inventoryController.countMatchingTarget(itemId);
            if (count > 0) {
                inventory.put(itemId, count);
            }
        }
        return inventory;
    }

    private boolean equipMainhandFromInventory(CompanionEntity companion, String itemId, int amount) {
        java.util.List<ItemStack> extracted = this.inventoryController.extractMatchingStacks(itemId, amount);
        if (extracted.isEmpty()) {
            return false;
        }
        ItemStack selected = extracted.getFirst();
        if (selected.isEmpty()) {
            extracted.forEach(this.inventoryController::returnStack);
            return false;
        }
        ItemStack currentMainhand = companion.getEquippedStack(EquipmentSlot.MAINHAND);
        if (!currentMainhand.isEmpty()) {
            this.inventoryController.returnStack(currentMainhand.copy());
        }
        companion.equipStack(EquipmentSlot.MAINHAND, selected.copy());
        for (int index = 1; index < extracted.size(); index++) {
            this.inventoryController.returnStack(extracted.get(index));
        }
        return true;
    }

    private boolean equipOffhandFromInventory(CompanionEntity companion, String itemId, int amount) {
        ItemStack currentOffhand = companion.getEquippedStack(EquipmentSlot.OFFHAND);
        String currentId = currentOffhand.isEmpty() ? "" : Registries.ITEM.getId(currentOffhand.getItem()).getPath();
        if (itemId.equals(currentId)) {
            return true;
        }
        java.util.List<ItemStack> extracted = this.inventoryController.extractMatchingStacks(itemId, amount);
        if (extracted.isEmpty()) {
            return false;
        }
        ItemStack selected = extracted.getFirst();
        if (!currentOffhand.isEmpty()) {
            this.inventoryController.returnStack(currentOffhand.copy());
        }
        companion.equipStack(EquipmentSlot.OFFHAND, selected.copy());
        for (int index = 1; index < extracted.size(); index++) {
            this.inventoryController.returnStack(extracted.get(index));
        }
        return true;
    }

    private boolean consumeInventoryItem(String itemId, int amount) {
        java.util.List<ItemStack> extracted = this.inventoryController.extractMatchingStacks(itemId, amount);
        return !extracted.isEmpty() && extracted.stream().mapToInt(ItemStack::getCount).sum() >= Math.max(1, amount);
    }

    private void healCompanion(CompanionEntity companion, double amount) {
        if (companion == null || amount <= 0.0D) {
            return;
        }
        companion.heal((float) amount);
    }

    private double foodHealingValue(String itemId) {
        return switch (itemId == null ? "" : itemId) {
            case "golden_apple" -> 4.0D;
            case "cooked_beef", "cooked_porkchop" -> 3.0D;
            case "bread" -> 2.0D;
            default -> 1.0D;
        };
    }

    private void recordSurvivalEvent(CompanionEntity companion, String type, String status, long currentTick, BlockPos pos) {
        String safeType = type == null || type.isBlank() ? "survival" : type;
        String safeStatus = status == null || status.isBlank() ? "survival:event" : status;
        this.survivalEventCounts.merge(safeType, 1, Integer::sum);
        this.recentSurvivalEvents.addFirst(safeStatus);
        while (this.recentSurvivalEvents.size() > 16) {
            this.recentSurvivalEvents.removeLast();
        }
        if (pos != null) {
            this.survivalHazardPositions.put(safeType, pos.toImmutable());
            while (this.survivalHazardPositions.size() > 16) {
                String firstKey = this.survivalHazardPositions.keySet().iterator().next();
                this.survivalHazardPositions.remove(firstKey);
            }
        }
        Map<String, Object> eventData = new LinkedHashMap<>();
        eventData.put("status", safeStatus);
        eventData.put("summary", safeStatus);
        if (pos != null) {
            eventData.put("x", pos.getX());
            eventData.put("y", pos.getY());
            eventData.put("z", pos.getZ());
        }
        emitSurvivalEvent(companion, safeType, eventData, currentTick, pos);
        this.latestSystemReports.put("survival", safeStatus);
        if (companion != null && pos != null) {
            companion.getMemorySystem().record(MemoryEventType.OBSERVATION, safeStatus, 2, currentTick, pos);
        }
    }

    private void emitSurvivalEvent(String type, Map<String, Object> data) {
        emitSurvivalEvent(null, type, data, this.lastSurvivalTick == Long.MIN_VALUE ? 0L : this.lastSurvivalTick, null);
    }

    private void emitSurvivalEvent(CompanionEntity companion, String type, Map<String, Object> data, long currentTick, BlockPos pos) {
        String safeType = normalizeItem(type == null || type.isBlank() ? "survival" : type);
        Map<String, Object> safeData = new LinkedHashMap<>();
        if (data != null) {
            data.forEach((key, value) -> {
                if (key != null && !key.isBlank() && value != null) {
                    safeData.put(normalizeItem(key), value);
                }
            });
        }
        int priority = survivalEventPriority(safeType, safeData);
        this.utilityEventBus.publish("survival", safeType, currentTick);
        this.utilitySurvivalEventBus.publish(safeType, priority, safeData, currentTick);
        this.utilitySurvivalSkillTracker.addExperience(safeType, Math.max(2, priority));
        this.lastSurvivalEventTick = currentTick;
        updateSurvivalEmotion(companion, safeType, currentTick);
        learnFromSurvival(companion, safeType, isSuccessfulSurvivalEvent(safeType), currentTick, pos);
        logSurvivalDebug("event", safeType + ":" + priority);
    }

    private int survivalEventPriority(String eventType, Map<String, Object> data) {
        String safeType = eventType == null ? "" : eventType;
        if (containsStatusToken(safeType, "lava", "fire", "void")) {
            return (int) Math.round(P_LAVA);
        }
        if (containsStatusToken(safeType, "fall", "water_bucket", "suffocation")) {
            return (int) Math.round(P_FALL);
        }
        if (containsStatusToken(safeType, "mob", "flee", "shield", "night_watch", "totem")) {
            return (int) Math.round(P_MOB);
        }
        if (containsStatusToken(safeType, "poison", "cleanse", "wither")) {
            return (int) Math.round(P_POISON);
        }
        if (containsStatusToken(safeType, "food", "eat", "hunger")) {
            return (int) Math.round(P_HUNGER);
        }
        Object explicit = data == null ? null : data.get("priority");
        if (explicit instanceof Number number) {
            return Math.max(0, (int) Math.round(number.doubleValue()));
        }
        return 1;
    }

    private String updateSurvivalEmotion(CompanionEntity companion, String eventType, long currentTick) {
        String safeType = eventType == null || eventType.isBlank() ? "survival" : eventType;
        EmotionState emotionState = EmotionState.ALERT;
        String emotionCode = "survival:emotion=alert";
        if (containsStatusToken(safeType, "recovery", "cleanse", "air_escape", "night_routine", "water_bucket_clutch")) {
            emotionState = companion != null && companion.getMaxHealth() > 0.0D && companion.getHealth() / companion.getMaxHealth() <= NARROW_ESCAPE_RATIO
                ? EmotionState.EXCITED
                : EmotionState.HAPPY;
            emotionCode = emotionState == EmotionState.EXCITED ? "survival:emotion=narrow_escape" : "survival:emotion=relieved";
        } else if (this.survivalEventCounts.getOrDefault(safeType, 0) >= 3 || containsStatusToken(safeType, "night_watch", "danger", "flee", "void", "lava")) {
            emotionState = EmotionState.AFRAID;
            emotionCode = "survival:emotion=afraid";
        }
        if (companion != null && companion.getWorld() != null) {
            companion.getEmotionController().requestTransition(emotionState, "survival_runtime", currentTick);
        }
        this.lastSurvivalEmotion = emotionCode;
        this.latestSystemReports.put("survival_emotion", emotionCode);
        return emotionCode;
    }

    private void learnFromSurvival(CompanionEntity companion, String situation, boolean survived, long currentTick, BlockPos pos) {
        String safeSituation = normalizeItem(situation == null || situation.isBlank() ? "survival" : situation);
        this.utilitySurvivalLearner.record(safeSituation, survived);
        if (survived) {
            this.survivalSuccessCount++;
        } else {
            this.survivalFailureCount++;
        }
        double nextBias = this.survivalLearnedBias.getOrDefault(safeSituation, 0.0D) + (survived ? SURVIVAL_LEARN_RATE : -SURVIVAL_LEARN_RATE);
        this.survivalLearnedBias.put(safeSituation, Math.max(-1.0D, Math.min(1.0D, nextBias)));
        if (companion != null && companion.getWorld() != null) {
            BlockPos learnedPos = pos == null ? companion.getBlockPos() : pos;
            companion.getMemorySystem().recordActionOutcome(
                "survival_" + safeSituation,
                survived,
                currentTick,
                learnedPos,
                "survival:learn:situation=" + safeSituation + ":survived=" + survived
            );
            companion.getMemorySystem().learnDangerAvoidance(learnedPos, safeSituation, currentTick);
        }
    }

    public void writeSurvivalNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtCompound survivalNbt = new NbtCompound();
        survivalNbt.putInt("HungerEstimate", this.survivalHungerEstimate);
        survivalNbt.putLong("LastFoodCheckTick", this.lastFoodCheckTick);
        survivalNbt.putLong("LastPotionCheckTick", this.lastPotionCheckTick);
        survivalNbt.putLong("LastSurvivalTick", this.lastSurvivalTick);
        survivalNbt.putLong("LastNightWatchTick", this.lastNightWatchTick);
        survivalNbt.putLong("LastHealthCheckTick", this.lastSurvivalHealthCheckTick);
        survivalNbt.putLong("LastStatsTick", this.lastSurvivalStatsTick);
        survivalNbt.putInt("SuccessCount", this.survivalSuccessCount);
        survivalNbt.putInt("FailureCount", this.survivalFailureCount);
        survivalNbt.putInt("DangerTravelCount", this.dangerTravelCount);
        survivalNbt.putInt("DangerTravelDamageCount", this.dangerTravelDamageCount);
        survivalNbt.putInt("DangerTravelEscapeCount", this.dangerTravelEscapeCount);
        survivalNbt.putString("LastPriority", this.lastSurvivalPriority);
        survivalNbt.putString("LastRoutine", this.lastSurvivalRoutineStatus);
        survivalNbt.putString("LastHealth", this.lastSurvivalHealthStatus);
        survivalNbt.putString("LastEmotion", this.lastSurvivalEmotion);
        survivalNbt.putString("LastDangerTravel", this.lastDangerTravelStatus);
        survivalNbt.putString("LastEmergencyRoute", this.lastEmergencyRouteStatus);
        NbtList eventCountList = new NbtList();
        this.survivalEventCounts.forEach((type, count) -> {
            NbtCompound eventNbt = new NbtCompound();
            eventNbt.putString("Type", type);
            eventNbt.putInt("Count", Math.max(0, count));
            eventCountList.add(eventNbt);
        });
        survivalNbt.put("EventCounts", eventCountList);
        NbtList recentEventList = new NbtList();
        for (String event : this.recentSurvivalEvents) {
            NbtCompound eventNbt = new NbtCompound();
            eventNbt.putString("Event", event);
            recentEventList.add(eventNbt);
        }
        survivalNbt.put("RecentEvents", recentEventList);
        NbtList consumableList = new NbtList();
        this.survivalConsumableUses.forEach((itemId, count) -> {
            NbtCompound itemNbt = new NbtCompound();
            itemNbt.putString("Item", itemId);
            itemNbt.putInt("Count", Math.max(0, count));
            consumableList.add(itemNbt);
        });
        survivalNbt.put("Consumables", consumableList);
        NbtList biasList = new NbtList();
        this.survivalLearnedBias.forEach((situation, bias) -> {
            NbtCompound biasNbt = new NbtCompound();
            biasNbt.putString("Situation", situation);
            biasNbt.putDouble("Bias", bias);
            biasList.add(biasNbt);
        });
        survivalNbt.put("LearnedBias", biasList);
        NbtList hazardList = new NbtList();
        this.survivalHazardPositions.forEach((type, pos) -> {
            if (pos == null) {
                return;
            }
            NbtCompound hazardNbt = new NbtCompound();
            hazardNbt.putString("Type", type);
            hazardNbt.putIntArray("Pos", new int[] {pos.getX(), pos.getY(), pos.getZ()});
            hazardList.add(hazardNbt);
        });
        survivalNbt.put("HazardPositions", hazardList);
        nbt.put(NBT_KEY_SURVIVAL, survivalNbt);
    }

    public void readSurvivalNbt(NbtCompound nbt) {
        this.survivalHungerEstimate = 20;
        this.lastFoodCheckTick = Long.MIN_VALUE;
        this.lastPotionCheckTick = Long.MIN_VALUE;
        this.lastSurvivalTick = Long.MIN_VALUE;
        this.lastNightWatchTick = Long.MIN_VALUE;
        this.lastSurvivalHealthCheckTick = Long.MIN_VALUE;
        this.lastSurvivalStatsTick = Long.MIN_VALUE;
        this.survivalSuccessCount = 0;
        this.survivalFailureCount = 0;
        this.dangerTravelCount = 0;
        this.dangerTravelDamageCount = 0;
        this.dangerTravelEscapeCount = 0;
        this.lastSurvivalPriority = "";
        this.lastSurvivalRoutineStatus = "";
        this.lastSurvivalHealthStatus = "";
        this.lastSurvivalEmotion = "";
        this.lastDangerTravelStatus = "";
        this.lastEmergencyRouteStatus = "";
        this.survivalEventCounts.clear();
        this.recentSurvivalEvents.clear();
        this.survivalConsumableUses.clear();
        this.survivalLearnedBias.clear();
        this.survivalHazardPositions.clear();
        this.cachedSurvivalStats = Map.of();
        if (nbt == null || !nbt.contains(NBT_KEY_SURVIVAL, NbtElement.COMPOUND_TYPE)) {
            return;
        }
        NbtCompound survivalNbt = nbt.getCompound(NBT_KEY_SURVIVAL);
        this.survivalHungerEstimate = Math.max(0, Math.min(20, survivalNbt.getInt("HungerEstimate")));
        this.lastFoodCheckTick = survivalNbt.getLong("LastFoodCheckTick");
        this.lastPotionCheckTick = survivalNbt.getLong("LastPotionCheckTick");
        this.lastSurvivalTick = survivalNbt.getLong("LastSurvivalTick");
        this.lastNightWatchTick = survivalNbt.getLong("LastNightWatchTick");
        this.lastSurvivalHealthCheckTick = survivalNbt.getLong("LastHealthCheckTick");
        this.lastSurvivalStatsTick = survivalNbt.getLong("LastStatsTick");
        this.survivalSuccessCount = Math.max(0, survivalNbt.getInt("SuccessCount"));
        this.survivalFailureCount = Math.max(0, survivalNbt.getInt("FailureCount"));
        this.dangerTravelCount = Math.max(0, survivalNbt.getInt("DangerTravelCount"));
        this.dangerTravelDamageCount = Math.max(0, survivalNbt.getInt("DangerTravelDamageCount"));
        this.dangerTravelEscapeCount = Math.max(0, survivalNbt.getInt("DangerTravelEscapeCount"));
        this.lastSurvivalPriority = survivalNbt.getString("LastPriority");
        this.lastSurvivalRoutineStatus = survivalNbt.getString("LastRoutine");
        this.lastSurvivalHealthStatus = survivalNbt.getString("LastHealth");
        this.lastSurvivalEmotion = survivalNbt.getString("LastEmotion");
        this.lastDangerTravelStatus = survivalNbt.getString("LastDangerTravel");
        this.lastEmergencyRouteStatus = survivalNbt.getString("LastEmergencyRoute");
        NbtList eventCountList = survivalNbt.getList("EventCounts", NbtElement.COMPOUND_TYPE);
        for (int index = 0; index < eventCountList.size(); index++) {
            NbtCompound eventNbt = eventCountList.getCompound(index);
            this.survivalEventCounts.put(eventNbt.getString("Type"), Math.max(0, eventNbt.getInt("Count")));
        }
        NbtList recentEventList = survivalNbt.getList("RecentEvents", NbtElement.COMPOUND_TYPE);
        for (int index = 0; index < recentEventList.size(); index++) {
            String event = recentEventList.getCompound(index).getString("Event");
            if (!event.isBlank()) {
                this.recentSurvivalEvents.addLast(event);
            }
        }
        NbtList consumableList = survivalNbt.getList("Consumables", NbtElement.COMPOUND_TYPE);
        for (int index = 0; index < consumableList.size(); index++) {
            NbtCompound consumableNbt = consumableList.getCompound(index);
            this.survivalConsumableUses.put(consumableNbt.getString("Item"), Math.max(0, consumableNbt.getInt("Count")));
        }
        NbtList biasList = survivalNbt.getList("LearnedBias", NbtElement.COMPOUND_TYPE);
        for (int index = 0; index < biasList.size(); index++) {
            NbtCompound biasNbt = biasList.getCompound(index);
            this.survivalLearnedBias.put(biasNbt.getString("Situation"), Math.max(-1.0D, Math.min(1.0D, biasNbt.getDouble("Bias"))));
        }
        NbtList hazardList = survivalNbt.getList("HazardPositions", NbtElement.COMPOUND_TYPE);
        for (int index = 0; index < hazardList.size(); index++) {
            NbtCompound hazardNbt = hazardList.getCompound(index);
            int[] pos = hazardNbt.getIntArray("Pos");
            if (pos.length == 3) {
                this.survivalHazardPositions.put(hazardNbt.getString("Type"), new BlockPos(pos[0], pos[1], pos[2]));
            }
        }
    }

    public Map<String, Object> getSurvivalStats() {
        return getSurvivalStats(this.lastSurvivalTick == Long.MIN_VALUE ? 0L : this.lastSurvivalTick);
    }

    public Map<String, Object> getSurvivalStats(long currentTick) {
        long resolvedTick = Math.max(0L, currentTick);
        if (!this.cachedSurvivalStats.isEmpty() && resolvedTick - this.lastSurvivalStatsTick < SURVIVAL_STATS_INTERVAL) {
            return this.cachedSurvivalStats;
        }
        this.lastSurvivalStatsTick = resolvedTick;
        Map<String, Object> stats = new LinkedHashMap<>();
        int totalEvents = this.survivalEventCounts.values().stream().mapToInt(Integer::intValue).sum();
        int totalConsumables = this.survivalConsumableUses.values().stream().mapToInt(Integer::intValue).sum();
        int attempts = Math.max(0, this.survivalSuccessCount + this.survivalFailureCount);
        double successRate = attempts <= 0 ? 1.0D : (double) this.survivalSuccessCount / (double) attempts;
        String frequentThreat = this.survivalEventCounts.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("none");
        stats.put("total_events", totalEvents);
        stats.put("success_count", this.survivalSuccessCount);
        stats.put("failure_count", this.survivalFailureCount);
        stats.put("success_rate", (int) Math.round(successRate * 100.0D));
        stats.put("consumables_used", totalConsumables);
        stats.put("consumable_breakdown", new LinkedHashMap<>(this.survivalConsumableUses));
        stats.put("most_frequent_threat", frequentThreat);
        stats.put("danger_travel", getDangerTravelStats());
        stats.put("last_route", this.lastEmergencyRouteStatus);
        stats.put("last_priority", this.lastSurvivalPriority);
        stats.put("last_goal", this.lastSurvivalGoalStatus);
        stats.put("last_health", this.lastSurvivalHealthStatus);
        stats.put("last_emotion", this.lastSurvivalEmotion);
        this.cachedSurvivalStats = Map.copyOf(stats);
        return this.cachedSurvivalStats;
    }

    public Map<String, Object> getDangerTravelStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("count", this.dangerTravelCount);
        stats.put("damage_events", this.dangerTravelDamageCount);
        stats.put("escape_events", this.dangerTravelEscapeCount);
        stats.put("last_status", this.lastDangerTravelStatus);
        stats.put("last_route", this.lastEmergencyRouteStatus);
        stats.put("cached_anchor", formatPos(this.utilityTrackedPositions.get("escape_route_anchor")));
        return Map.copyOf(stats);
    }

    private String emitUtilityEvent(String type, Map<String, Object> data) {
        String safeType = normalizeItem(type == null || type.isBlank() ? "utility" : type);
        Map<String, Object> safeData = new LinkedHashMap<>();
        if (data != null) {
            data.forEach((key, value) -> {
                if (key != null && !key.isBlank() && value != null) {
                    safeData.put(normalizeItem(key), value);
                }
            });
        }
        int priority = 1;
        Object explicitPriority = safeData.get("priority");
        if (explicitPriority instanceof Number number) {
            priority = Math.max(0, (int) Math.round(number.doubleValue()));
        }
        this.utilityEventCounts.merge(safeType, 1, Integer::sum);
        this.recentUtilityEvents.addLast("utility:event:type=" + safeType + ":priority=" + priority);
        while (this.recentUtilityEvents.size() > 12) {
            this.recentUtilityEvents.removeFirst();
        }
        Object posValue = safeData.get("pos");
        if (posValue instanceof BlockPos pos) {
            this.utilityTrackedPositions.put(safeType, pos.toImmutable());
        }
        StringBuilder summary = new StringBuilder("utility:event:type=").append(safeType).append(":priority=").append(priority);
        if (safeData.containsKey("status")) {
            summary.append(":status=").append(normalizeItem(String.valueOf(safeData.get("status"))));
        }
        this.latestSystemReports.put("utility_event", summary.toString());
        return summary.toString();
    }

    public void writeUtilityNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtCompound utilityNbt = new NbtCompound();
        utilityNbt.putLong("LastExecutionTick", this.lastUtilityExecutionTick);
        utilityNbt.putLong("LastTorchTick", this.lastTorchPlaceTick);
        utilityNbt.putLong("LastDoorTick", this.lastDoorInteractTick);
        utilityNbt.putLong("LastWaterTick", this.lastWaterInteractTick);
        utilityNbt.putLong("LastCampfireTick", this.lastCampfireCookTick);
        utilityNbt.putLong("LastHealthTick", this.lastUtilityHealthCheckTick);
        utilityNbt.putLong("LastEventTick", this.lastUtilityEventTick);
        utilityNbt.putString("LastEmotion", this.lastUtilityEmotion);
        utilityNbt.putString("LastHealth", this.lastUtilityHealthStatus);
        utilityNbt.putString("LastExecution", this.lastUtilityExecutionStatus);
        utilityNbt.putString("LastDurability", this.lastDurabilityStatus);
        utilityNbt.putString("LastRespawn", this.lastRespawnStatus);
        utilityNbt.putString("LastTool", this.lastToolStatus);
        utilityNbt.putString("LastFishing", this.lastFishingStatus);
        utilityNbt.putLong("LastFishingCheckTick", this.lastFishingCheckTick);
        utilityNbt.putLong("LastFishingCastTick", this.lastFishingCastTick);
        utilityNbt.putLong("LastFishingRecastTick", this.lastFishingRecastTick);
        utilityNbt.putInt("FishingCasts", Math.max(0, this.fishingCastCount));
        utilityNbt.putInt("FishingCatches", Math.max(0, this.fishingCatchCount));
        if (this.fishingWaterPos != null) {
            utilityNbt.putIntArray("FishingWaterPos", new int[] {this.fishingWaterPos.getX(), this.fishingWaterPos.getY(), this.fishingWaterPos.getZ()});
        }
        NbtList eventList = new NbtList();
        this.utilityEventCounts.forEach((eventType, count) -> {
            NbtCompound eventNbt = new NbtCompound();
            eventNbt.putString("Type", eventType);
            eventNbt.putInt("Count", Math.max(0, count));
            eventList.add(eventNbt);
        });
        utilityNbt.put("Events", eventList);
        NbtList recentEventList = new NbtList();
        for (String event : this.recentUtilityEvents) {
            NbtCompound eventNbt = new NbtCompound();
            eventNbt.putString("Event", event);
            recentEventList.add(eventNbt);
        }
        utilityNbt.put("RecentEvents", recentEventList);
        NbtList retryList = new NbtList();
        this.utilityRetryCounts.forEach((key, count) -> {
            NbtCompound retryNbt = new NbtCompound();
            retryNbt.putString("Key", key);
            retryNbt.putInt("Count", Math.max(0, count));
            retryList.add(retryNbt);
        });
        utilityNbt.put("Retries", retryList);
        NbtList trackedPosList = new NbtList();
        this.utilityTrackedPositions.forEach((key, pos) -> {
            if (pos == null) {
                return;
            }
            NbtCompound posNbt = new NbtCompound();
            posNbt.putString("Key", key);
            posNbt.putIntArray("Pos", new int[] {pos.getX(), pos.getY(), pos.getZ()});
            trackedPosList.add(posNbt);
        });
        utilityNbt.put("TrackedPositions", trackedPosList);
        nbt.put(NBT_KEY_UTILITY, utilityNbt);
    }

    public void readUtilityNbt(NbtCompound nbt) {
        this.lastUtilityExecutionTick = Long.MIN_VALUE;
        this.lastTorchPlaceTick = Long.MIN_VALUE;
        this.lastDoorInteractTick = Long.MIN_VALUE;
        this.lastWaterInteractTick = Long.MIN_VALUE;
        this.lastCampfireCookTick = Long.MIN_VALUE;
        this.lastUtilityHealthCheckTick = Long.MIN_VALUE;
        this.lastUtilityEventTick = Long.MIN_VALUE;
        this.utilityEventCounts.clear();
        this.recentUtilityEvents.clear();
        this.utilityTrackedPositions.clear();
        this.utilityFailureByAction.clear();
        this.utilityRetryCounts.clear();
        this.pendingDoorClosures.clear();
        this.cachedUtilityStats = Map.of();
        this.lastUtilityEmotion = "";
        this.lastUtilityHealthStatus = "";
        this.lastUtilityExecutionStatus = "";
        this.lastDurabilityStatus = "";
        this.lastRespawnStatus = "";
        this.lastToolStatus = "";
        this.lastFishingStatus = "";
        this.lastFishingCheckTick = Long.MIN_VALUE;
        this.lastFishingCastTick = Long.MIN_VALUE;
        this.lastFishingRecastTick = Long.MIN_VALUE;
        this.fishingCastCount = 0;
        this.fishingCatchCount = 0;
        this.fishingWaterPos = null;
        if (nbt == null || !nbt.contains(NBT_KEY_UTILITY, NbtElement.COMPOUND_TYPE)) {
            return;
        }
        NbtCompound utilityNbt = nbt.getCompound(NBT_KEY_UTILITY);
        this.lastUtilityExecutionTick = utilityNbt.getLong("LastExecutionTick");
        this.lastTorchPlaceTick = utilityNbt.getLong("LastTorchTick");
        this.lastDoorInteractTick = utilityNbt.getLong("LastDoorTick");
        this.lastWaterInteractTick = utilityNbt.getLong("LastWaterTick");
        this.lastCampfireCookTick = utilityNbt.getLong("LastCampfireTick");
        this.lastUtilityHealthCheckTick = utilityNbt.getLong("LastHealthTick");
        this.lastUtilityEventTick = utilityNbt.getLong("LastEventTick");
        this.lastUtilityEmotion = utilityNbt.getString("LastEmotion");
        this.lastUtilityHealthStatus = utilityNbt.getString("LastHealth");
        this.lastUtilityExecutionStatus = utilityNbt.getString("LastExecution");
        this.lastDurabilityStatus = utilityNbt.getString("LastDurability");
        this.lastRespawnStatus = utilityNbt.getString("LastRespawn");
        this.lastToolStatus = utilityNbt.getString("LastTool");
        this.lastFishingStatus = utilityNbt.getString("LastFishing");
        this.lastFishingCheckTick = utilityNbt.getLong("LastFishingCheckTick");
        this.lastFishingCastTick = utilityNbt.getLong("LastFishingCastTick");
        this.lastFishingRecastTick = utilityNbt.getLong("LastFishingRecastTick");
        this.fishingCastCount = Math.max(0, utilityNbt.getInt("FishingCasts"));
        this.fishingCatchCount = Math.max(0, utilityNbt.getInt("FishingCatches"));
        int[] fishingPos = utilityNbt.getIntArray("FishingWaterPos");
        if (fishingPos.length == 3) {
            this.fishingWaterPos = new BlockPos(fishingPos[0], fishingPos[1], fishingPos[2]);
        }
        NbtList eventList = utilityNbt.getList("Events", NbtElement.COMPOUND_TYPE);
        for (int index = 0; index < eventList.size(); index++) {
            NbtCompound eventNbt = eventList.getCompound(index);
            this.utilityEventCounts.put(eventNbt.getString("Type"), Math.max(0, eventNbt.getInt("Count")));
        }
        NbtList recentEventList = utilityNbt.getList("RecentEvents", NbtElement.COMPOUND_TYPE);
        for (int index = 0; index < recentEventList.size(); index++) {
            String event = recentEventList.getCompound(index).getString("Event");
            if (!event.isBlank()) {
                this.recentUtilityEvents.addLast(event);
            }
        }
        NbtList retryList = utilityNbt.getList("Retries", NbtElement.COMPOUND_TYPE);
        for (int index = 0; index < retryList.size(); index++) {
            NbtCompound retryNbt = retryList.getCompound(index);
            this.utilityRetryCounts.put(retryNbt.getString("Key"), Math.max(0, retryNbt.getInt("Count")));
        }
        NbtList trackedPosList = utilityNbt.getList("TrackedPositions", NbtElement.COMPOUND_TYPE);
        for (int index = 0; index < trackedPosList.size(); index++) {
            NbtCompound posNbt = trackedPosList.getCompound(index);
            int[] pos = posNbt.getIntArray("Pos");
            if (pos.length == 3) {
                this.utilityTrackedPositions.put(posNbt.getString("Key"), new BlockPos(pos[0], pos[1], pos[2]));
            }
        }
    }

    public Map<String, Object> getUtilityStats() {
        return getUtilityStats(this.lastUtilityExecutionTick == Long.MIN_VALUE ? 0L : this.lastUtilityExecutionTick);
    }

    public Map<String, Object> getUtilityStats(long currentTick) {
        long resolvedTick = Math.max(0L, currentTick);
        if (!this.cachedUtilityStats.isEmpty() && resolvedTick - this.lastUtilityStatsTick < UTILITY_STATS_INTERVAL) {
            return this.cachedUtilityStats;
        }
        this.lastUtilityStatsTick = resolvedTick;
        Map<String, Object> stats = new LinkedHashMap<>();
        int totalEvents = this.utilityEventCounts.values().stream().mapToInt(Integer::intValue).sum();
        int totalUsage = this.usageCounts.values().stream().mapToInt(Integer::intValue).sum();
        String mostUsed = mostUsedUtility(this.usageCounts);
        stats.put("total_events", totalEvents);
        stats.put("total_usage", totalUsage);
        stats.put("most_used", mostUsed);
        stats.put("last_execution", this.lastUtilityExecutionStatus);
        stats.put("last_event_tick", this.lastUtilityEventTick);
        stats.put("last_emotion", this.lastUtilityEmotion);
        stats.put("last_health", this.lastUtilityHealthStatus);
        stats.put("last_durability", this.lastDurabilityStatus);
        stats.put("last_respawn", this.lastRespawnStatus);
        stats.put("last_tool", this.lastToolStatus);
        stats.put("last_fishing", this.lastFishingStatus);
        stats.put("fishing_casts", this.fishingCastCount);
        stats.put("fishing_catches", this.fishingCatchCount);
        stats.put("tracked_positions", new LinkedHashMap<>(this.utilityTrackedPositions));
        stats.put("event_counts", new LinkedHashMap<>(this.utilityEventCounts));
        stats.put("failure_counts", new LinkedHashMap<>(this.utilityFailureByAction));
        stats.put("retry_counts", new LinkedHashMap<>(this.utilityRetryCounts));
        this.cachedUtilityStats = Map.copyOf(stats);
        return this.cachedUtilityStats;
    }

    public Map<String, String> getUtilityContextForDialogue() {
        return getUtilityContextForDialogue(this.lastUtilityExecutionTick == Long.MIN_VALUE ? 0L : this.lastUtilityExecutionTick);
    }

    public Map<String, String> getUtilityContextForDialogue(long currentTick) {
        Map<String, Object> stats = getUtilityStats(currentTick);
        Map<String, String> context = new LinkedHashMap<>();
        context.put("utility_status", firstNonBlank(this.lastUtilityExecutionStatus, this.lastUtilityReport, "utility:idle"));
        context.put("utility_emotion", firstNonBlank(this.lastUtilityEmotion, "utility:emotion=calm"));
        context.put("utility_health", firstNonBlank(this.lastUtilityHealthStatus, "utility:health=ok"));
        context.put("torch_stock", String.valueOf(this.inventoryController.countMatchingTarget("torch")));
        context.put("last_torch", formatPos(this.utilityTrackedPositions.get("last_torch")));
        context.put("last_light_anchor", formatPos(this.utilityTrackedPositions.get("last_light_anchor")));
        context.put("most_used_utility", String.valueOf(stats.getOrDefault("most_used", "")));
        context.put("queued_actions", String.valueOf(this.actionQueue.size()));
        context.put("recent_utility_event", this.recentUtilityEvents.peekLast() == null ? "" : this.recentUtilityEvents.peekLast());
        context.put("durability_status", this.lastDurabilityStatus);
        context.put("respawn_status", this.lastRespawnStatus);
        context.put("tool_status", this.lastToolStatus);
        context.put("fishing_status", this.lastFishingStatus);
        this.latestSystemReports.put("utility_context", context.get("utility_status"));
        return Map.copyOf(context);
    }

    private String performUtilityHealthCheck(CompanionEntity companion, long currentTick) {
        if (currentTick > 0L
            && this.lastUtilityHealthCheckTick != Long.MIN_VALUE
            && currentTick - this.lastUtilityHealthCheckTick < UTILITY_HEALTH_CHECK_INTERVAL) {
            return this.lastUtilityHealthStatus;
        }
        this.lastUtilityHealthCheckTick = Math.max(0L, currentTick);
        boolean torchValid = this.utilityTrackedPositions.get("last_torch") == null
            || companionBlockMatchesAny(
                companion,
                this.utilityTrackedPositions.get("last_torch"),
                Blocks.TORCH,
                Blocks.WALL_TORCH,
                Blocks.SOUL_TORCH,
                Blocks.SOUL_WALL_TORCH
            );
        boolean campfireValid = this.utilityTrackedPositions.get("campfire") == null
            || companionBlockMatchesEither(companion, this.utilityTrackedPositions.get("campfire"), Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE);
        boolean waterValid = this.utilityTrackedPositions.get("last_water_place") == null
            || companionBlockMatches(companion, this.utilityTrackedPositions.get("last_water_place"), Blocks.WATER);
        boolean fishingValid = this.utilityTrackedPositions.get("fishing_water") == null
            || companionBlockMatches(companion, this.utilityTrackedPositions.get("fishing_water"), Blocks.WATER);
        boolean healthy = torchValid && campfireValid && waterValid && fishingValid && this.utilityFailureCount < MAX_CONTROLLER_ERRORS;
        this.lastUtilityHealthStatus = "utility:health:torch=" + torchValid
            + ":campfire=" + campfireValid
            + ":water=" + waterValid
            + ":fishing=" + fishingValid
            + ":errors=" + Math.max(0, this.utilityFailureCount)
            + ":safe=" + healthy;
        this.latestSystemReports.put("utility_health", this.lastUtilityHealthStatus);
        return this.lastUtilityHealthStatus;
    }

    private String updateUtilityEmotion(CompanionEntity companion, String eventType, boolean success, String detail, long currentTick) {
        String safeEvent = normalizeItem(eventType);
        String safeDetail = normalizeItem(detail);
        EmotionState emotionState = success ? EmotionState.CALM : EmotionState.ALERT;
        String emotionCode = "utility:emotion=calm";
        if (containsStatusToken(safeEvent, "cook_campfire", "place_torch") && success) {
            emotionState = EmotionState.HAPPY;
            emotionCode = "utility:emotion=happy";
        } else if (containsStatusToken(safeEvent, "fish") && success && containsStatusToken(safeDetail, "treasure=true")) {
            emotionState = EmotionState.EXCITED;
            emotionCode = "utility:emotion=excited";
        } else if (containsStatusToken(safeEvent, "fish") && success) {
            emotionState = EmotionState.HAPPY;
            emotionCode = "utility:emotion=happy";
        } else if (containsStatusToken(safeEvent, "enchant", "play_jukebox") && success) {
            emotionState = EmotionState.EXCITED;
            emotionCode = "utility:emotion=excited";
        } else if (containsStatusToken(safeEvent, "place_water", "collect_water", "operate_door", "operate_trapdoor", "operate_fence_gate", "operate_lever", "operate_button")) {
            emotionState = success ? EmotionState.ALERT : EmotionState.SAD;
            emotionCode = success ? "utility:emotion=focused" : "utility:emotion=sad";
        } else if (!success || containsStatusToken(safeDetail, "failed", "missing", "no_target", "not")) {
            emotionState = EmotionState.SAD;
            emotionCode = "utility:emotion=sad";
        }
        if (companion != null && companion.getWorld() != null) {
            companion.getEmotionController().requestTransition(emotionState, "utility_runtime", currentTick);
        }
        this.lastUtilityEmotion = emotionCode;
        this.latestSystemReports.put("utility_emotion", emotionCode);
        return emotionCode;
    }

    private boolean companionBlockMatches(CompanionEntity companion, BlockPos pos, net.minecraft.block.Block expected) {
        return companion != null
            && companion.getWorld() != null
            && pos != null
            && expected != null
            && companion.getWorld().getBlockState(pos).isOf(expected);
    }

    private boolean companionBlockMatchesEither(CompanionEntity companion, BlockPos pos, net.minecraft.block.Block left, net.minecraft.block.Block right) {
        if (pos == null) {
            return false;
        }
        if (left == null && right == null) {
            return false;
        }
        if (companion == null || companion.getWorld() == null) {
            return false;
        }
        BlockState state = companion.getWorld().getBlockState(pos);
        return (left != null && state.isOf(left)) || (right != null && state.isOf(right));
    }

    private boolean companionBlockMatchesAny(CompanionEntity companion, BlockPos pos, net.minecraft.block.Block... expected) {
        if (pos == null || expected == null || expected.length == 0 || companion == null || companion.getWorld() == null) {
            return false;
        }
        BlockState state = companion.getWorld().getBlockState(pos);
        for (net.minecraft.block.Block block : expected) {
            if (block != null && state.isOf(block)) {
                return true;
            }
        }
        return false;
    }

    private String survivalRoutine(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        String phase = this.utilityDailyRoutine.phase(companion.getWorld().getTime());
        String context = firstNonBlank(this.lastUtilityReport, this.lastSurvivalPriority, phase);
        String phaseStatus = switch (phase) {
            case "wake", "breakfast", "work" -> firstNonBlank(
                checkExplorationKit(companion, currentTick),
                manageConsumableStock(companion, currentTick),
                maintainHealingPotionStock(companion, currentTick)
            );
            case "supper", "prepare_sleep", "sleep" -> firstNonBlank(
                nightWatch(companion, currentTick),
                nightRoutine(companion, currentTick),
                maintainHealingPotionStock(companion, currentTick)
            );
            default -> "";
        };
        String routineStatus = firstNonBlank(
            phaseStatus,
            Math.floorMod(currentTick, SURVIVAL_ROUTINE_INTERVAL) == 0L
                ? this.utilityDailyRoutine.emitCode(phase, companion.getWorld().getTime(), context, this.utilityFailureCount)
                : ""
        );
        this.lastSurvivalRoutineTick = currentTick;
        this.lastSurvivalRoutineStatus = routineStatus.isBlank()
            ? "survival:routine:phase=" + phase + ":priority=" + Math.round(SURVIVAL_ROUTINE_PRIORITY * 100.0D)
            : routineStatus;
        return phaseStatus.isBlank() ? "" : routineStatus;
    }

    private void logSurvivalDebug(String phase, String detail) {
        AiCompanionMod.LOGGER.debug("Survival debug phase={} detail={}", normalizeItem(phase), detail == null ? "" : detail);
    }

    private String performSurvivalHealthCheck(CompanionEntity companion, long currentTick) {
        if (companion == null) {
            return "";
        }
        if (this.lastSurvivalHealthCheckTick != Long.MIN_VALUE && currentTick - this.lastSurvivalHealthCheckTick < SURVIVAL_HEALTH_CHECK_INTERVAL) {
            return "";
        }
        this.lastSurvivalHealthCheckTick = currentTick;
        int removedEvents = this.utilitySurvivalEventBus.clearOld(168000L, currentTick);
        this.survivalHungerEstimate = Math.max(0, Math.min(20, this.survivalHungerEstimate));
        this.survivalEventCounts.entrySet().removeIf(entry -> entry.getKey() == null || entry.getKey().isBlank() || entry.getValue() == null || entry.getValue() <= 0);
        this.survivalLearnedBias.replaceAll((key, value) -> Math.max(-1.0D, Math.min(1.0D, value == null ? 0.0D : value)));
        boolean emergencyStockLow = this.inventoryController.countMatchingTarget("water_bucket") < BUCKET_MIN
            || this.inventoryController.countMatchingTarget("healing_potion") + this.inventoryController.countMatchingTarget("potion") < 1
            || survivalFoodInventory().values().stream().mapToInt(Integer::intValue).sum() < FOOD_CRITICAL;
        String status = emergencyStockLow
            ? "survival:health:state=degraded:events=" + this.survivalEventCounts.size() + ":trimmed=" + removedEvents
            : "survival:health:state=ok:events=" + this.survivalEventCounts.size() + ":trimmed=" + removedEvents;
        if (removedEvents > 0) {
            status = "survival:health:state=repaired:events=" + this.survivalEventCounts.size() + ":trimmed=" + removedEvents;
        }
        this.lastSurvivalHealthStatus = status;
        this.latestSystemReports.put("survival_health", status);
        logSurvivalDebug("health_check", status);
        return removedEvents > 0 || emergencyStockLow ? status : "";
    }

    private Vec3d survivalForwardVector(CompanionEntity companion) {
        if (companion == null) {
            return Vec3d.ZERO;
        }
        Vec3d velocity = companion.getVelocity();
        if (velocity.horizontalLengthSquared() >= 0.0001D) {
            return new Vec3d(velocity.x, 0.0D, velocity.z).normalize();
        }
        if (this.originPosition != null && !this.originPosition.equals(companion.getBlockPos())) {
            Vec3d towardOrigin = new Vec3d(
                this.originPosition.getX() - companion.getX(),
                0.0D,
                this.originPosition.getZ() - companion.getZ()
            );
            if (towardOrigin.lengthSquared() >= 0.0001D) {
                return towardOrigin.normalize();
            }
        }
        return Vec3d.ZERO;
    }

    private int cliffDropHeight(CompanionEntity companion, BlockPos scanPos) {
        if (companion == null || companion.getWorld() == null || scanPos == null) {
            return 0;
        }
        int drop = 0;
        for (int offset = 0; offset <= (int) Math.ceil(CLIFF_HEIGHT) + 1; offset++) {
            BlockPos supportPos = scanPos.down(offset);
            if (!companion.getWorld().getBlockState(supportPos).isAir()) {
                return drop;
            }
            drop++;
        }
        return drop;
    }

    private int armorDurabilityFloor(CompanionEntity companion) {
        if (companion == null) {
            return 100;
        }
        return armorDurabilitySnapshot(companion).values().stream().mapToInt(Integer::intValue).min().orElse(100);
    }

    private int inferredSurvivalDeathPressure() {
        int criticalEscapes = this.survivalEventCounts.getOrDefault("void_escape", 0)
            + this.survivalEventCounts.getOrDefault("emergency_potion", 0)
            + this.survivalEventCounts.getOrDefault("totem_equip", 0)
            + this.survivalEventCounts.getOrDefault("cliff_detected", 0)
            + this.survivalEventCounts.getOrDefault("freeze_escape", 0);
        int pressureFromEscapes = criticalEscapes / 3;
        return Math.max(this.survivalFailureCount, pressureFromEscapes);
    }

    private BlockPos firstNonNull(BlockPos first, BlockPos second, BlockPos third) {
        if (first != null) {
            return first;
        }
        if (second != null) {
            return second;
        }
        return third;
    }

    private BlockPos firstNonNull(BlockPos first, BlockPos second, BlockPos third, BlockPos fourth) {
        BlockPos result = firstNonNull(first, second, third);
        return result != null ? result : fourth;
    }

    private int closeNearbyOpenShelterDoors(CompanionEntity companion, BlockPos anchorPos) {
        if (companion == null || companion.getWorld() == null || anchorPos == null) {
            return 0;
        }
        int closedDoors = 0;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    BlockPos cursor = anchorPos.add(dx, dy, dz);
                    BlockState state = companion.getWorld().getBlockState(cursor);
                    if (state.contains(Properties.OPEN) && Boolean.TRUE.equals(state.get(Properties.OPEN))) {
                        companion.getWorld().setBlockState(cursor, state.with(Properties.OPEN, false));
                        closedDoors++;
                    }
                }
            }
        }
        return closedDoors;
    }

    private String ensureNightLighting(CompanionEntity companion, BlockPos anchorPos, long currentTick) {
        if (companion == null || companion.getWorld() == null || anchorPos == null) {
            return "";
        }
        if (companion.getWorld().getLightLevel(anchorPos) >= DEFAULT_LIGHT_RADIUS || this.inventoryController.countMatchingTarget("torch") <= 0) {
            return "";
        }
        AutoTorchPlacer.TorchPlacement placement = resolveTorchPlacement(companion, anchorPos);
        if (placement == null || !consumeInventoryItem("torch", 1)) {
            return "";
        }
        companion.getWorld().setBlockState(placement.pos(), placement.state());
        companion.swingHand(Hand.MAIN_HAND);
        this.utilityTrackedPositions.put("last_torch", placement.pos().toImmutable());
        this.utilityTrackedPositions.put("last_light_anchor", anchorPos.toImmutable());
        incrementSurvivalConsumableUse("torch", 1);
        String status = "survival:night_light:placed=1:mode=" + placement.mode() + ":pos=" + formatPos(placement.pos());
        recordSurvivalEvent(companion, "night_light", status, currentTick, placement.pos());
        return status;
    }

    private BlockPos findTorchPlacementPos(CompanionEntity companion, BlockPos anchorPos) {
        AutoTorchPlacer.TorchPlacement placement = resolveTorchPlacement(companion, anchorPos);
        return placement == null ? null : placement.pos();
    }

    private BlockPos findEmergencyForageBlock(CompanionEntity companion) {
        return findNearbySpecificBlock(
            companion,
            Blocks.SHORT_GRASS,
            Blocks.TALL_GRASS,
            Blocks.OAK_LEAVES,
            Blocks.BIRCH_LEAVES,
            Blocks.SPRUCE_LEAVES
        );
    }

    private void incrementSurvivalConsumableUse(String itemId, int amount) {
        String safeItem = normalizeItem(itemId == null || itemId.isBlank() ? "consumable" : itemId);
        this.survivalConsumableUses.merge(safeItem, Math.max(0, amount), Integer::sum);
    }

    private boolean isSuccessfulSurvivalEvent(String eventType) {
        return !containsStatusToken(eventType, "failure", "failed", "death", "danger_detected");
    }

    private boolean containsStatusToken(String value, String... tokens) {
        if (value == null || value.isBlank() || tokens == null || tokens.length == 0) {
            return false;
        }
        for (String token : tokens) {
            if (token != null && !token.isBlank() && value.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private String extractStatusValue(String status, String key, String fallback) {
        if (status == null || status.isBlank() || key == null || key.isBlank()) {
            return fallback;
        }
        String marker = ":" + key + "=";
        int markerIndex = status.indexOf(marker);
        if (markerIndex < 0 && status.startsWith(key + "=")) {
            markerIndex = -1;
            marker = key + "=";
        }
        if (markerIndex < 0 && !status.startsWith(key + "=")) {
            return fallback;
        }
        int start = status.startsWith(key + "=") ? key.length() + 1 : markerIndex + marker.length();
        int end = status.indexOf(":", start);
        return end < 0 ? status.substring(start) : status.substring(start, end);
    }

    private void tickOrganizeInventory(CompanionEntity companion) {
        java.util.Map<String, Integer> inventorySnapshot = utilityInventorySnapshot();
        java.util.Map<String, Integer> plan = this.utilityChestOrganizer.organizeInventory(inventorySnapshot);
        int itemsMoved = plan.values().stream().mapToInt(Integer::intValue).sum();
        String organizeContext = firstNonBlank(this.lastUtilityReport, companion.getBehaviorSettings().getLastWorkCycleSummary(), "organize_inventory");
        String summary = firstNonBlank(
            executeChestStorage(companion, organizeContext),
            useComposter(companion, organizeContext),
            this.utilityChestOrganizer.emitCode(plan.size(), itemsMoved, organizeContext, this.utilityFailureCount),
            utilityAutomationStatus(companion, "organize_inventory", companion.getBlockPos(), null)
        );
        if (isUtilityStationBlockedStatus(summary)) {
            fail(companion, summary, "utility:failed:organize-station", findNearbyStoragePos(companion));
            return;
        }
        if (isUtilityStationPendingStatus(summary)) {
            continueUtilityAction(companion, "organize_inventory", summary, findNearbyStoragePos(companion));
            return;
        }
        completeUtilityAction(companion, "organize_inventory", summary, companion.getBlockPos());
    }

    private void tickEnchant(CompanionEntity companion) {
        String target = companion.getBehaviorSettings().getRequestedUtilityTarget();
        String itemId = target == null || target.isBlank() ? "book" : target;
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        int availableXp = Math.max(owner == null ? 0 : owner.experienceLevel, this.inventoryController.countMatchingTarget("experience_bottle"));
        int level = Math.max(1, Math.min(30, availableXp));
        String enchantment = this.utilityEnchantController.getBestEnchant(itemId, level);
        String enchantContext = firstNonBlank(this.lastUtilityReport, companion.getBehaviorSettings().getLastWorkCycleSummary(), "enchant");
        String summary = this.inventoryController.countMatchingTarget("lapis_lazuli") <= 0 && this.tradeTaskController != null
            ? this.tradeTaskController.requestCommodity("enchanted_book", 1, "utility")
            : availableXp <= 0 ? "utility:enchant:no_xp"
            : firstNonBlank(
                executeEnchantAtTable(companion, itemId, enchantment, level, enchantContext),
                this.utilityEnchantController.emitCode(itemId, enchantment, level, enchantContext, this.utilityFailureCount),
                utilityAutomationStatus(companion, "enchant", companion.getBlockPos(), null)
            );
        if (isUtilityStationBlockedStatus(summary)) {
            fail(companion, summary, "utility:failed:enchant-station", findNearbySpecificBlock(companion, Blocks.ENCHANTING_TABLE));
            return;
        }
        if (isUtilityStationPendingStatus(summary)) {
            continueUtilityAction(companion, "enchant", summary, findNearbySpecificBlock(companion, Blocks.ENCHANTING_TABLE));
            return;
        }
        completeUtilityAction(companion, "enchant", summary, companion.getBlockPos());
    }

    private void tickBrew(CompanionEntity companion) {
        String potion = companion.getBehaviorSettings().getRequestedUtilityTarget();
        String potionId = potion == null || potion.isBlank() ? "healing" : potion;
        java.util.Map<String, Integer> ingredients = utilityInventorySnapshot();
        UtilityBrewingController.BrewingRecipe recipe = this.utilityBrewingController.getRecipe(potionId);
        int bottles = this.inventoryController.countMatchingTarget("glass_bottle") + this.inventoryController.countMatchingTarget("potion");
        int batch = this.utilityBrewingController.batchSize(ingredients, potionId, bottles);
        String brewingContext = firstNonBlank(this.lastUtilityReport, companion.getBehaviorSettings().getLastWorkCycleSummary(), "brew_potion");
        String summary = batch > 0
            ? firstNonBlank(
                executeBrewingAtStand(companion, potionId, batch, brewingContext),
                this.utilityBrewingController.emitCode(potionId, batch, brewingContext, this.utilityFailureCount)
            )
            : this.utilityBrewingController.emitRecipeCode(recipe);
        if (isUtilityStationBlockedStatus(summary)) {
            fail(companion, summary, "utility:failed:brew-station", findNearbySpecificBlock(companion, Blocks.BREWING_STAND));
            return;
        }
        if (isUtilityStationPendingStatus(summary)) {
            continueUtilityAction(companion, "brew_potion", summary, findNearbySpecificBlock(companion, Blocks.BREWING_STAND));
            return;
        }
        completeUtilityAction(companion, "brew_potion", summary, companion.getBlockPos());
    }

    private void tickSmelt(CompanionEntity companion) {
        int fuel = this.inventoryController.countMatchingTarget("coal") + this.inventoryController.countMatchingTarget("charcoal");
        String smeltTarget = selectPrimarySmeltTarget();
        int targetCount = this.inventoryController.countMatchingTarget(smeltTarget);
        java.util.Map<BlockPos, java.util.List<String>> assignment = this.utilityFurnaceManager.balanceLoad(
            java.util.List.of(companion.getBlockPos()),
            java.util.List.of("iron_ore", "raw_beef", "sand")
        );
        String summary = fuel > 0
            ? firstNonBlank(
                executeSmeltAtStation(companion, smeltTarget, firstNonBlank(this.lastUtilityReport, "smelt_items")),
                targetCount > 0 ? this.utilityFurnaceSelector.select(smeltTarget, targetCount) : "",
                this.utilityFurnaceManager.emitBalanceCode(assignment),
                this.utilityFurnaceManager.fuelAddedCode("coal", fuel)
            )
            : fuelLowStatusCode(fuel);
        if (isUtilityStationBlockedStatus(summary)) {
            fail(companion, summary, "utility:failed:smelt-station", findNearbyFurnace(companion));
            return;
        }
        if (isUtilityStationPendingStatus(summary)) {
            continueUtilityAction(companion, "smelt_items", summary, findNearbyFurnace(companion));
            return;
        }
        completeUtilityAction(companion, "smelt_items", summary, companion.getBlockPos());
    }

    private void tickRepair(CompanionEntity companion) {
        String target = companion.getBehaviorSettings().getRequestedUtilityTarget();
        String itemId = target == null || target.isBlank() ? "iron_pickaxe" : target;
        ItemStack syntheticTool = new ItemStack(net.minecraft.item.Items.IRON_PICKAXE);
        syntheticTool.setDamage((int) Math.round(syntheticTool.getMaxDamage() * 0.85D));
        String repairContext = firstNonBlank(this.lastUtilityReport, companion.getBehaviorSettings().getLastWorkCycleSummary(), "repair_gear");
        String summary = firstNonBlank(
            executeAnvilRepair(companion, itemId, repairContext),
            useGrindstone(companion, itemId, repairContext),
            useSmithingTable(companion, itemId, repairContext),
            useStonecutter(companion, itemId, repairContext),
            this.utilityRepairAdvisor.emitCode(itemId, this.utilityRepairAdvisor.shouldRepair(syntheticTool), repairContext, this.utilityFailureCount)
        );
        BlockPos repairPos = firstNonNull(
            findNearbySpecificBlock(companion, Blocks.ANVIL, Blocks.CHIPPED_ANVIL, Blocks.DAMAGED_ANVIL),
            findNearbySpecificBlock(companion, Blocks.GRINDSTONE),
            findNearbySpecificBlock(companion, Blocks.SMITHING_TABLE),
            findNearbySpecificBlock(companion, Blocks.STONECUTTER)
        );
        if (isUtilityStationBlockedStatus(summary)) {
            fail(companion, summary, "utility:failed:repair-station", repairPos);
            return;
        }
        if (isUtilityStationPendingStatus(summary)) {
            continueUtilityAction(companion, "repair_gear", summary, repairPos);
            return;
        }
        completeUtilityAction(companion, "repair_gear", summary, companion.getBlockPos());
    }

    private void tickDisenchant(CompanionEntity companion) {
        String target = companion.getBehaviorSettings().getRequestedUtilityTarget();
        String itemId = target == null || target.isBlank() ? "enchanted_book" : target;
        String summary = firstNonBlank(
            useGrindstone(companion, itemId, firstNonBlank(this.lastUtilityReport, "disenchant")),
            "utility:grindstone:not_found"
        );
        BlockPos grindstonePos = findNearbySpecificBlock(companion, Blocks.GRINDSTONE);
        if (isUtilityStationBlockedStatus(summary)) {
            fail(companion, summary, "utility:failed:grindstone-station", grindstonePos);
            return;
        }
        if (grindstonePos == null) {
            fail(companion, summary, "utility:failed:no-grindstone");
            return;
        }
        if (isUtilityStationPendingStatus(summary)) {
            continueUtilityAction(companion, "disenchant_item", summary, grindstonePos);
            return;
        }
        completeUtilityAction(companion, "disenchant_item", summary, grindstonePos);
    }

    private void tickStonecutter(CompanionEntity companion) {
        String target = companion.getBehaviorSettings().getRequestedUtilityTarget();
        String itemId = target == null || target.isBlank() ? "stone_bricks" : target;
        String summary = firstNonBlank(
            useStonecutter(companion, itemId, firstNonBlank(this.lastUtilityReport, "stonecutter")),
            "utility:stonecutter:not_found"
        );
        BlockPos stonecutterPos = findNearbySpecificBlock(companion, Blocks.STONECUTTER);
        if (isUtilityStationBlockedStatus(summary)) {
            fail(companion, summary, "utility:failed:stonecutter-station", stonecutterPos);
            return;
        }
        if (stonecutterPos == null) {
            fail(companion, summary, "utility:failed:no-stonecutter");
            return;
        }
        if (isUtilityStationPendingStatus(summary)) {
            continueUtilityAction(companion, "use_stonecutter", summary, stonecutterPos);
            return;
        }
        completeUtilityAction(companion, "use_stonecutter", summary, stonecutterPos);
    }

    private void tickUseGrindstoneStation(CompanionEntity companion) {
        String target = companion.getBehaviorSettings().getRequestedUtilityTarget();
        String itemId = target == null || target.isBlank() ? "enchanted_book" : target;
        String summary = firstNonBlank(
            useGrindstone(companion, itemId, firstNonBlank(this.lastUtilityReport, "use_grindstone")),
            "utility:grindstone:not_found"
        );
        BlockPos grindstonePos = findNearbySpecificBlock(companion, Blocks.GRINDSTONE);
        if (isUtilityStationBlockedStatus(summary)) {
            fail(companion, summary, "utility:failed:grindstone-station", grindstonePos);
            return;
        }
        if (grindstonePos == null) {
            fail(companion, summary, "utility:failed:no-grindstone");
            return;
        }
        if (isUtilityStationPendingStatus(summary)) {
            continueUtilityAction(companion, "use_grindstone", summary, grindstonePos);
            return;
        }
        completeUtilityAction(companion, "use_grindstone", summary, grindstonePos);
    }

    private void tickUseSmithingTableStation(CompanionEntity companion) {
        String target = firstNonBlank(companion.getBehaviorSettings().getRequestedUtilityTarget(), preferredSmithingTarget());
        String summary = firstNonBlank(
            useSmithingTable(companion, target, firstNonBlank(this.lastUtilityReport, "use_smithing_table")),
            "utility:smithing:not_found"
        );
        BlockPos smithingPos = findNearbySpecificBlock(companion, Blocks.SMITHING_TABLE);
        if (isUtilityStationBlockedStatus(summary)) {
            fail(companion, summary, "utility:failed:smithing-station", smithingPos);
            return;
        }
        if (smithingPos == null) {
            fail(companion, summary, "utility:failed:no-smithing-table");
            return;
        }
        if (isUtilityStationPendingStatus(summary)) {
            continueUtilityAction(companion, "use_smithing_table", summary, smithingPos);
            return;
        }
        completeUtilityAction(companion, "use_smithing_table", summary, smithingPos);
    }

    private void tickUseLoom(CompanionEntity companion) {
        BlockPos loomPos = findNearbySpecificBlock(companion, Blocks.LOOM);
        String summary = firstNonBlank(
            useLoom(companion, firstNonBlank(companion.getBehaviorSettings().getRequestedUtilityTarget(), "banner"), firstNonBlank(this.lastUtilityReport, "use_loom")),
            "utility:loom:not_found"
        );
        if (isUtilityStationBlockedStatus(summary)) {
            fail(companion, summary, "utility:failed:loom-station", loomPos);
            return;
        }
        if (loomPos == null) {
            fail(companion, summary, "utility:failed:no-loom");
            return;
        }
        if (isUtilityStationPendingStatus(summary)) {
            continueUtilityAction(companion, "use_loom", summary, loomPos);
            return;
        }
        completeUtilityAction(companion, "use_loom", summary, loomPos);
    }

    private void tickUseCartographyTable(CompanionEntity companion) {
        BlockPos cartographyPos = findNearbySpecificBlock(companion, Blocks.CARTOGRAPHY_TABLE);
        String summary = firstNonBlank(
            useCartographyTable(companion, firstNonBlank(companion.getBehaviorSettings().getRequestedUtilityTarget(), "map"), firstNonBlank(this.lastUtilityReport, "use_cartography_table")),
            "utility:cartography:not_found"
        );
        if (isUtilityStationBlockedStatus(summary)) {
            fail(companion, summary, "utility:failed:cartography-station", cartographyPos);
            return;
        }
        if (cartographyPos == null) {
            fail(companion, summary, "utility:failed:no-cartography-table");
            return;
        }
        if (isUtilityStationPendingStatus(summary)) {
            continueUtilityAction(companion, "use_cartography_table", summary, cartographyPos);
            return;
        }
        completeUtilityAction(companion, "use_cartography_table", summary, cartographyPos);
    }

    private void tickChestInteraction(CompanionEntity companion, String action) {
        tickContainerInteraction(companion, action, findNearbySpecificBlock(companion, Blocks.CHEST), "chest");
    }

    private void tickBarrelInteraction(CompanionEntity companion, String action) {
        tickContainerInteraction(companion, action, findNearbySpecificBlock(companion, Blocks.BARREL), "barrel");
    }

    private void tickHopperInteraction(CompanionEntity companion, String action) {
        tickContainerInteraction(companion, action, findNearbySpecificBlock(companion, Blocks.HOPPER), "hopper");
    }

    private void tickDispenserInteraction(CompanionEntity companion) {
        tickContainerInteraction(companion, "use_dispenser", findNearbySpecificBlock(companion, Blocks.DISPENSER), "dispenser");
    }

    private void tickDropperInteraction(CompanionEntity companion) {
        tickContainerInteraction(companion, "use_dropper", findNearbySpecificBlock(companion, Blocks.DROPPER), "dropper");
    }

    private void tickLecternInteraction(CompanionEntity companion) {
        BlockPos lecternPos = findNearbySpecificBlock(companion, Blocks.LECTERN);
        String summary = firstNonBlank(
            useLectern(companion, firstNonBlank(companion.getBehaviorSettings().getRequestedUtilityTarget(), "book"), firstNonBlank(this.lastUtilityReport, "use_lectern")),
            "utility:lectern:not_found"
        );
        if (isUtilityStationBlockedStatus(summary)) {
            fail(companion, summary, "utility:failed:lectern-station", lecternPos);
            return;
        }
        if (lecternPos == null) {
            fail(companion, summary, "utility:failed:no-lectern");
            return;
        }
        if (isUtilityStationPendingStatus(summary)) {
            continueUtilityAction(companion, "use_lectern", summary, lecternPos);
            return;
        }
        completeUtilityAction(companion, "use_lectern", summary, lecternPos);
    }

    private void tickEnderChestInteraction(CompanionEntity companion) {
        BlockPos enderChestPos = findNearbySpecificBlock(companion, Blocks.ENDER_CHEST);
        String summary = firstNonBlank(
            useEnderChest(companion, companion.getBehaviorSettings().getRequestedUtilityTarget(), firstNonBlank(this.lastUtilityReport, "use_ender_chest")),
            "utility:ender_chest:not_found"
        );
        if (isUtilityStationBlockedStatus(summary)) {
            fail(companion, summary, "utility:failed:ender-chest-station", enderChestPos);
            return;
        }
        if (enderChestPos == null) {
            fail(companion, summary, "utility:failed:no-ender-chest");
            return;
        }
        if (isUtilityStationPendingStatus(summary)) {
            continueUtilityAction(companion, "use_ender_chest", summary, enderChestPos);
            return;
        }
        completeUtilityAction(companion, "use_ender_chest", summary, enderChestPos);
    }

    private void tickUseCampfire(CompanionEntity companion) {
        BlockPos campfirePos = findNearbySpecificBlock(companion, Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE);
        if (campfirePos == null) {
            fail(companion, "utility:campfire:no_target", "utility:failed:campfire-no-target");
            clear(companion);
            return;
        }
        String status = cookOnCampfire(companion, campfirePos, companion.getWorld().getTime());
        if (status.isBlank()) {
            fail(companion, "utility:campfire:not_cooked", "utility:failed:campfire-not-cooked", campfirePos);
            clear(companion);
            return;
        }
        completeUtilityAction(companion, "use_campfire", status, campfirePos);
    }

    private void tickUseSmoker(CompanionEntity companion) {
        tickSmeltAtSpecificStation(companion, "use_smoker", "smoker", findNearbySpecificBlock(companion, Blocks.SMOKER), preferredCookingTarget());
    }

    private void tickUseBlastFurnace(CompanionEntity companion) {
        tickSmeltAtSpecificStation(companion, "use_blast_furnace", "blast_furnace", findNearbySpecificBlock(companion, Blocks.BLAST_FURNACE), preferredOreSmeltTarget());
    }

    private void tickRideEntity(CompanionEntity companion) {
        if (companion.hasVehicle()) {
            steerMountedVehicle(companion);
            return;
        }
        String target = normalizeItem(firstNonBlank(companion.getBehaviorSettings().getRequestedUtilityTarget(), "horse"));
        if ("boat".equals(target)) {
            tickRideBoat(companion);
            return;
        }
        tickRideHorse(companion);
    }

    private void tickRideHorse(CompanionEntity companion) {
        if (this.inventoryController.countMatchingTarget("saddle") <= 0) {
            fail(companion, "ride:horse:no_saddle", "utility:failed:no-saddle", companion.getBlockPos());
            return;
        }
        HorseEntity horse = companion.getWorld()
            .getEntitiesByClass(HorseEntity.class, companion.getBoundingBox().expand(32.0D), entity -> entity.isAlive())
            .stream()
            .sorted(java.util.Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
        if (horse == null) {
            fail(companion, "ride:horse:not_found", "utility:failed:no-horse", companion.getBlockPos());
            return;
        }
        if (companion.squaredDistanceTo(horse) > 9.0D) {
            if (!startUtilityTravel(companion, horse.getBlockPos(), "ride_horse", 1.0D)) {
                fail(companion, "ride:horse:blocked", "utility:failed:ride-horse-blocked", horse.getBlockPos());
            }
            return;
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null && !horse.isTame()) {
            tryBondHorse(horse, owner);
        }
        companion.swingHand(Hand.MAIN_HAND);
        companion.startRiding(horse);
        if (!companion.hasVehicle()) {
            fail(companion, "ride:horse:failed", "utility:failed:ride-horse", horse.getBlockPos());
            return;
        }
        steerMountedVehicle(companion);
        completeUtilityAction(companion, "ride_entity", "ride:horse:mounted", horse.getBlockPos(), false);
    }

    private void tickRideBoat(CompanionEntity companion) {
        BoatEntity nearbyBoat = companion.getWorld()
            .getEntitiesByClass(BoatEntity.class, companion.getBoundingBox().expand(16.0D), entity -> entity.isAlive())
            .stream()
            .sorted(java.util.Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
        if (nearbyBoat != null) {
            if (companion.squaredDistanceTo(nearbyBoat) > 9.0D) {
                if (!startUtilityTravel(companion, nearbyBoat.getBlockPos(), "ride_boat", 1.0D)) {
                    fail(companion, "ride:boat:blocked", "utility:failed:ride-boat-blocked", nearbyBoat.getBlockPos());
                }
                return;
            }
            companion.swingHand(Hand.MAIN_HAND);
            companion.startRiding(nearbyBoat);
            if (companion.hasVehicle()) {
                completeUtilityAction(companion, "ride_entity", "ride:boat:mounted", nearbyBoat.getBlockPos());
                return;
            }
        }

        if (this.inventoryController.countMatchingTarget("boat") <= 0 && this.inventoryController.countMatchingTarget("oak_boat") <= 0) {
            fail(companion, "ride:boat:no_boat", "utility:failed:no-boat", companion.getBlockPos());
            return;
        }
        BlockPos waterPos = findNearbyWaterBlock(companion);
        if (waterPos == null) {
            fail(companion, "ride:boat:no_water", "utility:failed:no-water", companion.getBlockPos());
            return;
        }
        if (companion.squaredDistanceTo(waterPos.getX() + 0.5D, waterPos.getY(), waterPos.getZ() + 0.5D) > 9.0D) {
            if (!startUtilityTravel(companion, waterPos, "ride_boat", 1.0D)) {
                fail(companion, "ride:boat:blocked", "utility:failed:ride-boat-blocked", waterPos);
            }
            return;
        }
        if (!consumeInventoryItem("oak_boat", 1) && !consumeInventoryItem("boat", 1)) {
            fail(companion, "ride:boat:no_boat", "utility:failed:no-boat", waterPos);
            return;
        }
        BoatEntity boat = EntityType.OAK_BOAT.create(companion.getWorld(), SpawnReason.EVENT);
        if (boat == null) {
            fail(companion, "ride:boat:failed", "utility:failed:ride-boat", waterPos);
            return;
        }
        boat.setPosition(waterPos.getX() + 0.5D, waterPos.getY() + 1.0D, waterPos.getZ() + 0.5D);
        companion.getWorld().spawnEntity(boat);
        companion.swingHand(Hand.MAIN_HAND);
        companion.startRiding(boat);
        if (!companion.hasVehicle()) {
            fail(companion, "ride:boat:failed", "utility:failed:ride-boat", waterPos);
            return;
        }
        steerMountedVehicle(companion);
        completeUtilityAction(companion, "ride_entity", "ride:boat:mounted", waterPos, false);
    }

    private void tickDismount(CompanionEntity companion) {
        if (!companion.hasVehicle()) {
            completeUtilityAction(companion, "dismount", "ride:dismount:idle", companion.getBlockPos());
            return;
        }
        Entity vehicle = companion.getVehicle();
        companion.stopRiding();
        completeUtilityAction(companion, "dismount", "ride:dismount:done", vehicle == null ? companion.getBlockPos() : vehicle.getBlockPos());
    }

    private void tickEnterPortal(CompanionEntity companion) {
        String desired = desiredPortalDimension(companion);
        String currentDimension = companion.getWorld().getRegistryKey().getValue().getPath();
        if (desired.equals(currentDimension)) {
            String summary = portalArrivalSummary(companion, desired);
            completeUtilityAction(companion, "enter_portal", summary, companion.getBlockPos());
            return;
        }
        BlockPos portalPos = findPortalForDimension(companion, desired);
        if (portalPos == null) {
            fail(companion, desired.equals("overworld") ? "portal:return:not_found" : "portal:not_found", desired.equals("overworld") ? "utility:failed:return-portal-not-found" : "utility:failed:portal-not-found", companion.getBlockPos());
            return;
        }
        if (companion.squaredDistanceTo(portalPos.getX() + 0.5D, portalPos.getY(), portalPos.getZ() + 0.5D) > 4.0D) {
            if (!startUtilityTravel(companion, portalPos, "enter_portal", 0.95D)) {
                fail(companion, "portal:travel:blocked", "utility:failed:portal-travel-blocked", portalPos);
            }
            return;
        }
        companion.getNavigation().startMovingTo(portalPos.getX() + 0.5D, portalPos.getY(), portalPos.getZ() + 0.5D, 0.95D);
        companion.swingHand(Hand.MAIN_HAND);
        companion.getBehaviorSettings().setLastWorkCycleSummary("portal:enter:waiting:" + formatPos(portalPos));
    }

    private String desiredPortalDimension(CompanionEntity companion) {
        String requested = normalizeItem(firstNonBlank(companion.getBehaviorSettings().getRequestedUtilityTarget(), ""));
        if ("nether".equals(requested) || "the_nether".equals(requested)) {
            return "the_nether";
        }
        if ("end".equals(requested) || "the_end".equals(requested)) {
            return "the_end";
        }
        if ("overworld".equals(requested)) {
            return "overworld";
        }
        String current = companion.getWorld().getRegistryKey().getValue().getPath();
        if ("the_nether".equals(current) || "the_end".equals(current)) {
            return "overworld";
        }
        return "the_nether";
    }

    private String portalArrivalSummary(CompanionEntity companion, String desiredDimension) {
        int hostileCount = companion.getWorld().getEntitiesByClass(
            HostileEntity.class,
            companion.getBoundingBox().expand(8.0D),
            hostile -> hostile.isAlive() && companion.canSee(hostile)
        ).size();
        boolean safe = hostileCount == 0 && !companion.getWorld().getBlockState(companion.getBlockPos().down()).isAir();
        String arrival = switch (desiredDimension) {
            case "the_nether" -> "portal:nether_arrived";
            case "the_end" -> "portal:end_arrived";
            default -> "portal:overworld_arrived";
        };
        return arrival + ":safe=" + safe + ":hostiles=" + hostileCount;
    }

    private BlockPos findPortalForDimension(CompanionEntity companion, String desiredDimension) {
        String current = companion.getWorld().getRegistryKey().getValue().getPath();
        if ("the_nether".equals(desiredDimension) || "overworld".equals(desiredDimension) && "the_nether".equals(current)) {
            BlockPos portal = findNearbySpecificBlock(companion, Blocks.NETHER_PORTAL);
            if (portal != null) {
                return portal;
            }
            return companion.getMemorySystem().findPointsOfInterest("portal").stream()
                .filter(poi -> poi.label().contains("nether_portal"))
                .map(PointOfInterestMemory::position)
                .filter(pos -> pos != null && pos.isWithinDistance(companion.getBlockPos(), 96.0D))
                .findFirst()
                .map(BlockPos::toImmutable)
                .orElse(null);
        }
        if ("the_end".equals(desiredDimension) || "overworld".equals(desiredDimension) && "the_end".equals(current)) {
            BlockPos portal = firstNonNull(
                findNearbySpecificBlock(companion, Blocks.END_PORTAL),
                findNearbySpecificBlock(companion, Blocks.END_GATEWAY),
                null
            );
            if (portal != null) {
                return portal;
            }
        }
        return null;
    }

    private BlockPos findNearbyWaterBlock(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-8, -2, -8), center.add(8, 2, 8))) {
            if (!companion.getWorld().getFluidState(pos).isEmpty()) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private boolean tryBondHorse(HorseEntity horse, ServerPlayerEntity owner) {
        try {
            java.lang.reflect.Method bondWithPlayer = horse.getClass().getMethod("bondWithPlayer", net.minecraft.entity.player.PlayerEntity.class);
            bondWithPlayer.invoke(horse, owner);
            return horse.isTame();
        } catch (ReflectiveOperationException ignored) {
            return horse.isTame();
        }
    }

    private void steerMountedVehicle(CompanionEntity companion) {
        if (companion == null || !companion.hasVehicle()) {
            return;
        }
        Entity vehicle = companion.getVehicle();
        if (vehicle == null) {
            return;
        }
        Vec3d desiredDirection = mountedTravelDirection(companion);
        if (desiredDirection.lengthSquared() <= 0.0D) {
            return;
        }
        double speed = vehicle instanceof BoatEntity ? 0.42D : 0.28D;
        vehicle.setVelocity(desiredDirection.x * speed, vehicle.getVelocity().y, desiredDirection.z * speed);
        companion.getBehaviorSettings().setLastWorkCycleSummary("ride:steering:" + formatPos(vehicle.getBlockPos()));
    }

    private Vec3d mountedTravelDirection(CompanionEntity companion) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null && owner.squaredDistanceTo(companion) > 9.0D) {
            Vec3d towardOwner = owner.getPos().subtract(companion.getPos());
            if (towardOwner.horizontalLengthSquared() > 0.0D) {
                return new Vec3d(towardOwner.x, 0.0D, towardOwner.z).normalize();
            }
        }
        double yawRadians = Math.toRadians(owner != null ? owner.getYaw() : companion.getYaw());
        Vec3d facing = new Vec3d(-Math.sin(yawRadians), 0.0D, Math.cos(yawRadians));
        return facing.lengthSquared() > 0.0D ? facing.normalize() : Vec3d.ZERO;
    }

    private void tickSurvivalReview(CompanionEntity companion) {
        String summary = firstNonBlank(
            this.farmingTaskController == null ? "" : receiveFarmingSignal(this.farmingTaskController.managedFieldCount(), this.farmingTaskController.trackedCropFoodStock()),
            this.animalTaskController == null ? "" : this.animalTaskController.emitIntegrationStatus(),
            this.tradeTaskController == null ? "" : this.tradeTaskController.emitIntegrationStatus(),
            currentNightRoutineStatus(companion.getWorld().getTime()),
            utilityAutomationStatus(companion, "survival_check", companion.getBlockPos(), null),
            survivalAutomationStatus(companion, "survival_check", companion.getBlockPos())
        );
        completeUtilityAction(companion, "survival_check", summary, companion.getBlockPos());
    }

    private void completeUtilityAction(CompanionEntity companion, String action, String summary, BlockPos pos) {
        completeUtilityAction(companion, action, summary, pos, true);
    }

    private void completeUtilityAction(CompanionEntity companion, String action, String summary, BlockPos pos, boolean clearAfter) {
        String safeAction = action == null || action.isBlank() ? "utility" : action;
        String safeSummary = summary == null || summary.isBlank() ? "utility:completed" : summary;
        long currentTime = companion.getWorld().getTime();
        companion.getBehaviorSettings().setLastWorkCycleSummary(safeSummary);
        this.lastUtilityExecutionStatus = safeSummary;
        updateUtilityDialogueReply(companion, safeAction, true, safeSummary);
        recordUtilitySuccessSurface(safeAction, safeAction, safeAction, 8, safeSummary, currentTime);
        recordUtilityRuntimeResult(companion, safeAction, true, safeSummary, currentTime);
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, safeSummary, 2, currentTime, pos);
        reportUtilityOutcome(companion, safeAction, true, safeSummary);
        AiCompanionMod.LOGGER.info("Utility action completed action={} summary={}", safeAction, safeSummary);
        if (clearAfter) {
            clear(companion);
        }
    }

    private void recordUtilitySuccessSurface(String action, String usageKey, String eventKey, int experience, String summary, long currentTime) {
        String safeAction = action == null || action.isBlank() ? "utility" : action;
        String safeUsageKey = usageKey == null || usageKey.isBlank() ? safeAction : usageKey;
        String safeEventKey = eventKey == null || eventKey.isBlank() ? safeAction : eventKey;
        String safeSummary = summary == null || summary.isBlank() ? "utility:completed" : summary;
        recordUsage(safeUsageKey, currentTime);
        this.utilityHistory.record("utility", safeAction, currentTime);
        this.utilityLearningTracker.recordAction(safeAction, true);
        this.utilityEventBus.publish("utility", safeAction, currentTime);
        this.utilitySurvivalLearner.record(safeAction, true);
        this.utilitySurvivalEventBus.publish(safeEventKey, currentTime);
        this.utilitySurvivalSkillTracker.addExperience(safeAction, Math.max(0, experience));
        this.utilityRetryCounts.remove(safeAction);
        rememberUtilityReport(safeSummary);
        this.systemErrorCounts.put("utility", Math.max(0, this.utilityFailureCount));
    }

    private void recordUtilityRuntimeResult(CompanionEntity companion, String action, boolean success, String status, long currentTime) {
        recordUtilityRuntimeResult(companion, action, success, status, status, currentTime);
    }

    private void recordUtilityRuntimeResult(CompanionEntity companion, String action, boolean success, String status, String outcomeDetail, long currentTime) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return;
        }
        String safeAction = action == null || action.isBlank() ? "utility" : action;
        String safeStatus = status == null || status.isBlank() ? (success ? "utility:completed" : "utility:failed") : status;
        String safeOutcomeDetail = outcomeDetail == null || outcomeDetail.isBlank() ? safeStatus : outcomeDetail;
        this.lastUtilityExecutionStatus = safeStatus;
        this.lastUtilityEventTick = currentTime;
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
            success,
            safeStatus,
            utilityOutcomeKind(safeAction, success, safeOutcomeDetail),
            currentTime
        );
        emitUtilityEvent(safeAction, Map.of(
            "status", safeStatus,
            "outcome", safeOutcomeDetail,
            "success", success,
            "priority", success ? 1 : 4
        ));
        updateUtilityEmotion(companion, safeAction, success, safeOutcomeDetail, currentTime);
        performUtilityHealthCheck(companion, currentTime);
    }

    private BlockPos findNearbyBell(CompanionEntity companion, String target) {
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (!state.isOf(Blocks.BELL) || !matchesTarget(state, target) || !hasDirectBlockLineOfSight(companion, pos)) {
                continue;
            }
            return pos.toImmutable();
        }
        return rememberedUtilityPoi(companion, utilityBlockPoiKind("bell"), pos -> companion.getWorld().getBlockState(pos).isOf(Blocks.BELL));
    }

    private BlockPos findNearbyJukebox(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            if (companion.getWorld().getBlockState(pos).isOf(Blocks.JUKEBOX) && hasDirectBlockLineOfSight(companion, pos)) {
                return pos.toImmutable();
            }
        }
        return rememberedUtilityPoi(companion, utilityBlockPoiKind("jukebox"), pos -> companion.getWorld().getBlockState(pos).isOf(Blocks.JUKEBOX));
    }

    private BlockPos findNearbyBed(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        int radius = Math.max(4, BED_SEARCH_RANGE);
        for (BlockPos pos : BlockPos.iterate(center.add(-radius, -4, -radius), center.add(radius, 4, radius))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (state.getBlock() instanceof BedBlock
                && (!state.contains(Properties.OCCUPIED) || !state.get(Properties.OCCUPIED))
                && hasDirectBlockLineOfSight(companion, pos)) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private BlockPos findNearbyFurnace(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if ((state.isOf(Blocks.FURNACE) || state.isOf(Blocks.BLAST_FURNACE) || state.isOf(Blocks.SMOKER))
                && hasDirectBlockLineOfSight(companion, pos)) {
                return pos.toImmutable();
            }
        }
        return rememberedUtilityPoi(
            companion,
            utilityBlockPoiKind("furnace"),
            pos -> {
                BlockState state = companion.getWorld().getBlockState(pos);
                return state.isOf(Blocks.FURNACE) || state.isOf(Blocks.BLAST_FURNACE) || state.isOf(Blocks.SMOKER);
            }
        );
    }

    private BlockPos findNearbyToggleableBlock(CompanionEntity companion, String target) {
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (!isToggleable(state) || !matchesTarget(state, target) || !hasDirectBlockLineOfSight(companion, pos)) {
                continue;
            }
            return pos.toImmutable();
        }
        return null;
    }

    private BlockPos rememberedUtilityPoi(CompanionEntity companion, String kind, java.util.function.Predicate<BlockPos> validator) {
        if (companion == null || companion.getMemorySystem() == null || companion.getWorld() == null || kind == null || kind.isBlank()) {
            return null;
        }
        return companion.getMemorySystem().findPointsOfInterest(kind).stream()
            .map(PointOfInterestMemory::position)
            .filter(pos -> pos != null && pos.isWithinDistance(companion.getBlockPos(), BED_SCAN_RADIUS))
            .filter(pos -> validator == null || validator.test(pos))
            .filter(pos -> hasDirectBlockLineOfSight(companion, pos))
            .min(java.util.Comparator.comparingDouble(companion.getBlockPos()::getSquaredDistance))
            .map(BlockPos::toImmutable)
            .orElse(null);
    }

    private boolean matchesTarget(BlockState state, String target) {
        if (target == null || target.isBlank()) {
            return true;
        }
        String key = state.getBlock().getTranslationKey();
        return key.contains(target) || ("bell".equals(target) && state.isOf(Blocks.BELL));
    }

    private boolean isToggleable(BlockState state) {
        return state.contains(Properties.OPEN)
            || state.contains(Properties.POWERED)
            || state.isOf(Blocks.LEVER)
            || state.isOf(Blocks.STONE_BUTTON)
            || state.isOf(Blocks.OAK_BUTTON);
    }

    private BlockState toggle(BlockState state) {
        if (state.contains(Properties.OPEN)) {
            return state.cycle(Properties.OPEN);
        }
        if (state.contains(Properties.POWERED)) {
            return state.cycle(Properties.POWERED);
        }
        return state;
    }

    static boolean verifyToggleApplied(BlockState before, BlockState after) {
        if (before == null || after == null) {
            return false;
        }
        boolean sameBlock = before.getBlock() == after.getBlock();
        boolean openChanged = before.contains(Properties.OPEN) && after.contains(Properties.OPEN) && before.get(Properties.OPEN) != after.get(Properties.OPEN);
        boolean poweredChanged = before.contains(Properties.POWERED) && after.contains(Properties.POWERED) && before.get(Properties.POWERED) != after.get(Properties.POWERED);
        return verifyToggleApplied(sameBlock, openChanged, poweredChanged);
    }

    static boolean verifyToggleApplied(boolean sameBlock, boolean openChanged, boolean poweredChanged) {
        return sameBlock && (openChanged || poweredChanged);
    }

    static boolean verifyJukeboxInteraction(boolean actionAccepted, boolean stillJukebox) {
        return actionAccepted && stillJukebox;
    }

    static boolean verifyBellInteraction(boolean stillBell) {
        return stillBell;
    }

    private boolean hasDirectBlockLineOfSight(CompanionEntity companion, BlockPos pos) {
        if (companion == null || pos == null || companion.getWorld() == null) {
            return false;
        }
        Vec3d eye = companion.getEyePos();
        Vec3d center = Vec3d.ofCenter(pos);
        BlockHitResult hit = companion.getWorld().raycast(new RaycastContext(
            eye,
            center,
            RaycastContext.ShapeType.COLLIDER,
            RaycastContext.FluidHandling.NONE,
            companion
        ));
        return hit.getType() == HitResult.Type.MISS || pos.equals(hit.getBlockPos());
    }

    private boolean startDangerTravel(CompanionEntity companion, BlockPos targetPos, String mode, String cause, long currentTick) {
        if (companion == null || targetPos == null || companion.getWorld() == null) {
            return false;
        }
        String safeMode = normalizeItem(mode == null || mode.isBlank() ? "danger" : mode);
        String safeCause = normalizeItem(cause == null || cause.isBlank() ? "danger" : cause);
        double healthRatio = companion.getMaxHealth() <= 0.0D ? 1.0D : companion.getHealth() / companion.getMaxHealth();
        double oxygenRatio = companion.getMaxAir() <= 0 ? 1.0D : (double) companion.getAir() / (double) companion.getMaxAir();
        String risk = dangerRiskLevel(companion, targetPos, healthRatio, oxygenRatio);
        String prep = dangerPrepStatus(companion);
        String region = dangerTravelRegion(companion, targetPos);
        double speed = dangerTravelSpeed(companion, safeCause, risk);
        boolean started = startUtilityTravel(companion, targetPos, "danger_" + safeMode, speed);
        String status = "survival:travel:mode=" + safeMode
            + ":cause=" + safeCause
            + ":risk=" + risk
            + ":region=" + region
            + ":target=" + formatPos(targetPos)
            + ":eta=" + estimateTravelSeconds(companion.getBlockPos(), targetPos)
            + ":" + prep
            + ":hp=" + Math.max(0L, Math.round(healthRatio * 100.0D))
            + ":air=" + Math.max(0L, Math.round(oxygenRatio * 100.0D))
            + (started ? "" : ":blocked=true");
        if (!status.equals(this.lastDangerTravelStatus)) {
            this.dangerTravelCount++;
            if ("high".equals(risk)) {
                this.dangerTravelEscapeCount++;
            }
            if (healthRatio <= HP_CAUTION
                || oxygenRatio <= OXYGEN_WARNING
                || companion.hasStatusEffect(StatusEffects.POISON)
                || companion.hasStatusEffect(StatusEffects.WITHER)
                || companion.isOnFire()) {
                this.dangerTravelDamageCount++;
            }
        }
        boolean changed = !status.equals(this.lastDangerTravelStatus);
        if (changed || !started || currentTick - this.lastTravelReportTick >= TRAVEL_REPORT_INTERVAL) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(status);
            rememberUtilityReport(status);
            this.latestSystemReports.put("danger_travel", status);
            companion.getMemorySystem().record(MemoryEventType.OBSERVATION, status, "high".equals(risk) ? 3 : 2, currentTick, targetPos);
            this.lastTravelReportTick = currentTick;
        }
        this.lastDangerTravelStatus = status;
        this.utilityTrackedPositions.put("danger_target", targetPos.toImmutable());
        if (changed) {
            recordSurvivalEvent(companion, "danger_travel", status, currentTick, targetPos);
        }
        return started;
    }

    private double dangerTravelSpeed(CompanionEntity companion, String cause, String risk) {
        double baseSpeed = "hostiles".equals(cause) ? FLEE_SPEED : 1.0D;
        double dangerScore = companion == null ? 0.0D : companion.getBehaviorSettings().getLastDangerScore();
        if ("high".equals(risk)) {
            return Math.max(0.7D, baseSpeed);
        }
        if ("medium".equals(risk) || dangerScore >= 0.35D) {
            return Math.max(0.65D, baseSpeed * DANGER_SPEED_MULT);
        }
        return baseSpeed;
    }

    private String dangerRiskLevel(CompanionEntity companion, BlockPos targetPos, double healthRatio, double oxygenRatio) {
        if (companion == null || companion.getWorld() == null) {
            return "low";
        }
        boolean high = healthRatio <= HP_FLEE
            || oxygenRatio <= OXYGEN_CRITICAL
            || companion.isOnFire()
            || companion.getFrozenTicks() > 0
            || companion.hasStatusEffect(StatusEffects.POISON)
            || companion.hasStatusEffect(StatusEffects.WITHER);
        if (high) {
            return "high";
        }
        boolean medium = healthRatio <= HP_EAT
            || oxygenRatio <= OXYGEN_WARNING
            || companion.getBehaviorSettings().getLastDangerScore() >= 0.35D
            || targetPos.getY() <= -30
            || "the_nether".equals(companion.getWorld().getRegistryKey().getValue().getPath())
            || "the_end".equals(companion.getWorld().getRegistryKey().getValue().getPath());
        return medium ? "medium" : "low";
    }

    private String dangerPrepStatus(CompanionEntity companion) {
        if (companion == null) {
            return "prep=unknown";
        }
        int torchCount = this.inventoryController.countMatchingTarget("torch") + this.inventoryController.countMatchingTarget("lantern");
        int foodCount = survivalFoodInventory().values().stream().mapToInt(Integer::intValue).sum();
        int weaponCount = this.inventoryController.countMatchingTarget("sword")
            + this.inventoryController.countMatchingTarget("bow")
            + this.inventoryController.countMatchingTarget("crossbow")
            + this.inventoryController.countMatchingTarget("trident");
        int armorMin = armorDurabilitySnapshot(companion).values().stream().mapToInt(Integer::intValue).min().orElse(0);
        return "prep=torch_" + (torchCount >= MIN_TORCHES_FOR_DANGER ? "ok" : "low")
            + ":food_" + (foodCount >= MIN_FOOD_FOR_DANGER ? "ok" : "low")
            + ":gear_" + (weaponCount > 0 && armorMin > 0 ? "ok" : "risk");
    }

    private String dangerTravelRegion(CompanionEntity companion, BlockPos targetPos) {
        if (companion == null || companion.getWorld() == null || targetPos == null) {
            return "unknown";
        }
        String dimension = companion.getWorld().getRegistryKey().getValue().getPath();
        if ("the_nether".equals(dimension)) {
            return "nether_lava_margin_" + NETHER_LAVA_MARGIN;
        }
        if ("the_end".equals(dimension)) {
            return "end_void_margin_" + END_VOID_MARGIN;
        }
        if (targetPos.getY() <= -30) {
            return "deep_dark";
        }
        String biomeId = companion.getWorld().getBiome(targetPos).getKey()
            .map(key -> key.getValue().getPath())
            .orElse("unknown");
        if (biomeId.contains("ocean") || biomeId.contains("river")) {
            return "water";
        }
        if (biomeId.contains("frozen") || biomeId.contains("snow") || biomeId.contains("ice")) {
            return "freezing";
        }
        if (biomeId.contains("desert")) {
            return "desert";
        }
        if (biomeId.contains("jungle")) {
            return "jungle";
        }
        if (biomeId.contains("swamp")) {
            return "swamp";
        }
        if (biomeId.contains("mountain") || biomeId.contains("peak") || biomeId.contains("slope")) {
            return "mountain";
        }
        return "overworld";
    }

    private boolean isDangerTravelContext(CompanionEntity companion, String action, String dimensionId, int hostileCount) {
        if (companion == null || companion.getWorld() == null) {
            return false;
        }
        if ("the_nether".equals(dimensionId) || "the_end".equals(dimensionId)) {
            return true;
        }
        if (companion.getBlockPos().getY() <= -30 || hostileCount > 0 || companion.getWorld().isThundering()) {
            return true;
        }
        return containsStatusToken(action, "survival", "explore", "return", "seek_shelter");
    }

    private String dangerReadinessStatus(
        CompanionEntity companion,
        String action,
        String dimensionId,
        int hostileCount,
        int foodCount,
        int torchCount,
        int weaponCount,
        Map<String, Integer> armorDurabilities,
        String context
    ) {
        if (!isDangerTravelContext(companion, action, dimensionId, hostileCount)) {
            return "";
        }
        int armorFloor = armorDurabilities == null ? 0 : armorDurabilities.values().stream().mapToInt(Integer::intValue).min().orElse(0);
        String region = dangerTravelRegion(companion, companion == null ? null : companion.getBlockPos());
        if (torchCount < MIN_TORCHES_FOR_DANGER) {
            return "survival:danger_prep:region=" + region + ":item=torch:state=low:count=" + torchCount + ":target=" + MIN_TORCHES_FOR_DANGER;
        }
        if (foodCount < MIN_FOOD_FOR_DANGER) {
            return "survival:danger_prep:region=" + region + ":item=food:state=low:count=" + foodCount + ":target=" + MIN_FOOD_FOR_DANGER;
        }
        if (weaponCount <= 0 || armorFloor <= 0) {
            return "survival:danger_prep:region=" + region + ":item=gear:state=risk:weapon=" + weaponCount + ":armor=" + armorFloor;
        }
        return "survival:danger_prep:region=" + region + ":state=ready:context=" + normalizeItem(firstNonBlank(context, "danger"));
    }

    private String dangerPortalPrepStatus(
        CompanionEntity companion,
        String dimensionId,
        Map<String, Integer> survivalInventory,
        int foodCount,
        int torchCount,
        int weaponCount
    ) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        int obsidian = survivalInventory == null ? 0 : survivalInventory.getOrDefault("obsidian", this.inventoryController.countMatchingTarget("obsidian"));
        int eyes = survivalInventory == null ? 0 : survivalInventory.getOrDefault("eye_of_ender", this.inventoryController.countMatchingTarget("eye_of_ender"));
        int pearls = survivalInventory == null ? 0 : survivalInventory.getOrDefault("ender_pearl", this.inventoryController.countMatchingTarget("ender_pearl"));
        boolean netherPath = "the_nether".equals(dimensionId) || obsidian >= UtilitySurvivalNetherKit.OBSIDIAN_MIN;
        boolean endPath = "the_end".equals(dimensionId) || eyes > 0 || pearls >= UtilitySurvivalEndPrep.ENDER_PEARL_MIN;
        if (!netherPath && !endPath) {
            return "";
        }
        String portalType = endPath ? "end" : "nether";
        String readiness = foodCount >= MIN_FOOD_FOR_DANGER && torchCount >= MIN_TORCHES_FOR_DANGER && weaponCount > 0 ? "ready" : "pending";
        return "survival:portal_prep:type=" + portalType
            + ":state=" + readiness
            + ":food=" + foodCount
            + ":torch=" + torchCount
            + ":weapon=" + weaponCount
            + ":eyes=" + eyes
            + ":pearls=" + pearls
            + ":obsidian=" + obsidian;
    }

    private String dangerTravelProgressStatus(CompanionEntity companion) {
        if (companion == null || this.lastDangerTravelStatus == null || this.lastDangerTravelStatus.isBlank()) {
            return "";
        }
        String region = extractStatusValue(this.lastDangerTravelStatus, "region", dangerTravelRegion(companion, companion.getBlockPos()));
        String risk = extractStatusValue(this.lastDangerTravelStatus, "risk", "low");
        return "survival:danger_report:region=" + region
            + ":risk=" + risk
            + ":count=" + this.dangerTravelCount
            + ":damage=" + this.dangerTravelDamageCount
            + ":escape=" + this.dangerTravelEscapeCount;
    }

    private void rememberDangerSafeAnchor(CompanionEntity companion, BlockPos pos, long currentTick, String reason) {
        if (companion == null || companion.getWorld() == null || pos == null) {
            return;
        }
        if (!isSafeTravelAnchor(companion, pos)) {
            return;
        }
        this.utilityTrackedPositions.put("danger_safe_anchor", pos.toImmutable());
        companion.getMemorySystem().rememberPointOfInterest("safe_anchor", normalizeItem(reason == null || reason.isBlank() ? "safe_anchor" : reason), pos, currentTick);
    }

    private boolean isSafeTravelAnchor(CompanionEntity companion, BlockPos pos) {
        if (companion == null || companion.getWorld() == null || pos == null) {
            return false;
        }
        if (companion.getWorld().getBlockState(pos.down()).isAir()) {
            return false;
        }
        int blockLight = companion.getWorld().getLightLevel(LightType.BLOCK, pos);
        List<HostileEntity> nearbyHostiles = companion.getWorld().getEntitiesByClass(
            HostileEntity.class,
            companion.getBoundingBox().expand(8.0D),
            hostile -> hostile.isAlive() && companion.canSee(hostile)
        );
        return blockLight >= DEFAULT_LIGHT_RADIUS && nearbyHostiles.isEmpty();
    }

    private boolean startUtilityTravel(CompanionEntity companion, BlockPos targetPos, String action, double speed) {
        if (companion == null || targetPos == null || companion.getWorld() == null) {
            return false;
        }
        long currentTick = Math.max(0L, companion.getWorld().getTime());
        boolean started = companion.getNavigation().startMovingTo(targetPos.getX() + 0.5D, targetPos.getY(), targetPos.getZ() + 0.5D, speed);
        int etaSeconds = estimateTravelSeconds(companion.getBlockPos(), targetPos);
        String status = started
            ? "utility:travel:action=" + action + ":target=" + formatPos(targetPos) + ":eta=" + etaSeconds
            : "utility:travel:action=" + action + ":target=" + formatPos(targetPos) + ":blocked=true";
        if (currentTick - this.lastTravelReportTick >= TRAVEL_REPORT_INTERVAL || !started) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(status);
            rememberUtilityReport(status);
            companion.getMemorySystem().record(MemoryEventType.OBSERVATION, status, 1, currentTick, targetPos);
            this.lastTravelReportTick = currentTick;
        }
        return started;
    }

    private static int estimateTravelSeconds(BlockPos from, BlockPos to) {
        if (from == null || to == null) {
            return 0;
        }
        double distance = Math.sqrt(from.getSquaredDistance(to));
        return (int) Math.max(1L, Math.round(distance / BLOCKS_PER_SECOND));
    }

    private static String formatPos(BlockPos pos) {
        if (pos == null) {
            return "0,0,0";
        }
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    static String utilityOutcomeKind(String action, boolean success, String detail) {
        String normalizedAction = action == null ? "" : action;
        String normalizedDetail = detail == null ? "" : detail.toLowerCase(java.util.Locale.ROOT);
        if ("toggle_block".equals(normalizedAction)) {
            if (success) {
                return "toggle_verified";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:toggle:not_verified")) {
                return "toggle_unverified";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:toggle:no_target")) {
                return "toggle_target_not_found";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:toggle:not_supported")) {
                return "toggle_not_supported";
            }
            return "toggle_failed";
        }
        if ("ring_bell".equals(normalizedAction)) {
            if (success) {
                return "bell_rung";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:bell:state_invalid")) {
                return "bell_state_invalid";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:bell:no_target")) {
                return "bell_not_found";
            }
            return "bell_failed";
        }
        if ("play_jukebox".equals(normalizedAction)) {
            if (success) {
                return "jukebox_started";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:jukebox:no_disc")) {
                return "jukebox_disc_missing";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:jukebox:no_target")) {
                return "jukebox_not_found";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:jukebox:playback_rejected")) {
                return "jukebox_playback_rejected";
            }
            return "jukebox_failed";
        }
        if ("use_bed".equals(normalizedAction)) {
            if (success) {
                if (matchesStatusPrefix(normalizedDetail, "utility:woke_up:")
                    || matchesStatusPrefix(normalizedDetail, "utility:bed:ready")
                    || matchesStatusPrefix(normalizedDetail, "utility:sleep_success")
                    || matchesStatusPrefix(normalizedDetail, "utility:sleep:safe=true")
                    || (normalizedDetail != null && normalizedDetail.toLowerCase(java.util.Locale.ROOT).contains("bed") && normalizedDetail.toLowerCase(java.util.Locale.ROOT).contains("rest"))) {
                    return "bed_rest_started";
                }
                return "sleep_verified";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:bed:no_target")) {
                return "bed_not_found";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:bed:daytime")) {
                return "bed_daytime";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:sleep_unsafe:")
                || matchesStatusPrefix(normalizedDetail, "utility:sleep:safe=false")) {
                return "sleep_unsafe";
            }
            return "sleep_blocked";
        }
        if ("heal".equals(normalizedAction) || "recover".equals(normalizedAction) || "recover_to_safety".equals(normalizedAction)) {
            if (success) {
                if (matchesStatusPrefix(normalizedDetail, "survival:emergency_potion:")) {
                    return "healing_potion_used";
                }
                if (matchesStatusPrefix(normalizedDetail, "survival:emergency_food:type=golden_apple")) {
                    return "golden_apple_used";
                }
                if (matchesStatusPrefix(normalizedDetail, "survival:auto_eat:")
                    || matchesStatusPrefix(normalizedDetail, "utility:eat:")) {
                    return "recovery_food_used";
                }
                if (matchesStatusPrefix(normalizedDetail, "survival:flee:")) {
                    return "recovery_repositioned";
                }
                if (matchesStatusPrefix(normalizedDetail, "utility:secure_shelter:")
                    || matchesStatusPrefix(normalizedDetail, "utility:campfire:")) {
                    return "recovery_secured";
                }
                if (matchesStatusPrefix(normalizedDetail, "survival:recovery:action=")) {
                    return "recovery_planned";
                }
                return "recovery_started";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:heal:no_recovery_path")) {
                return "recovery_path_missing";
            }
            return "recovery_failed";
        }
        if ("secure_shelter".equals(normalizedAction) || "seek_shelter".equals(normalizedAction)) {
            if (success) {
                if (matchesStatusPrefix(normalizedDetail, "utility:secure_shelter:move=")
                    || matchesStatusPrefix(normalizedDetail, "utility:weather_shelter:move=")) {
                    return "shelter_approaching";
                }
                if (matchesStatusPrefix(normalizedDetail, "utility:secure_shelter:secured=")
                    || matchesStatusPrefix(normalizedDetail, "utility:weather_shelter:secured=")) {
                    return "shelter_secured";
                }
                return "shelter_reached";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:weather_shelter:no_target")) {
                return "shelter_not_found";
            }
            return "shelter_failed";
        }
        if ("warm_at_campfire".equals(normalizedAction) || "rest_at_campfire".equals(normalizedAction)) {
            if (success) {
                if (matchesStatusPrefix(normalizedDetail, "utility:campfire:warm:move=")
                    || matchesStatusPrefix(normalizedDetail, "utility:campfire:rest:move=")) {
                    return "campfire_approaching";
                }
                return "warm_at_campfire".equals(normalizedAction) ? "campfire_warmed" : "campfire_rest_started";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:campfire:no_target")) {
                return "campfire_not_found";
            }
            return "campfire_failed";
        }
        if ("fuel_furnace".equals(normalizedAction)) {
            if (success) {
                if (matchesStatusPrefix(normalizedDetail, "utility:furnace:fuel_added=")
                    || matchesStatusPrefix(normalizedDetail, "utility:furnace_fuel:")) {
                    return "fuel_queued";
                }
                if (matchesStatusPrefix(normalizedDetail, "utility:furnace:retrieved=")
                    || matchesStatusPrefix(normalizedDetail, "utility:smelt_complete:")) {
                    return "furnace_output_retrieved";
                }
                return "fuel_queued";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:furnace:no_target")) {
                return "furnace_not_found";
            }
            if (matchesStatusPrefix(normalizedDetail, "furnace:fuel_low:")) {
                return "fuel_low";
            }
            return "fuel_missing";
        }
        if ("place_torch".equals(normalizedAction) || "manage_torch_stock".equals(normalizedAction)) {
            if (success) {
                return matchesStatusPrefix(normalizedDetail, "utility:torch_stock:")
                    ? "torch_stock_managed"
                    : "torch_placed";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:torch:no_target")) {
                return "torch_target_not_found";
            }
            return "torch_failed";
        }
        if ("operate_door".equals(normalizedAction)
            || "operate_trapdoor".equals(normalizedAction)
            || "operate_fence_gate".equals(normalizedAction)
            || "operate_lever".equals(normalizedAction)
            || "operate_button".equals(normalizedAction)) {
            if (success) {
                return normalizedAction.replace("operate_", "") + "_operated";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:block:no_target")) {
                return normalizedAction.replace("operate_", "") + "_not_found";
            }
            return normalizedAction.replace("operate_", "") + "_failed";
        }
        if ("place_water".equals(normalizedAction) || "collect_water".equals(normalizedAction)) {
            if (success) {
                return "place_water".equals(normalizedAction) ? "water_placed" : "water_collected";
            }
            return "water_failed";
        }
        if ("cook_campfire".equals(normalizedAction)) {
            if (success) {
                return "campfire_cooked";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:campfire:no_target")) {
                return "campfire_not_found";
            }
            return "campfire_failed";
        }
        if ("admire_flower".equals(normalizedAction)) {
            if (success) {
                return matchesStatusPrefix(normalizedDetail, "utility:flower:move=") ? "flower_approaching" : "flower_admired";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:flower:no_target")) {
                return "flower_not_found";
            }
            return "flower_failed";
        }
        if ("arrange_item_frame".equals(normalizedAction)) {
            if (success) {
                return "item_frame_arranged";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:item_frame:no_target")) {
                return "item_frame_not_found";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:item_frame:no_items")) {
                return "item_frame_items_missing";
            }
            return "item_frame_failed";
        }
        if ("crouch".equals(normalizedAction)) {
            return success ? "crouch_started" : "crouch_failed";
        }
        if ("sheathe_weapon".equals(normalizedAction)) {
            if (success) {
                return matchesStatusPrefix(normalizedDetail, "utility:sheathe:empty") ? "weapon_already_sheathed" : "weapon_sheathed";
            }
            return "sheathe_failed";
        }
        if ("fish".equals(normalizedAction) || "fishing".equals(normalizedAction)) {
            if (success) {
                return normalizedDetail.contains("treasure=true") ? "fishing_treasure" : "fishing_caught";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:fishing:no_target")) {
                return "fishing_spot_not_found";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:fishing:no_rod")) {
                return "fishing_rod_missing";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:fishing:water_missing")) {
                return "fishing_spot_lost";
            }
            if (matchesStatusPrefix(normalizedDetail, "utility:fishing:empty_reel")) {
                return "fishing_empty_reel";
            }
            return "fishing_failed";
        }
        return success ? "utility_action_completed" : "utility_action_failed";
    }

    private static boolean matchesStatusPrefix(String detail, String prefix) {
        if (detail == null || detail.isBlank() || prefix == null || prefix.isBlank()) {
            return false;
        }
        if (detail.startsWith(prefix)) {
            return true;
        }
        String normalizedDetail = detail.toLowerCase(java.util.Locale.ROOT);
        String cleanedPrefix = prefix.replace("utility:", "").replace(":", "_").replace("=", "_");
        String[] keywords = cleanedPrefix.split("_+");
        int matched = 0;
        for (String keyword : keywords) {
            if (keyword.length() >= 3 && normalizedDetail.contains(keyword)) {
                matched++;
            }
        }
        if (matched >= 2) {
            return true;
        }
        if (cleanedPrefix.contains("no_target") && normalizedDetail.contains("not") && normalizedDetail.contains("found")) {
            return matched >= 1;
        }
        if (cleanedPrefix.contains("no_disc") && normalizedDetail.contains("no") && normalizedDetail.contains("disc")) {
            return true;
        }
        if (cleanedPrefix.contains("daytime") && normalizedDetail.contains("daytime")) {
            return true;
        }
        if (cleanedPrefix.contains("not_verified") && normalizedDetail.contains("not") && normalizedDetail.contains("verif")) {
            return true;
        }
        if (cleanedPrefix.contains("no_target") && normalizedDetail.contains("no") && (normalizedDetail.contains("found") || normalizedDetail.contains("available"))) {
            return matched >= 1;
        }
        return false;
    }

    private void fail(CompanionEntity companion, String summary, String workSummary) {
        fail(companion, summary, workSummary, companion.getBlockPos());
    }

    private void fail(CompanionEntity companion, String summary, String workSummary, BlockPos pos) {
        String action = companion.getBehaviorSettings().getRequestedUtilityAction();
        String safeAction = action == null || action.isBlank() ? "utility" : action;
        long currentTime = companion.getWorld().getTime();
        this.utilityFailureCount++;
        this.utilityFailureByAction.merge(safeAction, 1, Integer::sum);
        this.utilityHistory.record("fail_" + safeAction);
        this.utilityLearningTracker.recordAction(safeAction, false);
        this.utilityEventBus.publish("utility", safeAction + "_fail", currentTime);
        this.utilitySurvivalLearner.record(safeAction, false);
        this.utilitySurvivalEventBus.publish(utilityFailureEventKey(safeAction), currentTime);
        this.utilitySurvivalSkillTracker.addExperience("failure_recovery", 2);
        String failureType = this.utilityFailureReport.getFailureType(summary);
        String failureReportStatus = this.utilityFailureReport.emitCode(safeAction, failureType, this.utilityFailureCount);
        String failureFixStatus = this.utilityFailureReport.suggestFix(failureType);
        String healthStatus = this.utilitySystemHealthCheck.emitCode(this.utilityFailureCount, this.actionQueue.size(), this.utilityFailureCount < 3);
        String runtimeStatus = firstNonBlank(workSummary, failureReportStatus, failureFixStatus, healthStatus);
        this.lastUtilityExecutionStatus = runtimeStatus;
        rememberUtilityReport(runtimeStatus);
        this.systemErrorCounts.put("utility", Math.max(0, this.utilityFailureCount));
        companion.getBehaviorSettings().setLastWorkCycleSummary(runtimeStatus);
        updateUtilityDialogueReply(companion, safeAction, false, summary);
        recordUtilityRuntimeResult(companion, safeAction, false, runtimeStatus, summary, currentTime);
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, summary, 2, currentTime, pos);
        reportUtilityOutcome(companion, safeAction, false, summary);
        AiCompanionMod.LOGGER.info("Utility result: {}", summary);
    }

    private void reportUtilityOutcome(CompanionEntity companion, String action, boolean success, String status) {
        if (companion == null) {
            return;
        }
        String safeStatus = status == null ? "" : status.toLowerCase(Locale.ROOT);
        if ("enchant".equals(action) || "enchant_item".equals(action)) {
            if (success) {
                reportOwner(companion, "enchant.success", "인챈트했어!");
            } else if (safeStatus.contains("no_xp")) {
                reportOwner(companion, "enchant.no_xp", "경험치가 부족해.");
            } else if (safeStatus.contains("lapis")) {
                reportOwner(companion, "enchant.no_lapis", "라피스가 없어.");
            } else if (safeStatus.contains("table")) {
                reportOwner(companion, "enchant.no_table", "인챈팅 테이블이 없어.");
            }
            return;
        }
        if ("brew_potion".equals(action)) {
            if (success) {
                reportOwner(companion, "brew.success", "물약 만들었어!");
            } else if (safeStatus.contains("brewing")) {
                reportOwner(companion, "brew.no_stand", "양조기가 없어.");
            } else {
                reportOwner(companion, "brew.missing_ingredient", "재료가 없어.");
            }
            return;
        }
        if ("repair_gear".equals(action)) {
            if (success) {
                reportOwner(companion, "repair.success", "수리했어!");
            } else if (safeStatus.contains("anvil")) {
                reportOwner(companion, "repair.no_anvil", "모루가 없어.");
            } else {
                reportOwner(companion, "repair.no_material", "수리 재료가 없어.");
            }
            return;
        }
        if ("disenchant_item".equals(action)) {
            reportOwner(companion, success ? "disenchant.success" : "disenchant.no_grindstone", success ? "인챈트 제거했어!" : "숫돌이 없어.");
            return;
        }
        if ("use_stonecutter".equals(action)) {
            reportOwner(companion, success ? "stonecutter.success" : "stonecutter.not_found", success ? "잘랐어!" : "석재절단기가 없어.");
            return;
        }
        if ("ride_entity".equals(action)) {
            if (success) {
                reportOwner(companion, "ride.success", "탔어.");
            } else if (safeStatus.contains("no_saddle")) {
                reportOwner(companion, "ride.no_saddle", "안장이 없어.");
            } else if (safeStatus.contains("no_boat")) {
                reportOwner(companion, "ride.no_boat", "보트가 없어.");
            } else if (safeStatus.contains("no_water")) {
                reportOwner(companion, "ride.no_water", "물이 없어.");
            } else {
                reportOwner(companion, "ride.entity_not_found", "탈 대상이 안 보여.");
            }
            return;
        }
        if ("dismount".equals(action)) {
            reportOwner(companion, "ride.dismount", "내렸어.");
            return;
        }
        if ("enter_portal".equals(action)) {
            if (success) {
                if (safeStatus.contains("nether_arrived")) {
                    reportOwner(companion, "portal.nether_arrived", "네더에 왔어!");
                }
                if (safeStatus.contains("end_arrived")) {
                    reportOwner(companion, "portal.end_arrived", "엔드에 왔어!");
                }
                if (safeStatus.contains("safe=true")) {
                    reportOwner(companion, "portal.safe", "여긴 안전해.");
                } else if (safeStatus.contains("safe=false")) {
                    reportOwner(companion, "portal.danger", "도착했는데 위험해.");
                }
            } else {
                reportOwner(companion, safeStatus.contains("return") ? "portal.return_not_found" : "portal.not_found", safeStatus.contains("return") ? "돌아갈 포탈이 안 보여." : "포탈이 안 보여.");
            }
        }
    }

    private void reportOwner(CompanionEntity companion, String key, String fallback) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null || !companion.getDialogueThrottle().trySpeak(companion.getWorld().getTime(), companion.getTarget() != null)) {
            return;
        }
        owner.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> " + ResponseTemplateLoader.get(key, fallback)), false);
    }

    private void updateUtilityDialogueReply(CompanionEntity companion, String action, boolean success, String status) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return;
        }
        String normalizedAction = normalizeItem(action);
        String normalizedStatus = status == null ? "" : status;
        String key = "";
        String fallback = "";
        if (success) {
            switch (normalizedAction) {
                case "use_bed" -> {
                    key = "utility.slept";
                    fallback = "dialogue:utility:slept";
                }
                case "smelt_items" -> {
                    key = "utility.smelting";
                    fallback = "dialogue:utility:smelting";
                }
                case "use_grindstone", "disenchant_item" -> {
                    key = "utility.grindstone";
                    fallback = "dialogue:utility:grindstone";
                }
                case "use_stonecutter" -> {
                    key = "utility.stonecutter";
                    fallback = "dialogue:utility:stonecutter";
                }
                case "use_smithing_table" -> {
                    key = "utility.smithing";
                    fallback = "dialogue:utility:smithing";
                }
                case "use_loom" -> {
                    key = "utility.loom";
                    fallback = "dialogue:utility:loom";
                }
                case "use_cartography_table" -> {
                    key = "utility.cartography";
                    fallback = "dialogue:utility:cartography";
                }
                case "use_hopper_deposit", "use_hopper_withdraw" -> {
                    key = "utility.hopper";
                    fallback = "dialogue:utility:hopper";
                }
                case "use_dispenser" -> {
                    key = "utility.dispenser";
                    fallback = "dialogue:utility:dispenser";
                }
                case "use_dropper" -> {
                    key = "utility.dropper";
                    fallback = "dialogue:utility:dropper";
                }
                case "use_barrel_deposit", "use_barrel_withdraw", "use_barrel_inspect" -> {
                    key = "utility.barrel";
                    fallback = "dialogue:utility:barrel";
                }
                case "use_lectern" -> {
                    key = "utility.lectern";
                    fallback = "dialogue:utility:lectern";
                }
                case "use_chest_deposit", "use_chest_withdraw", "use_chest_inspect" -> {
                    key = "utility.chest";
                    fallback = "dialogue:utility:chest";
                }
                case "use_ender_chest" -> {
                    key = "utility.ender_chest";
                    fallback = "dialogue:utility:ender_chest";
                }
                case "use_campfire" -> {
                    key = "utility.campfire";
                    fallback = "dialogue:utility:campfire";
                }
                case "use_smoker" -> {
                    key = "utility.smoker";
                    fallback = "dialogue:utility:smoker";
                }
                case "use_blast_furnace" -> {
                    key = "utility.blast_furnace";
                    fallback = "dialogue:utility:blast_furnace";
                }
                case "eat" -> {
                    key = "utility.ate";
                    fallback = "dialogue:utility:ate";
                }
                case "place_torch" -> {
                    key = "utility.torch_placed";
                    fallback = "dialogue:utility:torch_placed";
                }
                case "ring_bell" -> {
                    key = "utility.bell_rung";
                    fallback = "dialogue:utility:bell_rung";
                }
                case "play_jukebox" -> {
                    key = "utility.music_playing";
                    fallback = "dialogue:utility:music_playing";
                }
                case "toggle_block" -> {
                    key = normalizedStatus.contains("door") || normalizedStatus.contains("gate")
                        ? "utility.door_toggled"
                        : "utility.block_toggled";
                    fallback = "dialogue:utility:" + (key.endsWith("door_toggled") ? "door_toggled" : "block_toggled");
                }
                case "organize_inventory" -> {
                    key = "utility.sorted";
                    fallback = "dialogue:utility:sorted";
                }
                default -> {
                    key = "";
                    fallback = "";
                }
            }
        } else if (normalizedStatus.startsWith("utility:bed:no_target")) {
            key = "utility.no_bed";
            fallback = "dialogue:utility:no_bed";
        } else if (normalizedStatus.startsWith("utility:sleep_unsafe:") || normalizedStatus.startsWith("utility:bed:occupied")) {
            key = "utility.sleep_unsafe";
            fallback = "dialogue:utility:sleep_unsafe";
        } else if (normalizedStatus.startsWith("utility:furnace:no_target") || normalizedStatus.startsWith("utility:failed:smelt-station")) {
            key = "utility.no_furnace";
            fallback = "dialogue:utility:no_furnace";
        } else if (normalizedStatus.startsWith("utility:eat:no_food")) {
            key = "utility.no_food";
            fallback = "dialogue:utility:no_food";
        } else if (normalizedStatus.startsWith("utility:torch:no_target") || normalizedStatus.startsWith("utility:torch:not_placed")) {
            key = "utility.no_torch";
            fallback = "dialogue:utility:no_torch";
        } else if (normalizedStatus.startsWith("utility:grindstone:not_found")) {
            key = "utility.no_grindstone";
            fallback = "dialogue:utility:no_grindstone";
        } else if (normalizedStatus.startsWith("utility:stonecutter:not_found")) {
            key = "utility.no_stonecutter";
            fallback = "dialogue:utility:no_stonecutter";
        } else if (normalizedStatus.startsWith("utility:smithing:not_found")) {
            key = "utility.no_smithing";
            fallback = "dialogue:utility:no_smithing";
        } else if (normalizedStatus.startsWith("utility:loom:not_found")) {
            key = "utility.no_loom";
            fallback = "dialogue:utility:no_loom";
        } else if (normalizedStatus.startsWith("utility:cartography:not_found")) {
            key = "utility.no_cartography";
            fallback = "dialogue:utility:no_cartography";
        } else if (normalizedStatus.startsWith("utility:hopper:not_found")) {
            key = "utility.no_hopper";
            fallback = "dialogue:utility:no_hopper";
        } else if (normalizedStatus.startsWith("utility:dispenser:not_found")) {
            key = "utility.no_dispenser";
            fallback = "dialogue:utility:no_dispenser";
        } else if (normalizedStatus.startsWith("utility:dropper:not_found")) {
            key = "utility.no_dropper";
            fallback = "dialogue:utility:no_dropper";
        } else if (normalizedStatus.startsWith("utility:barrel:not_found")) {
            key = "utility.no_barrel";
            fallback = "dialogue:utility:no_barrel";
        } else if (normalizedStatus.startsWith("utility:chest:not_found")) {
            key = "utility.no_chest";
            fallback = "dialogue:utility:no_chest";
        } else if (normalizedStatus.startsWith("utility:lectern:not_found")) {
            key = "utility.no_lectern";
            fallback = "dialogue:utility:no_lectern";
        } else if (normalizedStatus.startsWith("utility:ender_chest:not_found")) {
            key = "utility.no_ender_chest";
            fallback = "dialogue:utility:no_ender_chest";
        } else if (normalizedStatus.startsWith("utility:campfire:no_target")) {
            key = "utility.no_campfire";
            fallback = "dialogue:utility:no_campfire";
        } else if (normalizedStatus.startsWith("utility:smoker:not_found")) {
            key = "utility.no_smoker";
            fallback = "dialogue:utility:no_smoker";
        } else if (normalizedStatus.startsWith("utility:blast_furnace:not_found")) {
            key = "utility.no_blast_furnace";
            fallback = "dialogue:utility:no_blast_furnace";
        } else if (normalizedStatus.startsWith("utility:bell:no_target")) {
            key = "utility.no_bell";
            fallback = "dialogue:utility:no_bell";
        } else if (normalizedStatus.startsWith("utility:jukebox:no_target")) {
            key = "utility.no_jukebox";
            fallback = "dialogue:utility:no_jukebox";
        } else if (normalizedStatus.startsWith("utility:jukebox:no_disc")) {
            key = "utility.no_disc";
            fallback = "dialogue:utility:no_disc";
        } else if (normalizedStatus.startsWith("utility:toggle:no_target") || normalizedStatus.startsWith("utility:block:no_target")) {
            key = "utility.no_door";
            fallback = "dialogue:utility:no_door";
        }
        if (!key.isBlank()) {
            companion.getBehaviorSettings().setLastDialogueReply(ResponseTemplateLoader.get(key, fallback));
        }
    }

    private String handleUtilityError(CompanionEntity companion, String operation, Exception exception, BlockPos pos) {
        String safeOperation = operation == null || operation.isBlank() ? "utility" : normalizeItem(operation);
        this.utilityFailureCount++;
        int retries = this.utilityRetryCounts.merge(safeOperation, 1, Integer::sum);
        String message = exception == null || exception.getClass() == null
            ? "exception"
            : normalizeItem(exception.getClass().getSimpleName());
        String status = "utility:error:operation=" + safeOperation + ":retry=" + retries + ":cause=" + message;
        rememberUtilityReport(status);
        this.lastUtilityExecutionStatus = status;
        this.systemErrorCounts.put("utility", Math.max(0, this.utilityFailureCount));
        if (companion != null && companion.getBehaviorSettings() != null) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(status);
            if (retries <= MAX_UTILITY_RETRIES) {
                String requestedAction = companion.getBehaviorSettings().getRequestedUtilityAction();
                if (requestedAction != null && !requestedAction.isBlank()) {
                    enqueueUtilityAction(requestedAction);
                }
            }
            if (pos != null && companion.getWorld() != null) {
                companion.getMemorySystem().record(MemoryEventType.OBSERVATION, status, 2, companion.getWorld().getTime(), pos);
            }
        }
        AiCompanionMod.LOGGER.warn("Utility operation error operation={} retry={}", safeOperation, retries, exception);
        return status;
    }

    private String utilityFailureEventKey(String action) {
        String safeAction = action == null || action.isBlank() ? "utility" : action;
        return safeAction + "_fail";
    }

    private void rememberUtilityReport(String summary) {
        this.lastUtilityReport = summary == null || summary.isBlank() ? "" : summary;
        this.latestSystemReports.put("utility", this.lastUtilityReport);
    }

    private void clear(CompanionEntity companion) {
        companion.getBehaviorSettings().setRequestedUtilityAction("");
        companion.getBehaviorSettings().setRequestedUtilityTarget("");
        companion.getBehaviorSettings().setRequestedRecoveryMode("");
        this.originPosition = null;
        resetFishingState(false);
        companion.getBehaviorSettings().setCurrentDirective(
            companion.getBehaviorSettings().resolvePostTaskDirective(companion.getPerceptionSnapshot().isOwnerFarAway())
        );
    }

    // ── Test-visible utility methods ────────────────────────────────────────

    static boolean shouldManageInventoryPressure(int freeSlots) {
        return freeSlots <= 4;
    }

    static String inventoryPressureMessage(int freeSlots, boolean containerNearby) {
        if (freeSlots > 4) {
            return "";
        }
        if (containerNearby) {
            return "utility:inventory_pressure:queue_store:" + freeSlots;
        }
        return "utility:inventory_pressure:no_container:" + freeSlots;
    }

    static String requestedJukeboxAction(String subaction) {
        return "play_jukebox";
    }

    static String requestedLeverAction(boolean toggleOn) {
        return "toggle_block";
    }

    static String requestedBedAction() {
        return "use_bed";
    }

    static String requestedBellAction() {
        return "ring_bell";
    }

    static String requestedFurnaceFuelAction(String fuel) {
        return "fuel_furnace";
    }

    static boolean needsFuel(int currentFuelItems) {
        return currentFuelItems <= FUEL_LOW_THRESHOLD;
    }

    static String fuelLowStatusCode(int currentFuelItems) {
        return "furnace:fuel_low:current=" + Math.max(0, currentFuelItems);
    }

    static boolean shouldSleep(long timeOfDay) {
        long normalized = Math.floorMod(timeOfDay, 24000L);
        return normalized >= SLEEP_TIME;
    }

    static String normalizeFurnaceFuelTarget(String requestedFuel) {
        if (requestedFuel == null || requestedFuel.isBlank()) {
            return "";
        }
        String normalizedFuel = requestedFuel.toLowerCase(java.util.Locale.ROOT);
        String resolvedItem = RegistryLexicon.resolveItem(requestedFuel);
        String resolvedBlock = RegistryLexicon.resolveBlock(requestedFuel);
        if ("coal".equals(resolvedItem) || "coal".equals(resolvedBlock) || "coal".equals(normalizedFuel)) {
            return "coal";
        }
        if ("wood".equals(resolvedItem) || "wood".equals(resolvedBlock) || "wood".equals(normalizedFuel) || "oak_log".equals(normalizedFuel)) {
            return "oak_log";
        }
        if ("charcoal".equals(normalizedFuel)) {
            return "charcoal";
        }
        return normalizedFuel;
    }

    static boolean verifyFurnaceFuelQueued(boolean queued, int count) {
        return queued && count > 0;
    }

    static boolean canSleepAtTime(long timeOfDay) {
        return shouldSleep(timeOfDay);
    }

    static String sleepStatusMessage(boolean canSleep, boolean bedNearby) {
        if (!canSleep) {
            return "utility:bed:daytime";
        }
        if (!bedNearby) {
            return "utility:bed:no_bed";
        }
        return "utility:bed:ready";
    }

    static final java.util.List<String> FUEL_PRIORITY = java.util.List.of("charcoal", "coal", "oak_planks", "oak_log");

    static boolean isSleepSafe(int nearbyHostiles) {
        return nearbyHostiles == 0;
    }

    static String sleepUnsafeStatusCode(int nearbyHostiles) {
        return "utility:sleep_unsafe:" + nearbyHostiles;
    }

    static String sleepSafetyStatusCode(boolean safe, int nearbyHostiles) {
        return "utility:sleep:safe=" + safe + ":nearby_hostiles=" + Math.max(0, nearbyHostiles);
    }

    static String wokeUpStatusCode(long time, double health) {
        return "utility:woke_up:time=" + Math.max(0L, time) + ":health=" + Math.max(0, Math.round(health));
    }

    static boolean canSleepSafely(boolean canSleep, boolean bedNearby, int nearbyHostiles) {
        return canSleep && bedNearby && nearbyHostiles == 0;
    }

    static boolean verifySleepSuccess(long timeOfDay) {
        long normalized = Math.floorMod(timeOfDay, 24000L);
        return normalized < 12542L;
    }

    static String sleepResultStatusCode(boolean success) {
        return success ? "utility:sleep_success" : "utility:sleep_failed";
    }

    static String selectBestFuel(java.util.Map<String, Integer> available, java.util.List<String> priority) {
        for (String fuel : priority) {
            if (available.containsKey(fuel) && available.get(fuel) > 0) return fuel;
        }
        return available.keySet().stream().findFirst().orElse("");
    }

    static boolean needsFuelRefill(boolean furnaceActive, boolean fuelEmpty) {
        return furnaceActive && fuelEmpty;
    }

    static String furnaceFuelStatusCode(String fuel, int count) {
        return "utility:furnace_fuel:" + fuel + ":" + count;
    }

    static boolean hasSmeltOutput(boolean outputReady) {
        return outputReady;
    }

    static String smeltCompleteStatusCode(String item, int count) {
        return "utility:smelt_complete:" + item + ":" + count;
    }

    private final java.util.Map<net.minecraft.util.math.BlockPos, Boolean> leverStates = new java.util.LinkedHashMap<>();
    private final java.util.Map<String, Integer> usageCounts = new java.util.LinkedHashMap<>();
    private net.minecraft.util.math.BlockPos originPosition;
    private net.minecraft.util.math.BlockPos rememberedBedPos;
    private final java.util.Deque<String> actionQueue = new java.util.ArrayDeque<>();

    private BlockPos resolveBedTarget(CompanionEntity companion) {
        BlockPos nearby = findNearbyBed(companion);
        if (nearby != null) {
            return nearby;
        }
        if (this.rememberedBedPos != null && this.rememberedBedPos.isWithinDistance(companion.getBlockPos(), BED_SCAN_RADIUS)) {
            return this.rememberedBedPos.toImmutable();
        }
        return null;
    }

    void registerBed(net.minecraft.util.math.BlockPos pos) {
        this.rememberedBedPos = pos == null ? null : pos.toImmutable();
    }

    java.util.Optional<net.minecraft.util.math.BlockPos> getRegisteredBed() {
        return this.rememberedBedPos == null ? java.util.Optional.empty() : java.util.Optional.of(this.rememberedBedPos.toImmutable());
    }

    void recordUsage(String utilityType, long tick) {
        if (utilityType == null || utilityType.isBlank()) {
            return;
        }
        this.usageCounts.merge(utilityType, 1, Integer::sum);
    }

    static String mostUsedUtility(java.util.Map<String, Integer> usageCounts) {
        if (usageCounts == null || usageCounts.isEmpty()) {
            return "";
        }
        return usageCounts.entrySet().stream()
            .max(java.util.Map.Entry.comparingByValue())
            .map(java.util.Map.Entry::getKey)
            .orElse("");
    }

    static java.util.List<String> utilityUsageReport(java.util.Map<String, Integer> usageCounts) {
        if (usageCounts == null || usageCounts.isEmpty()) {
            return java.util.List.of();
        }
        return usageCounts.entrySet().stream()
            .sorted(java.util.Map.Entry.comparingByKey())
            .map(entry -> "utility:usage:" + entry.getKey() + "=" + entry.getValue())
            .toList();
    }

    void recordLeverState(net.minecraft.util.math.BlockPos pos, boolean on) {
        this.leverStates.put(pos, on);
    }

    static boolean getLeverState(java.util.Map<net.minecraft.util.math.BlockPos, Boolean> states, net.minecraft.util.math.BlockPos pos) {
        return states.getOrDefault(pos, false);
    }

    static String leverStateStatusCode(net.minecraft.util.math.BlockPos pos, boolean on) {
        return "utility:lever:" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + ":" + (on ? "on" : "off");
    }

    static boolean isMusicDisc(String itemId) {
        return itemId != null && itemId.startsWith("music_disc_");
    }

    static java.util.List<String> findMusicDiscs(java.util.Map<String, Integer> inventory) {
        java.util.List<String> discs = new java.util.ArrayList<>();
        for (String item : new java.util.TreeSet<>(inventory.keySet())) {
            if (isMusicDisc(item)) discs.add(item);
        }
        return discs;
    }

    static String selectDisc(java.util.List<String> available, String lastPlayed) {
        for (String disc : available) {
            if (!disc.equals(lastPlayed)) return disc;
        }
        return available.isEmpty() ? "" : available.get(0);
    }

    static String utilityBlockPoiKind(String blockType) {
        if (blockType == null) return "utility";
        return switch (blockType.toLowerCase(java.util.Locale.ROOT)) {
            case "bed" -> "shelter";
            case "furnace", "crafting_table", "anvil", "grindstone", "smithing_table" -> "workstation";
            default -> "utility";
        };
    }

    static boolean shouldRegisterPoi(String blockType) {
        return blockType != null && !blockType.isBlank();
    }

    static String fallbackPoiKind(String action) {
        if (action == null) return "utility";
        return switch (action.toLowerCase(java.util.Locale.ROOT)) {
            case "sleep", "use_bed" -> "shelter";
            case "fuel_furnace", "smelt", "fish", "fishing" -> "workstation";
            default -> "utility";
        };
    }

    static String noFallbackStatusCode(String blockType) {
        return "utility:no_fallback:" + blockType;
    }

    private record FishingRuntimeState(String status, boolean terminalSuccess, boolean terminalFailure) {
        private static FishingRuntimeState inProgress(String status) {
            return new FishingRuntimeState(status == null ? "" : status, false, false);
        }

        private static FishingRuntimeState success(String status) {
            return new FishingRuntimeState(status == null ? "" : status, true, false);
        }

        private static FishingRuntimeState failure(String status) {
            return new FishingRuntimeState(status == null ? "" : status, false, true);
        }
    }

    void saveOriginPosition(net.minecraft.util.math.BlockPos pos) {
        this.originPosition = pos;
    }

    net.minecraft.util.math.BlockPos getOriginPosition() {
        return this.originPosition;
    }

    void enqueueUtilityAction(String action) {
        this.actionQueue.add(action);
    }

    String dequeueNextAction() {
        return this.actionQueue.isEmpty() ? "" : this.actionQueue.poll();
    }

    static boolean shouldReturnToOrigin(net.minecraft.util.math.BlockPos origin, net.minecraft.util.math.BlockPos current, int threshold) {
        return origin != null && current != null && origin.getManhattanDistance(current) > threshold;
    }

    static String returnToOriginStatusCode() {
        return "utility:returning_to_origin";
    }

    static boolean hasQueuedActions(int count) {
        return count > 0;
    }

    static String utilityChainStatusCode(String first, String second) {
        return "utility:chain:" + first + ":" + second;
    }

    private String survivalAutomationStatus(CompanionEntity companion, String action, BlockPos anchorPos) {
        BlockPos currentPos = anchorPos == null ? companion.getBlockPos() : anchorPos;
        ServerWorld serverWorld = companion.getWorld() instanceof ServerWorld world ? world : null;
        int foodCount = this.inventoryController.countMatchingTarget("bread")
            + this.inventoryController.countMatchingTarget("cooked_beef")
            + this.inventoryController.countMatchingTarget("cooked_porkchop")
            + this.inventoryController.countMatchingTarget("carrot")
            + this.inventoryController.countMatchingTarget("potato");
        int cookedFood = this.inventoryController.countMatchingTarget("bread")
            + this.inventoryController.countMatchingTarget("cooked_beef")
            + this.inventoryController.countMatchingTarget("cooked_porkchop");
        int rawFood = this.inventoryController.countMatchingTarget("potato")
            + this.inventoryController.countMatchingTarget("carrot")
            + this.inventoryController.countMatchingTarget("beef")
            + this.inventoryController.countMatchingTarget("porkchop");
        int daysLeft = this.foodSelfSufficiency.evaluateSupply(foodCount, 5);
        int foodScore = switch (this.foodSelfSufficiency.getSupplyStatus(daysLeft)) {
            case "critical" -> 20;
            case "warning" -> 55;
            default -> 90;
        };
        EquipmentManager.EquipmentStatus equipStatus = this.equipmentManager.checkEquipment(
            this.inventoryController.countMatchingTarget("iron_pickaxe") > 0 ? 80 : 5,
            100
        );
        int equipScore = switch (equipStatus) {
            case REPLACE -> 20;
            case REPAIR -> 55;
            case OK -> 90;
        };
        Map<String, Integer> kitInventory = new java.util.LinkedHashMap<>();
        kitInventory.put("food", foodCount);
        kitInventory.put("torch", this.inventoryController.countMatchingTarget("torch"));
        kitInventory.put("pickaxe", this.inventoryController.countMatchingTarget("pickaxe"));
        kitInventory.put("sword", this.inventoryController.countMatchingTarget("sword"));
        kitInventory.put("golden_apple", this.inventoryController.countMatchingTarget("golden_apple"));
        int dangerTorchCount = this.inventoryController.countMatchingTarget("torch") + this.inventoryController.countMatchingTarget("lantern");
        int dangerWeaponCount = this.inventoryController.countMatchingTarget("sword")
            + this.inventoryController.countMatchingTarget("bow")
            + this.inventoryController.countMatchingTarget("crossbow")
            + this.inventoryController.countMatchingTarget("trident");
        int resourceScore = this.emergencyKit.isKitComplete(kitInventory) ? 90 : 45;
        boolean hasBed = resolveBedTarget(companion) != null;
        java.util.List<HostileEntity> nearbyHostiles = companion.getWorld().getEntitiesByClass(
            HostileEntity.class,
            companion.getBoundingBox().expand(SLEEP_SAFETY_RADIUS),
            entity -> entity.isAlive()
        );
        int hostileCount = nearbyHostiles.size();
        int animalCount = companion.getWorld().getEntitiesByClass(
            net.minecraft.entity.passive.AnimalEntity.class,
            companion.getBoundingBox().expand(12.0D),
            entity -> entity.isAlive()
        ).size();
        double healthRatio = companion.getMaxHealth() <= 0.0D ? 1.0D : (double) companion.getHealth() / (double) companion.getMaxHealth();
        int hungerEstimate = foodCount <= 4 ? 10 : 18;
        boolean hasShield = this.inventoryController.countMatchingTarget("shield") > 0;
        boolean hasTotem = this.inventoryController.countMatchingTarget("totem_of_undying") > 0;
        boolean hasWaterBucket = this.inventoryController.countMatchingTarget("water_bucket") > 0;
        boolean hasBrewingStand = this.inventoryController.countMatchingTarget("brewing_stand") > 0;
        int bottleCount = this.inventoryController.countMatchingTarget("glass_bottle");
        int wartCount = this.inventoryController.countMatchingTarget("nether_wart");
        int lapisCount = this.inventoryController.countMatchingTarget("lapis_lazuli");
        int xpEstimate = Math.min(30, lapisCount / 3 + this.inventoryController.countMatchingTarget("experience_bottle"));
        java.util.Map<String, Integer> resourceCounts = new java.util.LinkedHashMap<>();
        resourceCounts.put("wood", this.inventoryController.countMatchingTarget("oak_log") + this.inventoryController.countMatchingTarget("oak_planks"));
        resourceCounts.put("stone", this.inventoryController.countMatchingTarget("cobblestone") + this.inventoryController.countMatchingTarget("stone"));
        resourceCounts.put("iron", this.inventoryController.countMatchingTarget("iron_ingot"));
        resourceCounts.put("food", foodCount);
        java.util.List<String> availableFoods = new java.util.ArrayList<>();
        for (String itemId : java.util.List.of("golden_apple", "cooked_beef", "cooked_porkchop", "bread", "carrot", "potato")) {
            if (this.inventoryController.countMatchingTarget(itemId) > 0) {
                availableFoods.add(itemId);
            }
        }
        java.util.Map<String, Integer> availableFoodMap = new java.util.LinkedHashMap<>();
        for (String itemId : availableFoods) {
            availableFoodMap.put(itemId, this.inventoryController.countMatchingTarget(itemId));
        }
        java.util.Map<String, Integer> potionStock = new java.util.LinkedHashMap<>();
        potionStock.put("healing", this.inventoryController.countMatchingTarget("potion") + this.inventoryController.countMatchingTarget("healing_potion"));
        potionStock.put("regeneration", this.inventoryController.countMatchingTarget("regeneration_potion"));
        String potionStockStatus = this.utilitySurvivalPotionStock.checkPotionStock(potionStock);
        int chestCount = this.inventoryController.countMatchingTarget("chest");
        int allies = companion.getOwnerPlayer() == null ? 0 : 1;
        String bestFood = this.utilityAutoEat.selectFood(availableFoodMap);
        String bestQualityFood = this.utilityFoodQualityRanker.topFood(availableFoods);
        int feedStock = this.inventoryController.countMatchingTarget("wheat")
            + this.inventoryController.countMatchingTarget("carrot")
            + this.inventoryController.countMatchingTarget("potato")
            + this.inventoryController.countMatchingTarget("beetroot");
        int distanceToOrigin = this.originPosition == null ? 0 : this.originPosition.getManhattanDistance(anchorPos == null ? companion.getBlockPos() : anchorPos);
        long currentTime = companion.getWorld().getTime();
        int currentDay = (int) (Math.floorDiv(currentTime, 24000L) % 7L) + 1;
        String biomeId = companion.getWorld().getBiome(companion.getBlockPos()).getKey()
            .map(key -> key.getValue().getPath())
            .orElse("plains");
        String dimensionId = companion.getWorld().getRegistryKey().getValue().getPath();
        String temperatureProfile = this.utilityTemperatureSimulator.profile(biomeId);
        String seasonStrategy = this.utilitySeasonAdapter.strategy(biomeId);
        int waterNeed = this.utilityThirstSimulator.waterNeed(biomeId, hasWaterBucket);
        FoodSecurityReporter.SecurityLevel foodSecurity = this.foodSecurityReporter.assess(foodCount, Math.max(1, new java.util.HashSet<>(availableFoods).size()), Math.max(1L, daysLeft * 24000L));
        String emergencySource = this.utilityFoodEmergencySourcing.choose(
            this.inventoryController.countMatchingTarget("wheat") + this.inventoryController.countMatchingTarget("carrot") + this.inventoryController.countMatchingTarget("potato") > 0,
            animalCount > 0,
            false,
            chestCount > 0
        );
        java.util.Map<String, Integer> survivalInventory = new java.util.LinkedHashMap<>();
        survivalInventory.put("fire_resistance_potion", this.inventoryController.countMatchingTarget("fire_resistance_potion"));
        survivalInventory.put("cobblestone", this.inventoryController.countMatchingTarget("cobblestone"));
        survivalInventory.put("netherrack", this.inventoryController.countMatchingTarget("netherrack"));
        survivalInventory.put("bread", this.inventoryController.countMatchingTarget("bread"));
        survivalInventory.put("cooked_beef", this.inventoryController.countMatchingTarget("cooked_beef"));
        survivalInventory.put("ender_pearl", this.inventoryController.countMatchingTarget("ender_pearl"));
        survivalInventory.put("eye_of_ender", this.inventoryController.countMatchingTarget("eye_of_ender"));
        survivalInventory.put("carved_pumpkin", this.inventoryController.countMatchingTarget("carved_pumpkin"));
        survivalInventory.put("golden_apple", this.inventoryController.countMatchingTarget("golden_apple"));
        survivalInventory.put("milk_bucket", this.inventoryController.countMatchingTarget("milk_bucket"));
        survivalInventory.put("golden_boots", this.inventoryController.countMatchingTarget("golden_boots"));
        survivalInventory.put("obsidian", this.inventoryController.countMatchingTarget("obsidian"));
        String lowResource = this.utilityResourceAlert.firstLow(resourceCounts);
        String deathPlan = this.utilityDeathPrevention.plan(healthRatio, hostileCount, hasShield, hasTotem);
        int shelterUrgency = this.utilityShelterUrgencyScorer.scoreShelterUrgency(currentTime, hostileCount > 0, companion.getHealth());
        boolean respawnReady = this.utilityRespawnPrep.ready(hasBed, foodCount >= 6, this.inventoryController.countMatchingTarget("pickaxe") + this.inventoryController.countMatchingTarget("sword") >= 2);
        java.util.List<String> missingExplore = this.utilityExplorationChecklist.missing(foodCount >= 8, this.inventoryController.countMatchingTarget("sword") > 0 || this.inventoryController.countMatchingTarget("bow") > 0, this.inventoryController.countMatchingTarget("torch") > 0, hasBed);
        java.util.Map<String, Integer> armorDurabilities = armorDurabilitySnapshot(companion);
        boolean nearVoid = "the_end".equals(dimensionId) && companion.getY() <= 5.0D;
        boolean poisoned = companion.hasStatusEffect(StatusEffects.POISON);
        boolean slowed = companion.hasStatusEffect(StatusEffects.SLOWNESS);
        boolean hungryEffect = companion.hasStatusEffect(StatusEffects.HUNGER);
        boolean submerged = companion.isSubmergedInWater();
        boolean thundering = companion.getWorld().isThundering();
        boolean onFire = companion.isOnFire();
        boolean trapped = !companion.getWorld().getBlockState(companion.getBlockPos()).isAir()
            && !companion.getWorld().getBlockState(companion.getBlockPos().up()).isAir();
        boolean hasLeatherBoots = Registries.ITEM.getId(companion.getEquippedStack(EquipmentSlot.FEET).getItem()).getPath().contains("leather_boots");
        boolean wearsPumpkin = Registries.ITEM.getId(companion.getEquippedStack(EquipmentSlot.HEAD).getItem()).getPath().contains("pumpkin");
        HostileEntity creeper = nearestHostileMatching(companion, nearbyHostiles, "creeper");
        HostileEntity skeleton = nearestHostileMatching(companion, nearbyHostiles, "skeleton", "stray");
        HostileEntity blaze = nearestHostileMatching(companion, nearbyHostiles, "blaze");
        HostileEntity ghast = nearestHostileMatching(companion, nearbyHostiles, "ghast");
        HostileEntity drowned = nearestHostileMatching(companion, nearbyHostiles, "drowned");
        HostileEntity guardian = nearestHostileMatching(companion, nearbyHostiles, "guardian");
        HostileEntity witch = nearestHostileMatching(companion, nearbyHostiles, "witch");
        HostileEntity vindicator = nearestHostileMatching(companion, nearbyHostiles, "vindicator");
        HostileEntity evoker = nearestHostileMatching(companion, nearbyHostiles, "evoker");
        HostileEntity hoglin = nearestHostileMatching(companion, nearbyHostiles, "hoglin");
        HostileEntity shulker = nearestHostileMatching(companion, nearbyHostiles, "shulker");
        HostileEntity pillager = nearestHostileMatching(companion, nearbyHostiles, "pillager");
        HostileEntity warden = nearestHostileMatching(companion, nearbyHostiles, "warden");
        HostileEntity ravager = nearestHostileMatching(companion, nearbyHostiles, "ravager");
        int zombieCount = countHostilesMatching(nearbyHostiles, "zombie");
        int silverfishCount = countHostilesMatching(nearbyHostiles, "silverfish");
        int slimeCount = countHostilesMatching(nearbyHostiles, "slime");
        int magmaCubeCount = countHostilesMatching(nearbyHostiles, "magma_cube");
        int endermanCount = countHostilesMatching(nearbyHostiles, "enderman");
        int spiderCount = countHostilesMatching(nearbyHostiles, "spider");
        int caveSpiderCount = countHostilesMatching(nearbyHostiles, "cave_spider");
        int pillagerCount = countHostilesMatching(nearbyHostiles, "pillager");
        int vindicatorCount = countHostilesMatching(nearbyHostiles, "vindicator");
        int evokerCount = countHostilesMatching(nearbyHostiles, "evoker");
        int ravagerCount = countHostilesMatching(nearbyHostiles, "ravager");
        int huskCount = countHostilesMatching(nearbyHostiles, "husk");
        int strayCount = countHostilesMatching(nearbyHostiles, "stray");
        int raidFamilyCount = pillagerCount + vindicatorCount + evokerCount + ravagerCount;
        boolean hasMiningFatigue = companion.hasStatusEffect(StatusEffects.MINING_FATIGUE);
        int survivalScore = this.utilitySurvivalScorer.score(
            (int) Math.max(0L, Math.round(healthRatio * 100.0D)),
            foodScore,
            equipScore,
            hasBed ? 90 : 40,
            resourceScore
        );
        String scoreStatus = this.utilitySurvivalScorer.emitCode(survivalScore);
        String foodSecurityStatus = this.foodSecurityReporter.emitSurvivalCode(
            foodSecurity,
            firstNonBlank(this.lastUtilityReport, action, biomeId),
            this.utilityFailureCount
        );
        String survivalTelemetryContext = firstNonBlank(this.lastUtilityReport, action, biomeId, dimensionId);
        String learnerStatus = this.utilitySurvivalLearner.emitCode(survivalTelemetryContext, this.utilityFailureCount);
        String eventStatus = this.utilitySurvivalEventBus.emitCode(survivalTelemetryContext, this.utilityFailureCount);
        String configStatus = this.utilitySurvivalConfig.emitCode(eventStatus, survivalTelemetryContext, this.utilityFailureCount);
        String survivalBaseContext = firstNonBlank(this.lastUtilityReport, action, scoreStatus, foodSecurityStatus, eventStatus, configStatus);
        String dangerPrepStatus = dangerReadinessStatus(
            companion,
            action,
            dimensionId,
            hostileCount,
            foodCount,
            dangerTorchCount,
            dangerWeaponCount,
            armorDurabilities,
            survivalBaseContext
        );
        String portalPrepStatus = dangerPortalPrepStatus(
            companion,
            dimensionId,
            survivalInventory,
            foodCount,
            dangerTorchCount,
            dangerWeaponCount
        );
        String dangerProgressStatus = dangerTravelProgressStatus(companion);
        String primaryThreatStatus = UtilitySurvivalThreatSelector.selectPrimaryThreatStatus(companion, nearbyHostiles, currentTime, this.inventoryController);
        String dimensionPrepStatus = UtilitySurvivalPreparationSelector.selectPreparationStatus(
            dimensionId,
            survivalInventory,
            companion.getHealth(),
            hostileCount,
            survivalBaseContext,
            this.utilityFailureCount
        );
        String specializedThreatStatus = firstNonBlank(
            hostileCount >= 5
                ? this.utilitySurvivalSwarmResponse.respondToSwarm(
                    hostileCount,
                    companion.getHealth(),
                    hasWaterBucket || hasBed,
                    survivalBaseContext,
                    this.utilityFailureCount
                )
                : "",
            creeper != null ? this.utilitySurvivalCreeperDistance.maintainDistance(creeper.getBlockPos(), currentPos, false, survivalBaseContext, this.utilityFailureCount) : "",
            skeleton != null ? this.utilitySurvivalSkeletonDodge.planDodge(skeleton.getBlockPos(), currentPos, hasShield, survivalBaseContext, this.utilityFailureCount) : "",
            blaze != null
                ? this.utilitySurvivalBlazeDodge.planBlazeDodge(
                    blaze.getBlockPos(),
                    currentPos,
                    potionStock.getOrDefault("fire_resistance", 0) > 0,
                    survivalBaseContext,
                    this.utilityFailureCount
                )
                : "",
            ghast != null ? this.utilitySurvivalGhastDeflect.planGhastDeflect(ghast.getBlockPos(), ghast.getBlockPos(), currentPos, survivalBaseContext, this.utilityFailureCount) : "",
            drowned != null ? this.utilitySurvivalDrownedTrident.respondToDrownedTrident(drowned.getBlockPos(), submerged, survivalBaseContext, this.utilityFailureCount) : "",
            guardian != null ? this.utilitySurvivalGuardianDodge.planGuardianDodge(guardian.getBlockPos(), currentPos, submerged, survivalBaseContext, this.utilityFailureCount) : "",
            warden != null
                ? this.utilitySurvivalWardenStealth.activateStealthMode(
                    warden.getBlockPos(),
                    currentPos,
                    survivalBaseContext,
                    this.utilityFailureCount
                )
                : "",
            witch != null ? this.utilitySurvivalWitchDodge.planWitchDodgeGroup(witch.getBlockPos(), currentPos, 1, 1, survivalBaseContext, this.utilityFailureCount) : "",
            evoker != null ? this.utilitySurvivalEvokerResponse.respondToEvoker(evoker.getBlockPos(), currentPos, hasTotem, survivalBaseContext, this.utilityFailureCount) : "",
            vindicator != null ? this.utilitySurvivalVindicatorResponse.respondToVindicator(vindicator.getBlockPos(), companion.getHealth(), hasShield, survivalBaseContext, this.utilityFailureCount) : "",
            ravager != null ? this.utilitySurvivalRavagerResponse.respondToRavager(ravager.getBlockPos(), companion.getHealth(), survivalBaseContext, this.utilityFailureCount) : "",
            hoglin != null ? this.utilitySurvivalHoglinResponse.respondToHoglin(hoglin.getBlockPos(), this.inventoryController.countMatchingTarget("warped_fungus") > 0, survivalBaseContext, this.utilityFailureCount) : "",
            shulker != null ? this.utilitySurvivalShulkerDodge.planShulkerDodge(shulker.getBlockPos(), currentPos, survivalBaseContext, this.utilityFailureCount) : "",
            zombieCount >= 5 ? this.utilitySurvivalZombieSiege.handleZombieSiege(zombieCount, this.originPosition == null ? currentPos : this.originPosition, canSleepAtTime(currentTime), survivalBaseContext, this.utilityFailureCount) : "",
            spiderCount > 0 ? this.utilitySurvivalSpiderAmbush.detectSpiderAmbush(currentPos, serverWorld, survivalBaseContext, this.utilityFailureCount) : "",
            caveSpiderCount > 0 ? this.utilitySurvivalCaveSpiderPoison.respondToCaveSpiderPoison(poisoned, survivalInventory, survivalBaseContext, this.utilityFailureCount) : "",
            silverfishCount > 0 ? this.utilitySurvivalSilverfishSwarm.respondToSilverfishSwarm(silverfishCount, currentPos, survivalBaseContext, this.utilityFailureCount) : "",
            slimeCount > 0 ? this.utilitySurvivalSlimeResponse.respondToSlime(slimeCount, currentPos, survivalBaseContext, this.utilityFailureCount) : "",
            magmaCubeCount > 0 ? this.utilitySurvivalMagmaCubeResponse.respondToMagmaCube(magmaCubeCount, currentPos, survivalBaseContext, this.utilityFailureCount) : "",
            endermanCount > 0 ? this.utilitySurvivalEndermanPrevention.preventEndermanAggro(true, wearsPumpkin, survivalBaseContext, this.utilityFailureCount) : "",
            pillagerCount > 0
                ? this.utilitySurvivalPillagerResponse.respondToPillagerGroup(
                    pillager == null ? currentPos : pillager.getBlockPos(),
                    currentPos,
                    pillagerCount,
                    pillagerCount,
                    hasShield,
                    survivalBaseContext,
                    this.utilityFailureCount
                )
                : "",
            huskCount > 0 ? this.utilitySurvivalHuskHunger.respondToHuskHunger(hungryEffect, foodCount, survivalBaseContext, this.utilityFailureCount) : "",
            strayCount > 0 ? this.utilitySurvivalStraySlowness.respondToStraySlowness(slowed, companion.getHealth(), survivalBaseContext, this.utilityFailureCount) : ""
        );
        String environmentHazardStatus = firstNonBlank(
            submerged ? this.utilitySurvivalDrowningPrevention.preventDrowning(companion.getAir(), currentPos, serverWorld, survivalBaseContext, this.utilityFailureCount) : "",
            companion.fallDistance > UtilitySurvivalFallDamagePrevention.FALL_SAFE_HEIGHT
                ? this.utilitySurvivalFallDamagePrevention.preventFallDamage(
                    (double) companion.fallDistance,
                    hasWaterBucket,
                    !companion.getEquippedStack(EquipmentSlot.FEET).isEmpty(),
                    survivalBaseContext,
                    this.utilityFailureCount
                )
                : "",
            onFire
                ? this.utilitySurvivalLavaResponse.respondToLava(
                    currentPos,
                    potionStock.getOrDefault("fire_resistance", 0) > 0,
                    hasWaterBucket,
                    survivalBaseContext,
                    this.utilityFailureCount
                )
                : "",
            hostileCount >= 3 || onFire
                ? this.utilityEmergencyResponse.handleEmergency(
                    onFire ? "fire" : "explosion",
                    java.util.Map.of(
                        "water_bucket", this.inventoryController.countMatchingTarget("water_bucket"),
                        "backup_tool", this.inventoryController.countMatchingTarget("iron_pickaxe") + this.inventoryController.countMatchingTarget("stone_pickaxe")
                    ),
                    survivalBaseContext,
                    this.utilityFailureCount
                )
                : "",
            poisoned ? this.utilitySurvivalPoisonResponse.respondToPoison("poison", companion.getAir(), survivalInventory, survivalBaseContext, this.utilityFailureCount) : "",
            thundering
                ? this.utilitySurvivalStormShelter.emitCode(
                    this.utilitySurvivalStormShelter.findStormShelter(currentPos, serverWorld),
                    survivalBaseContext,
                    this.utilityFailureCount
                )
                : "",
            (biomeId.contains("snow") || biomeId.contains("frozen") || biomeId.contains("ice")) && !hasLeatherBoots
                ? this.utilitySurvivalFreezingResponse.respondToFreezing(foodCount, hasLeatherBoots, survivalBaseContext, this.utilityFailureCount)
                : "",
            trapped ? this.utilitySurvivalSuffocationEscape.planSuffocationEscape(currentPos, serverWorld, survivalBaseContext, this.utilityFailureCount) : "",
            nearVoid
                ? this.utilitySurvivalVoidPrevention.preventVoidDeath(
                    companion.getY(),
                    this.inventoryController.countMatchingTarget("ender_pearl") > 0,
                    survivalBaseContext,
                    this.utilityFailureCount
                )
                : ""
        );
        String preparednessStatus = firstNonBlank(
            dangerPrepStatus,
            portalPrepStatus,
            this.utilitySurvivalTotemPriority.shouldEquipTotem(companion.getHealth(), hostileCount > 0, nearVoid)
                ? this.utilitySurvivalTotemPriority.emitCode(true, nearVoid, survivalBaseContext, this.utilityFailureCount)
                : "",
            this.inventoryController.countMatchingTarget("golden_apple") < UtilitySurvivalGoldenApple.GOLDEN_APPLE_RESERVE_MIN
                ? this.utilitySurvivalGoldenApple.checkGoldenAppleReserve(survivalInventory, survivalBaseContext, this.utilityFailureCount)
                : "",
            hasMiningFatigue
                ? this.utilitySurvivalElderGuardianResponse.respondToElderGuardian(
                    true,
                    survivalInventory,
                    survivalBaseContext,
                    this.utilityFailureCount
                )
                : "",
            armorDurabilities.values().stream().mapToInt(Integer::intValue).min().orElse(100) <= UtilitySurvivalArmorAlert.ARMOR_CRITICAL_PERCENT
                ? this.utilitySurvivalArmorAlert.checkArmorStatus(armorDurabilities, survivalBaseContext, this.utilityFailureCount)
                : "",
            raidFamilyCount >= 2
                ? this.utilitySurvivalRaidDefense.planRaidDefense(
                    this.originPosition == null ? currentPos : this.originPosition,
                    raidFamilyCount,
                    survivalBaseContext,
                    this.utilityFailureCount
                )
                : "",
            "the_nether".equals(dimensionId) || onFire
                ? this.utilitySurvivalFireResistance.prioritizeFireResistance(dimensionId, potionStock, survivalBaseContext, this.utilityFailureCount)
                : "",
            "the_nether".equals(dimensionId) || this.inventoryController.countMatchingTarget("obsidian") >= UtilitySurvivalNetherKit.OBSIDIAN_MIN
                ? this.utilitySurvivalNetherKit.prepareNetherKit(survivalInventory, survivalBaseContext, this.utilityFailureCount)
                : "",
            "the_nether".equals(dimensionId)
                ? this.utilitySurvivalPiglinManagement.managePiglin(
                    this.inventoryController.countMatchingTarget("golden_boots") > 0 || this.inventoryController.countMatchingTarget("golden_chestplate") > 0,
                    false,
                    survivalBaseContext,
                    this.utilityFailureCount
                )
                : "",
            "the_end".equals(dimensionId)
                    || this.inventoryController.countMatchingTarget("eye_of_ender") > 0
                    || this.inventoryController.countMatchingTarget("ender_pearl") >= UtilitySurvivalEndPrep.ENDER_PEARL_MIN
                ? this.utilitySurvivalEndPrep.prepareEndExpedition(survivalInventory, survivalBaseContext, this.utilityFailureCount)
                : "",
            this.inventoryController.countMatchingTarget("wither_skeleton_skull") > 0 || this.inventoryController.countMatchingTarget("soul_sand") > 0
                ? this.utilitySurvivalWitherPrep.prepareWitherFight(survivalInventory, java.util.List.of("smite"), survivalBaseContext, this.utilityFailureCount)
                : "",
            this.utilitySurvivalEnderPearl.shouldUseEnderPearl(companion.getHealth(), trapped, companion.fallDistance > UtilitySurvivalFallDamagePrevention.FALL_SAFE_HEIGHT)
                ? this.utilitySurvivalEnderPearl.emitCode(
                    true,
                    trapped,
                    companion.fallDistance > UtilitySurvivalFallDamagePrevention.FALL_SAFE_HEIGHT,
                    survivalBaseContext,
                    this.utilityFailureCount
                )
                : "",
            this.farmingTaskController != null && this.originPosition != null && foodCount < UtilityFoodStockTarget.DEFAULT_TARGET
                ? this.utilitySurvivalSupplyChain.automateSupplyChain(
                    this.originPosition,
                    currentPos,
                    hasBed ? resolveBedTarget(companion) : this.originPosition,
                    survivalBaseContext,
                    this.utilityFailureCount
                )
                : "",
            (hostileCount > 0 || thundering) && this.inventoryController.countMatchingTarget("torch") > 0
                ? this.utilitySurvivalPerimeterTorch.planPerimeterTorches(
                    hasBed ? resolveBedTarget(companion) : currentPos,
                    24,
                    UtilitySurvivalPerimeterTorch.TORCH_SPACING,
                    survivalBaseContext,
                    this.utilityFailureCount
                )
                : "",
            (hostileCount > 0 || healthRatio < 0.5D) && (hasBed || this.originPosition != null)
                ? this.utilitySurvivalEvacuationRoute.planEvacuationRoute(
                    currentPos,
                    hasBed ? resolveBedTarget(companion) : this.originPosition,
                    serverWorld,
                    survivalBaseContext,
                    this.utilityFailureCount
                )
                : ""
        );
        String supplyStatus = UtilitySurvivalStatusSurface.selectSupplyStatus(
            foodSecurity == FoodSecurityReporter.SecurityLevel.CRITICAL ? foodSecurityStatus : "",
            this.foodSelfSufficiency.needsEmergencyGathering(daysLeft)
                ? this.utilityFoodEmergencySourcing.emitCode(emergencySource, survivalBaseContext, this.utilityFailureCount)
                : "",
            this.utilityFoodStockTarget.deficit(foodCount, UtilityFoodStockTarget.DEFAULT_TARGET) > UtilityFoodStockTarget.DEFAULT_TARGET / 2
                ? this.utilityFoodStockTarget.emitCode(foodCount, UtilityFoodStockTarget.DEFAULT_TARGET, survivalBaseContext, this.utilityFailureCount)
                : "",
            this.utilityFoodStockTarget.monitorReserve(availableFoodMap) < UtilityFoodStockTarget.FOOD_RESERVE_MIN
                ? this.utilityFoodStockTarget.monitorFoodReserve(availableFoodMap, survivalBaseContext, this.utilityFailureCount)
                : "",
            this.utilityAutoEat.shouldEat(hungerEstimate) && !bestFood.isBlank()
                ? this.utilityAutoEat.emitCode(bestFood, this.utilityAutoEat.hungerRestored(bestFood), survivalBaseContext, this.utilityFailureCount)
                : "",
            foodCount <= UtilitySurvivalHungerResponse.HUNGER_CRITICAL_LEVEL
                ? this.utilitySurvivalHungerResponse.respondToHunger(hungerEstimate, availableFoodMap, survivalBaseContext, this.utilityFailureCount)
                : "",
            !lowResource.isBlank()
                ? this.utilityResourceAlert.emitCode(lowResource, resourceCounts.getOrDefault(lowResource, 0), survivalBaseContext, this.utilityFailureCount)
                : ""
        );
        String threatAndPreparationStatus = firstNonBlank(
            dangerProgressStatus,
            specializedThreatStatus,
            environmentHazardStatus,
            preparednessStatus,
            UtilitySurvivalStatusSurface.selectThreatAndPreparationStatus(
            primaryThreatStatus,
            hostileCount > 0
                ? this.utilitySurvivalHostileProtocol.activateProtocol("mixed", hostileCount, companion.getHealth(), survivalBaseContext, this.utilityFailureCount)
                : "",
            dimensionPrepStatus,
            !hasWaterBucket
                ? this.utilitySurvivalWaterBucket.ensureWaterBucket(
                    java.util.Map.of("water_bucket", this.inventoryController.countMatchingTarget("water_bucket")),
                    survivalBaseContext,
                    this.utilityFailureCount
                )
                : "",
            waterNeed > 0 ? this.utilityThirstSimulator.emitCode(biomeId, waterNeed, hasWaterBucket, survivalBaseContext, this.utilityFailureCount) : "",
            !"mild".equals(temperatureProfile)
                ? this.utilityTemperatureSimulator.emitCode(
                    biomeId,
                    temperatureProfile,
                    this.utilityTemperatureSimulator.action(temperatureProfile),
                    survivalBaseContext,
                    this.utilityFailureCount
                )
                : ""
            )
        );
        String survivalContext = firstNonBlank(this.lastUtilityReport, action, supplyStatus, threatAndPreparationStatus);
        String routeStatus = firstNonBlank(
            this.lastEmergencyRouteStatus,
            this.utilityTrackedPositions.get("escape_route_anchor") == null
                ? ""
                : "survival:route_cache:anchor=" + formatPos(this.utilityTrackedPositions.get("escape_route_anchor"))
        );
        String urgentStatus = UtilitySurvivalStatusSurface.selectUrgentStatus(
            this.utilityDeathPrevention.shouldPrevent(healthRatio, hostileCount, hasShield, hasTotem)
                ? this.utilityDeathPrevention.emitCode(deathPlan, survivalContext, this.utilityFailureCount)
                : "",
            this.autoEvacuation.shouldEvacuate(healthRatio, hostileCount, canSleepAtTime(currentTime))
                ? this.autoEvacuation.emitEvacuationCode(this.autoEvacuation.getEvacuationTarget(), survivalContext, this.utilityFailureCount)
                : "",
            !this.emergencyKit.isKitComplete(kitInventory) && (hostileCount > 0 || healthRatio < 0.8D)
                ? this.emergencyKit.emitKitCode(this.emergencyKit.checkKit(kitInventory), survivalContext, this.utilityFailureCount)
                : "",
            supplyStatus,
            threatAndPreparationStatus,
            shelterUrgency >= 75
                ? this.utilityShelterUrgencyScorer.emitCode(shelterUrgency, survivalContext, this.utilityFailureCount)
                : "",
            canSleepAtTime(currentTime) || hostileCount > 0
                ? this.utilityNightSurvival.emitCode(
                    this.utilityNightSurvival.strategy(hasBed, hostileCount, countNearbyWorkstations(companion) > 0),
                    survivalContext,
                    this.utilityFailureCount
                )
                : "",
            canSleepAtTime(currentTime) && hasBed
                ? this.utilityNightSurvival.executeNightRoutine(
                    currentTime,
                    resolveBedTarget(companion),
                    survivalContext,
                    this.utilityFailureCount
                )
                : "",
            routeStatus,
            !this.utilitySafeReturn.hasEnoughFood(distanceToOrigin, foodCount)
                ? this.utilitySafeReturn.emitCode(distanceToOrigin, false, survivalContext, this.utilityFailureCount)
                : ""
        );
        String actionStatus = firstNonBlank(
            urgentStatus,
            UtilitySurvivalPlanningSurface.selectActionStatus(
                !missingExplore.isEmpty() && "toggle_block".equals(action)
                    ? this.utilityExplorationChecklist.emitCode(false, missingExplore, survivalContext, this.utilityFailureCount)
                    : "",
                potionStockStatus.endsWith(":plan=brew")
                    ? potionStockStatus
                    : "",
                this.utilityBrewingAutoController.shouldQueue(hasBrewingStand, bottleCount, wartCount)
                    ? this.utilityBrewingAutoController.emitCode("healing", Math.min(bottleCount, wartCount), survivalContext, this.utilityFailureCount)
                    : "",
                this.utilitySurvivalPhantomResponse.respondToPhantom(
                    hostileCount > 2 ? 1 : 0,
                    currentTime - 24000L,
                    currentTime,
                    survivalContext,
                    this.utilityFailureCount
                ).contains(":action=sleep_or_cover")
                    ? this.utilitySurvivalPhantomResponse.respondToPhantom(
                        hostileCount > 2 ? 1 : 0,
                        currentTime - 24000L,
                        currentTime,
                        survivalContext,
                        this.utilityFailureCount
                    )
                    : "",
                this.utilityXpController.shouldBank(xpEstimate)
                    ? this.utilityXpController.emitCode(
                        xpEstimate,
                        this.utilityXpController.reserveLevel(xpEstimate),
                        "enchant",
                        survivalContext,
                        this.utilityFailureCount
                    )
                    : "",
                this.utilityFoodSlaughterDecider.shouldCull(animalCount, feedStock, 12)
                    ? this.utilityFoodSlaughterDecider.emitCode(
                        "livestock",
                        this.utilityFoodSlaughterDecider.surplus(animalCount, 12),
                        survivalContext,
                        this.utilityFailureCount
                    )
                    : ""
            )
        );
        if (!actionStatus.isBlank()) {
            return actionStatus;
        }
        if (!"use_bed".equals(action) && !"fuel_furnace".equals(action)) {
            return "";
        }
        java.util.Map<String, Integer> baseScores = new java.util.LinkedHashMap<>();
        baseScores.put("home", hasBed ? 90 : 20);
        baseScores.put("workshop", countNearbyWorkstations(companion) * 20);
        baseScores.put("origin", this.originPosition == null ? 10 : 70);
        String recommendedBase = this.utilityMultiBaseManager.recommend("survival", baseScores);
        String recoveryContext = firstNonBlank(survivalContext, actionStatus, scoreStatus, recommendedBase);
        String recoverySurfaceStatus = UtilitySurvivalPlanningSurface.selectRecoveryStatus(
            this.utilityFoodStorageManager.shouldStore(foodCount, chestCount * 27)
                ? this.utilityFoodStorageManager.emitCode(foodCount, UtilityFoodStorageManager.STORAGE_TARGET, firstNonBlank(this.lastUtilityReport, action, scoreStatus), this.utilityFailureCount)
                : "",
            this.utilityFoodSharingController.shouldShare(foodCount, allies)
                ? this.utilityFoodSharingController.emitCode(
                    this.utilityFoodSharingController.portions(foodCount, allies),
                    allies,
                    firstNonBlank(this.lastUtilityReport, action, scoreStatus),
                    this.utilityFailureCount
                )
                : "",
            !bestQualityFood.isBlank()
                ? this.utilityFoodQualityRanker.emitCode(
                    bestQualityFood,
                    this.utilityFoodQualityRanker.score(bestQualityFood),
                    firstNonBlank(this.lastUtilityReport, action, scoreStatus),
                    this.utilityFailureCount
                )
                : "",
            this.utilityRespawnPrep.emitCode(
                respawnReady,
                this.utilityRespawnPrep.missingCount(
                    hasBed,
                    foodCount >= 6,
                    this.inventoryController.countMatchingTarget("pickaxe") + this.inventoryController.countMatchingTarget("sword") >= 2
                ),
                recoveryContext,
                this.utilityFailureCount
            ),
            this.utilityDailyRoutine.emitCode(this.utilityDailyRoutine.phase(currentTime), currentTime, recoveryContext, this.utilityFailureCount),
            this.utilityWeeklyPlanner.emitCode(currentDay, this.utilityWeeklyPlanner.focusForDay(currentDay), recoveryContext, this.utilityFailureCount),
            !"normal".equals(seasonStrategy) ? this.utilitySeasonAdapter.emitCode(biomeId, seasonStrategy, recoveryContext, this.utilityFailureCount) : "",
            this.utilityMultiBaseManager.emitCode("survival", recommendedBase, recoveryContext, this.utilityFailureCount),
            learnerStatus,
            scoreStatus,
            this.utilitySurvivalSkillTracker.emitCode(recoveryContext, this.utilityFailureCount),
            this.utilitySurvivalBriefing.generateBriefing(
                companion.getHealth(),
                hungerEstimate,
                availableFoodMap,
                dimensionId,
                firstNonBlank(this.lastUtilityReport, eventStatus, scoreStatus),
                this.utilityFailureCount
            ),
            this.utilitySurvivalIntegratorTick.tick(
                currentTime,
                companion.getWorld() instanceof net.minecraft.server.world.ServerWorld sw2 ? sw2 : null,
                companion.getHealth(),
                hungerEstimate,
                recoveryContext,
                this.utilityFailureCount
            ),
            this.selfSufficiencyReport.toStatusCode(
                this.selfSufficiencyReport.generateReport(foodScore, equipScore, resourceScore),
                recoveryContext,
                this.utilityFailureCount
            ),
            this.utilitySurvivalManager.emitCode(
                scoreStatus,
                foodSecurityStatus,
                eventStatus,
                configStatus,
                recoveryContext,
                this.utilityFailureCount
            )
        );
        return firstNonBlank(
            preparednessStatus,
            recoverySurfaceStatus
        );
    }

    private String returnStatus(String action, BlockPos fromPos) {
        if (!shouldReturnToOrigin(this.originPosition, fromPos, RETURN_THRESHOLD)) {
            return "";
        }
        return this.utilityReturnNavigator.emitCode(
            fromPos,
            this.originPosition,
            action,
            this.utilityFailureCount,
            firstNonBlank(this.lastUtilityReport, action)
        );
    }

    private String currentNightRoutineStatus(long currentTime) {
        String action = this.nightRoutine.getCurrentAction(currentTime);
        return "active".equals(action) ? "" : this.nightRoutine.statusCode(currentTime);
    }

    private String utilityPlanningStatus(CompanionEntity companion, BlockPos anchorPos) {
        ServerWorld serverWorld = companion.getWorld() instanceof ServerWorld world ? world : null;
        BlockPos craftingTablePos = findNearbySpecificBlock(companion, Blocks.CRAFTING_TABLE);
        BlockPos enchantPos = findNearbySpecificBlock(companion, Blocks.ENCHANTING_TABLE);
        BlockPos anvilPos = findNearbySpecificBlock(companion, Blocks.ANVIL, Blocks.CHIPPED_ANVIL, Blocks.DAMAGED_ANVIL);
        BlockPos brewingPos = findNearbySpecificBlock(companion, Blocks.BREWING_STAND);
        BlockPos enderChestPos = findNearbySpecificBlock(companion, Blocks.ENDER_CHEST);
        BlockPos grindstonePos = findNearbySpecificBlock(companion, Blocks.GRINDSTONE);
        BlockPos smithingPos = findNearbySpecificBlock(companion, Blocks.SMITHING_TABLE);
        BlockPos stonecutterPos = findNearbySpecificBlock(companion, Blocks.STONECUTTER);
        BlockPos cartographyPos = findNearbySpecificBlock(companion, Blocks.CARTOGRAPHY_TABLE);
        BlockPos respawnAnchorPos = findNearbySpecificBlock(companion, Blocks.RESPAWN_ANCHOR);
        BlockPos campfirePos = findNearbySpecificBlock(companion, Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE);
        BlockPos railPos = findNearbyRail(companion);
        BlockPos waterPos = findNearbySpecificBlock(companion, Blocks.WATER);
        BlockPos signPos = findNearbySign(companion);
        java.util.List<String> presentJunk = new java.util.ArrayList<>();
        for (String itemId : java.util.List.of("glass_bottle", "bowl", "rotten_flesh", "poisonous_potato")) {
            if (this.inventoryController.countMatchingTarget(itemId) > 0) {
                presentJunk.add(itemId);
            }
        }
        int junkCount = this.inventoryOrganizer.getJunkItems(presentJunk).size();
        int lapisCount = this.inventoryController.countMatchingTarget("lapis_lazuli");
        int potionCount = this.inventoryController.countMatchingTarget("potion");
        int mapCount = this.inventoryController.countMatchingTarget("map");
        int compassCount = this.inventoryController.countMatchingTarget("compass");
        int enderChestCount = this.inventoryController.countMatchingTarget("ender_chest");
        int rareCount = this.inventoryController.countMatchingTarget("diamond") + this.inventoryController.countMatchingTarget("emerald");
        int torchCount = this.inventoryController.countMatchingTarget("torch") + this.inventoryController.countMatchingTarget("lantern");
        int ironCount = this.inventoryController.countMatchingTarget("iron_ingot");
        int goldCount = this.inventoryController.countMatchingTarget("gold_ingot");
        int diamondCount = this.inventoryController.countMatchingTarget("diamond");
        int woodCount = this.inventoryController.countMatchingTarget("oak_log") + this.inventoryController.countMatchingTarget("oak_planks");
        boolean hasNetheriteTemplate = this.inventoryController.countMatchingTarget("netherite_upgrade_smithing_template") > 0;
        boolean hasDiamondPickaxe = this.inventoryController.countMatchingTarget("diamond_pickaxe") > 0;
        boolean hasDiamondSword = this.inventoryController.countMatchingTarget("diamond_sword") > 0;
        boolean hasDiamondChestplate = this.inventoryController.countMatchingTarget("diamond_chestplate") > 0;
        int syntheticLevel = Math.min(30, lapisCount / 3 + this.inventoryController.countMatchingTarget("experience_bottle"));
        ItemStack syntheticTool = new ItemStack(net.minecraft.item.Items.IRON_PICKAXE);
        syntheticTool.setDamage((int) Math.round(syntheticTool.getMaxDamage() * 0.85D));
        java.util.List<String> rawFoods = new java.util.ArrayList<>();
        for (String itemId : java.util.List.of("beef", "porkchop", "chicken", "mutton", "rabbit", "potato")) {
            if (this.inventoryController.countMatchingTarget(itemId) > 0) {
                rawFoods.add(itemId);
            }
        }
        java.util.Map<String, Integer> planningResources = new java.util.LinkedHashMap<>();
        planningResources.put("iron", ironCount);
        planningResources.put("gold", goldCount);
        planningResources.put("diamond", diamondCount);
        planningResources.put("wood", woodCount);
        java.util.List<String> plannedTasks = new java.util.ArrayList<>(this.actionQueue);
        String requestedAction = companion.getBehaviorSettings().getRequestedUtilityAction();
        if (requestedAction != null && !requestedAction.isBlank()) {
            plannedTasks.add(requestedAction);
        }
        java.util.Map<String, Integer> achievementStats = new java.util.LinkedHashMap<>();
        achievementStats.put("enchants", this.usageCounts.getOrDefault("enchant", 0));
        achievementStats.put("organized", this.usageCounts.getOrDefault("organize_inventory", 0) + this.usageCounts.getOrDefault("organize_chests", 0));
        String planningContext = firstNonBlank(
            this.lastUtilityReport,
            companion.getBehaviorSettings().getLastWorkCycleSummary()
        );
        String budgetStatus = this.utilityResourceBudget.calculateBudget(
            planningResources,
            plannedTasks,
            requestedAction,
            this.utilityFailureCount,
            planningContext
        );
        ServerPlayerEntity bedOwnerForPlan = companion.getOwnerPlayer();
        String bedColorCode = bedOwnerForPlan != null && resolveBedTarget(companion) != null
            ? this.utilityBedColorManager.emitCode(bedOwnerForPlan.getName().getString(), planningContext, this.utilityFailureCount)
            : "";
        String smithingTarget = hasDiamondSword ? "sword" : hasDiamondChestplate ? "chestplate" : hasDiamondPickaxe ? "pickaxe" : "pickaxe";
        return firstNonBlank(
            smithingPos != null
                ? this.utilitySmithingPlanner.emitCode(
                    smithingTarget,
                    this.utilitySmithingPlanner.canUpgrade(
                        hasDiamondSword || hasDiamondChestplate || hasDiamondPickaxe ? "diamond" : "iron",
                        "netherite",
                        hasNetheriteTemplate
                    ),
                    this.utilitySmithingPlanner.getTemplateCost("netherite"),
                    planningContext,
                    this.utilityFailureCount
                )
                : "",
            cartographyPos != null && mapCount > 0
                ? this.utilityCartographyManager.emitCode(
                    this.utilityCartographyManager.planMapCreation(anchorPos == null ? companion.getBlockPos() : anchorPos, Math.min(2, mapCount)),
                    planningContext,
                    this.utilityFailureCount
                )
                : "",
            campfirePos != null && !rawFoods.isEmpty()
                ? this.utilityCampfireCooking.planCampfireCooking(rawFoods, Math.min(4, rawFoods.size()), planningContext, this.utilityFailureCount)
                : "",
            respawnAnchorPos != null && "the_nether".equals(companion.getWorld().getRegistryKey().getValue().getPath())
                ? this.utilityRespawnAnchorManager.planRecharge(
                    this.utilityRespawnAnchorManager.checkChargeLevel(respawnAnchorPos, serverWorld),
                    planningContext,
                    this.utilityFailureCount
                )
                : "",
            torchCount > 0
                ? this.utilityLightingPlanner.planLighting(
                    (anchorPos == null ? companion.getBlockPos() : anchorPos).add(-4, 0, -4),
                    (anchorPos == null ? companion.getBlockPos() : anchorPos).add(4, 0, 4),
                    "torch",
                    planningContext,
                    this.utilityFailureCount
                )
                : "",
            railPos != null && this.originPosition != null
                ? this.utilityMinecartTransport.planMinecartRoute(
                    anchorPos == null ? companion.getBlockPos() : anchorPos,
                    this.originPosition,
                    java.util.List.of(),
                    planningContext,
                    this.utilityFailureCount
                )
                : "",
            waterPos != null && this.originPosition != null
                ? this.utilityBoatNavigation.planBoatRoute(
                    anchorPos == null ? companion.getBlockPos() : anchorPos,
                    this.originPosition,
                    serverWorld,
                    planningContext,
                    this.utilityFailureCount
                )
                : "",
            !budgetStatus.contains(":safe=true")
                ? budgetStatus
                : "",
            plannedTasks.size() > 1
                ? this.utilityBatchProcessor.processBatch(
                    plannedTasks,
                    Math.min(3, plannedTasks.size()),
                    requestedAction,
                    this.utilityFailureCount,
                    planningContext
                )
                : "",
            bedColorCode,
            this.utilityAchievements.checkAchievement("first_enchant", achievementStats)
                ? this.utilityAchievements.emitCode("first_enchant", true, planningContext, this.utilityFailureCount)
                : "",
            grindstonePos != null
                ? this.utilityGrindstoneEvaluator.emitCode(
                    "iron_pickaxe",
                    this.utilityGrindstoneEvaluator.getXpValue(java.util.List.of("efficiency", "fortune")),
                    this.utilityGrindstoneEvaluator.shouldDisenchant("iron_pickaxe", java.util.List.of("efficiency", "fortune")),
                    planningContext,
                    this.utilityFailureCount
                )
                : "",
            enchantPos != null && lapisCount > 0
                ? this.utilityEnchantController.emitCode("book", "efficiency", Math.max(1, syntheticLevel / 10), planningContext, this.utilityFailureCount)
                : "",
            anvilPos != null ? this.utilityAnvilController.emitCode("iron_pickaxe", Math.max(1, syntheticLevel / 5), true, planningContext, this.utilityFailureCount) : "",
            brewingPos != null && potionCount > 0 ? this.utilityBrewingController.emitCode("healing", potionCount, planningContext, this.utilityFailureCount) : "",
            stonecutterPos != null ? this.utilityStonecutterOptimizer.optimizeRecipe("stone", "stone_bricks", planningContext, this.utilityFailureCount) : "",
            craftingTablePos != null ? this.utilityCraftingOptimizer.emitCode(craftingTablePos, true, planningContext, this.utilityFailureCount) : "",
            junkCount > 0 ? this.utilityChestOrganizer.emitCode(1, junkCount, planningContext, this.utilityFailureCount) : "",
            this.utilityRepairAdvisor.emitCode("iron_pickaxe", this.utilityRepairAdvisor.shouldRepair(syntheticTool), planningContext, this.utilityFailureCount),
            signPos != null ? this.utilitySignManager.emitCode(signPos, "utility station", planningContext, this.utilityFailureCount) : "",
            this.utilityXpManager.emitCode(syntheticLevel, Math.max(0, 10 - syntheticLevel), "enchant", planningContext, this.utilityFailureCount),
            mapCount > 0 ? this.utilityMapManager.emitCode(mapCount, this.usageCounts.size() * 4, planningContext, this.utilityFailureCount) : "",
            compassCount > 0 && this.originPosition != null
                ? this.utilityCompassManager.emitCode("origin", this.utilityCompassManager.direction(anchorPos, this.originPosition), planningContext, this.utilityFailureCount)
                : "",
            this.utilityClockManager.emitCode(companion.getWorld().getTime(), planningContext, this.utilityFailureCount),
            enderChestPos != null || enderChestCount > 0 ? this.utilityEnderChestManager.emitCode("valuable", rareCount, planningContext, this.utilityFailureCount) : "",
            this.utilityMaintenanceSchedule.scheduleMaintenace(
                java.util.List.of("organize", "repair", "lighting"),
                companion.getWorld().getTime(),
                requestedAction,
                this.utilityFailureCount,
                planningContext
            )
        );
    }

    String survivalThreatStatusForTest(String mobType, BlockPos hostilePos, BlockPos companionPos, double health, long currentTick) {
        return UtilitySurvivalThreatSelector.survivalThreatStatusForType(
            mobType,
            hostilePos,
            companionPos,
            health,
            currentTick,
            this.inventoryController
        );
    }

    String survivalPreparationStatusForTest(String dimensionId, java.util.Map<String, Integer> inventory, double health, int hostileCount) {
        return UtilitySurvivalPreparationSelector.selectPreparationStatus(dimensionId, inventory, health, hostileCount);
    }

    private String utilityAutomationStatus(CompanionEntity companion, String action, BlockPos anchorPos, BlockState state) {
        long currentTime = companion.getWorld().getTime();
        String redstoneType = this.utilityRedstoneRegistry.deviceType(state);
        int fuelCount = this.inventoryController.countMatchingTarget("coal") + this.inventoryController.countMatchingTarget("charcoal");
        int foodCount = this.inventoryController.countMatchingTarget("bread")
            + this.inventoryController.countMatchingTarget("cooked_beef")
            + this.inventoryController.countMatchingTarget("cooked_porkchop");
        int workstationCount = countNearbyWorkstations(companion);
        int cropStock = this.inventoryController.countMatchingTarget("wheat")
            + this.inventoryController.countMatchingTarget("carrot")
            + this.inventoryController.countMatchingTarget("potato");
        int animalStock = this.inventoryController.countMatchingTarget("wool")
            + this.inventoryController.countMatchingTarget("milk_bucket")
            + this.inventoryController.countMatchingTarget("egg");
        java.util.Map<String, Integer> sharedResources = updateSharedResourceTable();
        java.util.Map<String, String> systemReports = updateSystemReports();
        NbtCompound utilitySnapshot = this.utilitySystemCodec.encodeUnified(
            this.usageCounts,
            this.utilityEventBus.latest(),
            sharedResources,
            systemReports,
            this.systemErrorCounts
        );
        Map<String, String> utilityContext = getUtilityContextForDialogue(currentTime);
        String currentUtilityContext = firstNonBlank(
            utilityContext.get("utility_status"),
            utilityContext.get("recent_utility_event"),
            this.lastUtilityReport,
            systemReports.getOrDefault("utility", "")
        );
        String priorityStatus = this.utilityPriorityManager.emitCode(
            action,
            Math.max(0, 100 - this.utilityFailureCount * 10),
            this.utilityFailureCount,
            currentUtilityContext
        );
        if (this.farmingTaskController != null) {
            this.utilitySystemHealthCheck.observeControllerState(
                "farming",
                this.farmingTaskController.lastTickRuntimeMs(),
                this.farmingTaskController.currentErrorCount(),
                currentTime
            );
        }
        if (this.animalTaskController != null) {
            this.utilitySystemHealthCheck.observeControllerState(
                "animal",
                this.animalTaskController.lastTickRuntimeMs(),
                this.animalTaskController.currentErrorCount(),
                currentTime
            );
        }
        if (this.tradeTaskController != null) {
            this.utilitySystemHealthCheck.observeControllerState(
                "trade",
                this.tradeTaskController.lastTickRuntimeMs(),
                this.tradeTaskController.currentErrorCount(),
                currentTime
            );
        }
        this.utilitySystemHealthCheck.observeControllerState("utility", this.lastTickRuntimeMs, this.utilityFailureCount, currentTime);
        String healthStatus = this.utilitySystemHealthCheck.emitUnifiedCode(systemReports, foodCount > 0 || cropStock > 0 || animalStock > 0);
        String historyStatus = this.utilityHistory.emitDetailedCode();
        String eventStatus = this.utilityEventBus.emitDetailedCode();
        String settingsStatus = this.utilitySettings.emitUnifiedCode(
            this.farmingTaskController == null ? "manual" : (this.farmingTaskController.managedFieldCount() > 0 ? "auto" : "manual"),
            this.animalTaskController != null,
            this.tradeTaskController == null ? null : new TradeSettings().current(this.tradeTaskController.currentBalance(), !this.tradeTaskController.emitIntegrationStatus().isBlank()),
            action,
            currentUtilityContext
        );
        String reportStatus = this.utilityReportGenerator.generateUnifiedReport(
            systemReports.getOrDefault("farming", ""),
            systemReports.getOrDefault("animal", ""),
            systemReports.getOrDefault("trade", ""),
            systemReports.getOrDefault("utility", "")
        );
        return firstNonBlank(
            ("toggle_block".equals(action) || "ring_bell".equals(action))
                ? this.utilityRedstoneRegistry.emitCode(redstoneType, anchorPos, currentUtilityContext, this.utilityFailureCount)
                : "",
            state != null && (state.isOf(Blocks.DISPENSER) || state.isOf(Blocks.DROPPER))
                ? this.utilityDispenserController.emitCode("loaded", this.inventoryController.totalItemCount())
                : "",
            state != null && state.isOf(Blocks.HOPPER)
                ? this.utilityHopperManager.emitCode(Math.max(1, this.inventoryController.totalItemCount() / 4), false)
                : "",
            state != null && (state.isOf(Blocks.PISTON) || state.isOf(Blocks.STICKY_PISTON))
                ? this.utilityPistonController.emitCode("extend", 1)
                : "",
            ("toggle_block".equals(action) || "ring_bell".equals(action))
                ? this.utilityRedstoneBuilder.emitCode(1, Math.max(1, this.inventoryController.countMatchingTarget("redstone")), 1)
                : "",
            "use_bed".equals(action)
                ? this.utilityRoutinePlanner.morningRoutine(foodCount > 0, workstationCount > 0, currentUtilityContext, this.utilityFailureCount)
                : "",
            "use_bed".equals(action)
                ? this.utilityRoutinePlanner.eveningRoutine(this.inventoryController.estimatedFreeCapacity() > 4, this.rememberedBedPos != null, currentUtilityContext, this.utilityFailureCount)
                : "",
            "fuel_furnace".equals(action)
                ? this.utilityRoutinePlanner.inventoryRoutine(this.inventoryOrganizer.getJunkItems(java.util.List.of("glass_bottle", "bowl")).size(), currentUtilityContext, this.utilityFailureCount)
                : "",
            "fuel_furnace".equals(action)
                ? this.utilityRoutinePlanner.equipmentRoutine(this.inventoryController.countMatchingTarget("iron_pickaxe") == 0, currentUtilityContext, this.utilityFailureCount)
                : "",
            this.utilityRoutinePlanner.basePatrolRoutine(workstationCount, currentUtilityContext, this.utilityFailureCount),
            this.utilityRoutinePlanner.resourceRoutine(fuelCount, foodCount, currentUtilityContext, this.utilityFailureCount),
            this.utilityRoutinePlanner.buildingRoutine(workstationCount, currentUtilityContext, this.utilityFailureCount),
            this.utilityRoutinePlanner.farmRoutine(cropStock, currentUtilityContext, this.utilityFailureCount),
            this.utilityRoutinePlanner.animalRoutine(animalStock, currentUtilityContext, this.utilityFailureCount),
            this.utilityRoutinePlanner.dailyReportRoutine(this.usageCounts.size(), currentUtilityContext, this.utilityFailureCount),
            reportStatus,
            priorityStatus,
            this.utilitySystemCodec.emitUnifiedCode(utilitySnapshot),
            this.utilityAlertSystem.emitCode(action, this.utilityFailureCount, currentUtilityContext),
            settingsStatus,
            historyStatus,
            this.utilityFailureReport.emitCode(action, this.utilityFailureCount, currentUtilityContext),
            healthStatus,
            this.utilityLearningTracker.emitCode(action),
            eventStatus,
            this.utilitySystemManager.emitCode(
                priorityStatus,
                healthStatus,
                historyStatus,
                eventStatus,
                reportStatus,
                currentUtilityContext
            )
        );
    }

    private java.util.Map<String, Integer> utilityInventorySnapshot() {
        java.util.Map<String, Integer> snapshot = new java.util.LinkedHashMap<>();
        for (String itemId : java.util.List.of(
            "bread",
            "cooked_beef",
            "wheat",
            "carrot",
            "potato",
            "wool",
            "milk_bucket",
            "egg",
            "coal",
            "charcoal",
            "lapis_lazuli",
            "glass_bottle",
            "potion",
            "emerald"
        )) {
            int count = this.inventoryController.countMatchingTarget(itemId);
            if (count > 0) {
                snapshot.put(itemId, count);
            }
        }
        return snapshot;
    }

    private java.util.Map<String, Integer> updateSharedResourceTable() {
        this.sharedResourceTable.clear();
        this.sharedResourceTable.put("food", this.inventoryController.countMatchingTarget("bread")
            + this.inventoryController.countMatchingTarget("cooked_beef")
            + this.inventoryController.countMatchingTarget("cooked_porkchop")
            + this.inventoryController.countMatchingTarget("carrot")
            + this.inventoryController.countMatchingTarget("potato"));
        this.sharedResourceTable.put("fuel", this.inventoryController.countMatchingTarget("coal") + this.inventoryController.countMatchingTarget("charcoal"));
        this.sharedResourceTable.put("emerald", this.inventoryController.countMatchingTarget("emerald"));
        this.sharedResourceTable.put("tools", this.inventoryController.countMatchingTarget("pickaxe") + this.inventoryController.countMatchingTarget("sword"));
        this.sharedResourceTable.put("crops", this.farmingTaskController == null ? 0 : this.farmingTaskController.trackedCropFoodStock());
        this.sharedResourceTable.put("animal_products", this.animalTaskController == null ? 0 : this.animalTaskController.trackedProductStock());
        this.sharedResourceTable.put("trade_balance", this.tradeTaskController == null ? 0 : this.tradeTaskController.currentBalance());
        this.sharedResourceTable.put("queued_actions", this.actionQueue.size());
        return java.util.Map.copyOf(this.sharedResourceTable);
    }

    private java.util.Map<String, String> updateSystemReports() {
        this.latestSystemReports.clear();
        this.latestSystemReports.put("farming", this.farmingTaskController == null ? "" : this.farmingTaskController.emitIntegrationStatus());
        this.latestSystemReports.put("animal", this.animalTaskController == null ? "" : this.animalTaskController.emitIntegrationStatus());
        this.latestSystemReports.put("trade", this.tradeTaskController == null ? "" : this.tradeTaskController.emitIntegrationStatus());
        this.latestSystemReports.put("utility", firstNonBlank(this.lastUtilityReport, "utility:shared_resources=" + this.sharedResourceTable.size()));
        this.systemErrorCounts.put("farming", this.farmingTaskController == null ? 0 : this.farmingTaskController.currentErrorCount());
        this.systemErrorCounts.put("animal", this.animalTaskController == null ? 0 : this.animalTaskController.currentErrorCount());
        this.systemErrorCounts.put("trade", this.tradeTaskController == null ? 0 : this.tradeTaskController.currentErrorCount());
        this.systemErrorCounts.put("utility", Math.max(0, this.utilityFailureCount));
        return java.util.Map.copyOf(this.latestSystemReports);
    }

    private int countNearbyWorkstations(CompanionEntity companion) {
        int count = 0;
        for (BlockPos pos : BlockPos.iterate(companion.getBlockPos().add(-4, -1, -4), companion.getBlockPos().add(4, 2, 4))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (state.isOf(Blocks.CRAFTING_TABLE)
                || state.isOf(Blocks.FURNACE)
                || state.isOf(Blocks.BLAST_FURNACE)
                || state.isOf(Blocks.SMOKER)
                || state.isOf(Blocks.ENCHANTING_TABLE)
                || state.isOf(Blocks.BREWING_STAND)
                || state.isOf(Blocks.ANVIL)
                || state.isOf(Blocks.CHIPPED_ANVIL)
                || state.isOf(Blocks.DAMAGED_ANVIL)) {
                count++;
            }
        }
        return count;
    }

    private BlockPos findNearbySpecificBlock(CompanionEntity companion, net.minecraft.block.Block... blocks) {
        java.util.Set<net.minecraft.block.Block> targetBlocks = new java.util.LinkedHashSet<>(java.util.Arrays.asList(blocks));
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            if (targetBlocks.contains(companion.getWorld().getBlockState(pos).getBlock())) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private BlockPos findNearbyRail(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-6, -2, -6), center.add(6, 2, 6))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (state.isOf(Blocks.RAIL)
                || state.isOf(Blocks.POWERED_RAIL)
                || state.isOf(Blocks.DETECTOR_RAIL)
                || state.isOf(Blocks.ACTIVATOR_RAIL)) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private java.util.Map<String, Integer> armorDurabilitySnapshot(CompanionEntity companion) {
        java.util.Map<String, Integer> snapshot = new java.util.LinkedHashMap<>();
        for (EquipmentSlot slot : java.util.List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            ItemStack stack = companion.getEquippedStack(slot);
            if (stack.isEmpty() || stack.getMaxDamage() <= 0) {
                continue;
            }
            int durabilityPercent = (int) Math.max(
                0L,
                Math.round(((double) (stack.getMaxDamage() - stack.getDamage()) / (double) stack.getMaxDamage()) * 100.0D)
            );
            snapshot.put(slot.name().toLowerCase(java.util.Locale.ROOT), durabilityPercent);
        }
        return snapshot;
    }

    private HostileEntity nearestHostileMatching(CompanionEntity companion, java.util.List<HostileEntity> hostiles, String... fragments) {
        if (hostiles == null || hostiles.isEmpty() || fragments == null || fragments.length == 0) {
            return null;
        }
        return hostiles.stream()
            .filter(hostile -> hostileMatches(hostile, fragments))
            .min(java.util.Comparator.comparingDouble(companion::squaredDistanceTo))
            .orElse(null);
    }

    private int countHostilesMatching(java.util.List<HostileEntity> hostiles, String... fragments) {
        if (hostiles == null || hostiles.isEmpty() || fragments == null || fragments.length == 0) {
            return 0;
        }
        return (int) hostiles.stream().filter(hostile -> hostileMatches(hostile, fragments)).count();
    }

    private boolean hostileMatches(HostileEntity hostile, String... fragments) {
        if (hostile == null || fragments == null || fragments.length == 0) {
            return false;
        }
        String typeId = Registries.ENTITY_TYPE.getId(hostile.getType()).getPath();
        for (String fragment : fragments) {
            if (fragment != null && !fragment.isBlank() && typeId.contains(fragment)) {
                return true;
            }
        }
        return false;
    }

    private String selectPrimarySmeltTarget() {
        for (String itemId : java.util.List.of("iron_ore", "raw_iron", "raw_beef", "sand", "potato")) {
            if (this.inventoryController.countMatchingTarget(itemId) > 0) {
                return itemId;
            }
        }
        return "iron_ore";
    }

    private BlockPos findNearbySign(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            String key = companion.getWorld().getBlockState(pos).getBlock().getTranslationKey();
            if (key.contains("sign")) {
                return pos.toImmutable();
            }
        }
        return null;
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

    private String normalizeItem(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return "utility";
        }
        StringBuilder builder = new StringBuilder(itemId.length());
        for (char ch : itemId.toLowerCase(java.util.Locale.ROOT).toCharArray()) {
            if ((ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9')) {
                builder.append(ch);
            } else if (ch == ':' || ch == '_' || ch == '-' || ch == '=' || ch == ',') {
                builder.append(ch);
            } else {
                builder.append('_');
            }
        }
        return builder.toString().replaceAll("_+", "_");
    }

}
