package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityMegaMasterPlanTest {
    @Test
    void furnaceFallbackAndChainHelpersStayStable() {
        UtilityFurnaceManager furnaceManager = new UtilityFurnaceManager();
        UtilityFallbackFinder fallbackFinder = new UtilityFallbackFinder();
        UtilityChainExecutor chainExecutor = new UtilityChainExecutor();
        UtilityPoiAutoRegister poiAutoRegister = new UtilityPoiAutoRegister();
        UtilityReturnNavigator returnNavigator = new UtilityReturnNavigator();

        assertTrue(furnaceManager.needsFuel(2));
        assertEquals("utility:furnace:fuel_added=coal:count=1", furnaceManager.fuelAddedCode("coal", 1));
        assertEquals("utility:furnace:retrieved=iron_ingot:count=3", furnaceManager.retrievedCode("iron_ingot", 3));
        assertEquals("craft", fallbackFinder.chooseFallback("fuel_furnace", false, true));
        assertEquals("utility:fallback:action=fuel_furnace:mode=craft", fallbackFinder.emitCode("fuel_furnace", "craft"));
        assertEquals("utility:chain:first=fuel_furnace:second=retrieve_output:queued=true", chainExecutor.emitCode("fuel_furnace", "retrieve_output", true));
        assertEquals("utility:poi:type=furnace:pos=1,64,2", poiAutoRegister.emitCode("furnace", new BlockPos(1, 64, 2)));
        assertEquals("utility:return:from=0,64,0:to=2,64,2", returnNavigator.emitCode(new BlockPos(0, 64, 0), new BlockPos(2, 64, 2)));
    }

    @Test
    void sleepInteractionAndWeatherHelpersStayStable() {
        UtilityInteractionMemory interactionMemory = new UtilityInteractionMemory();
        UtilityJukeboxManager jukeboxManager = new UtilityJukeboxManager();
        UtilityBlockInteractor blockInteractor = new UtilityBlockInteractor();
        UtilityLightPlacer lightPlacer = new UtilityLightPlacer();
        UtilityWeatherResponse weatherResponse = new UtilityWeatherResponse();

        assertEquals("utility:interaction:type=lever:pos=3,64,5:state=on", interactionMemory.emitCode("lever", new BlockPos(3, 64, 5), "on"));
        assertEquals("utility:jukebox:pos=4,64,1:disc=music_disc_cat", jukeboxManager.emitCode(new BlockPos(4, 64, 1), "music_disc_cat"));
        assertEquals("utility:interact:block=oak_door:pos=6,64,7:action=open", blockInteractor.emitCode("oak_door", new BlockPos(6, 64, 7), "open"));
        assertEquals(3, lightPlacer.torchesToPlace(5, 6));
        assertEquals("utility:light:placed=2:radius=6", lightPlacer.emitCode(2, 6));
        assertEquals("shelter", weatherResponse.getWeatherAction("thunder"));
        assertEquals("utility:weather:action=indoor_work:weather=rain", weatherResponse.emitCode("rain"));
        assertEquals("utility:sleep:safe=false:nearby_hostiles=2", UtilityTaskController.sleepSafetyStatusCode(false, 2));
        assertEquals("utility:woke_up:time=1000:health=18", UtilityTaskController.wokeUpStatusCode(1000L, 18.0F));
    }

    @Test
    void workstationPlanningHelpersStayStable() {
        UtilityEnchantController enchantController = new UtilityEnchantController();
        UtilityAnvilController anvilController = new UtilityAnvilController();
        UtilityBrewingController brewingController = new UtilityBrewingController();
        UtilityCraftingOptimizer craftingOptimizer = new UtilityCraftingOptimizer();
        UtilityChestOrganizer chestOrganizer = new UtilityChestOrganizer();
        UtilityRepairAdvisor repairAdvisor = new UtilityRepairAdvisor();
        UtilitySignManager signManager = new UtilitySignManager();
        UtilityXpManager xpManager = new UtilityXpManager();
        UtilityMapManager mapManager = new UtilityMapManager();
        UtilityCompassManager compassManager = new UtilityCompassManager();
        UtilityClockManager clockManager = new UtilityClockManager();
        UtilityEnderChestManager enderChestManager = new UtilityEnderChestManager();

        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        pickaxe.setDamage((int) (pickaxe.getMaxDamage() * 0.9F));

        assertEquals("utility:enchant:item=book:enchantment=efficiency:level=3", enchantController.emitCode("book", "efficiency", 3));
        assertEquals("utility:anvil:repaired=iron_pickaxe:cost=4", anvilController.emitCode("iron_pickaxe", 4));
        assertEquals("utility:brewing:potion=healing:count=2", brewingController.emitCode("healing", 2));
        assertEquals("utility:crafting:pos=2,64,2:craftable=true", craftingOptimizer.emitCode(new BlockPos(2, 64, 2), true));
        assertEquals("utility:organize:chests=2:items_moved=7", chestOrganizer.emitCode(2, 7));
        assertTrue(repairAdvisor.shouldRepair(pickaxe));
        assertEquals("utility:repair:item=iron_pickaxe:action=repair", repairAdvisor.emitCode("iron_pickaxe", true));
        assertEquals("utility:sign:pos=3,64,4:text=utility_station", signManager.emitCode(new BlockPos(3, 64, 4), "utility station"));
        assertEquals("utility:xp:level=12:needed=3:for=enchant", xpManager.emitCode(12, 3, "enchant"));
        assertEquals("utility:map:maps=1:explored=16", mapManager.emitCode(1, 16));
        assertEquals("north", compassManager.direction(new BlockPos(0, 64, 0), new BlockPos(0, 64, -5)));
        assertEquals("utility:compass:target=origin:direction=north", compassManager.emitCode("origin", "north"));
        assertEquals("utility:clock:time=13000:segment=evening", clockManager.emitCode(13000L));
        assertEquals("utility:ender_chest:stored=valuable:count=4", enderChestManager.emitCode("valuable", 4));
    }

    @Test
    void workstationAdvisoryHelpersStayStable() {
        UtilityEnchantController enchantController = new UtilityEnchantController();
        UtilityAnvilController anvilController = new UtilityAnvilController();
        UtilityBrewingController brewingController = new UtilityBrewingController();
        UtilityChestOrganizer chestOrganizer = new UtilityChestOrganizer();
        UtilityBeaconAdvisor beaconAdvisor = new UtilityBeaconAdvisor();

        assertEquals("utility:enchant_setup:bookshelves=0:max=15", enchantController.emitBookshelfCode(enchantController.optimizeBookshelfPlacement(BlockPos.ORIGIN, null)));
        assertEquals(8, anvilController.calculateRepairCost("diamond_pickaxe", 240, 2));
        assertEquals(
            "utility:brewing_recipe:potion=healing:ingredient=glistering_melon_slice:fuel=1",
            brewingController.emitRecipeCode(brewingController.lookupRecipe("healing"))
        );
        chestOrganizer.assignCategory(new BlockPos(2, 64, 3), "ore");
        assertEquals("utility:chest_category:category=ore:pos=2,64,3", chestOrganizer.emitCategoryCode("ore"));
        assertEquals("utility:beacon:layers=4:effect=haste", beaconAdvisor.emitCode(beaconAdvisor.adviseBeaconSetup(164, "haste")));
    }

    @Test
    void mapXpEnderRepairAndFurnacePlanningHelpersStayStable() {
        UtilityMapManager mapManager = new UtilityMapManager();
        UtilityEnderChestManager enderChestManager = new UtilityEnderChestManager();
        UtilityXpManager xpManager = new UtilityXpManager();
        UtilityRepairAdvisor repairAdvisor = new UtilityRepairAdvisor();
        UtilityFurnaceManager furnaceManager = new UtilityFurnaceManager();

        mapManager.trackExploration(new BlockPos(0, 64, 0), 1);
        mapManager.trackExploration(new BlockPos(140, 64, 0), 1);
        assertEquals("utility:map_track:id=1:percent=8", mapManager.emitExplorationCode(1));

        enderChestManager.setPriorityItems(java.util.List.of("diamond", "netherite_ingot"));
        assertTrue(enderChestManager.shouldStoreInEnderChest("diamond"));
        assertEquals("utility:ender_priority:item=diamond:store=true", enderChestManager.emitPriorityCode("diamond"));

        assertEquals("utility:xp_farm:detected=true:radius=32", xpManager.emitFarmCode(true));
        assertEquals("utility:repair_economy:item=diamond_pickaxe:score=1.50:action=repair", repairAdvisor.analyzeRepairVsReplace("diamond_pickaxe", 75, 5, 10));
        assertEquals(
            "utility:furnace_balance:furnaces=2:items=3",
            furnaceManager.emitBalanceCode(furnaceManager.balanceLoad(java.util.List.of(BlockPos.ORIGIN, new BlockPos(1, 64, 0)), java.util.List.of("iron_ore", "gold_ore", "sand")))
        );
    }

    @Test
    void transformationWorkbenchHelpersStayStable() {
        UtilityComposterEfficiency composterEfficiency = new UtilityComposterEfficiency();
        UtilityStonecutterOptimizer stonecutterOptimizer = new UtilityStonecutterOptimizer();
        UtilityLoomPatternLibrary loomPatternLibrary = new UtilityLoomPatternLibrary();
        UtilityCartographyManager cartographyManager = new UtilityCartographyManager();
        UtilitySmithingPlanner smithingPlanner = new UtilitySmithingPlanner();

        assertEquals("utility:composter:item=wheat:efficiency=0.85", composterEfficiency.emitCode("wheat", composterEfficiency.calculateEfficiency("wheat", 8)));
        assertEquals("utility:stonecutter:input=stone:output=stone_bricks:recipes=50", stonecutterOptimizer.optimizeRecipe("stone", "stone_bricks"));
        loomPatternLibrary.registerPattern("flower", "banner flower");
        loomPatternLibrary.registerPattern("stripe", "banner stripe");
        assertEquals("utility:loom:patterns=2:first=flower", loomPatternLibrary.emitCode());
        assertEquals(
            "utility:cartography:center=10,64,10:zoom=4:action=lock",
            cartographyManager.emitCode(cartographyManager.planMapCreation(new BlockPos(10, 64, 10), 4))
        );
        assertEquals(
            "utility:smithing:tool=pickaxe:from=diamond:to=netherite:template=netherite_upgrade",
            smithingPlanner.planUpgrade("pickaxe", "diamond", "netherite")
        );
    }

    @Test
    void interactiveWorkstationHelpersStayStable() {
        UtilityGrindstoneEvaluator grindstoneEvaluator = new UtilityGrindstoneEvaluator();
        UtilityFurnaceSelector furnaceSelector = new UtilityFurnaceSelector();
        UtilityLecternManager lecternManager = new UtilityLecternManager();
        UtilityNoteBlockComposer noteBlockComposer = new UtilityNoteBlockComposer();
        UtilityJukeboxManager jukeboxManager = new UtilityJukeboxManager();
        UtilityCampfireCooking campfireCooking = new UtilityCampfireCooking();
        UtilityRespawnAnchorManager respawnAnchorManager = new UtilityRespawnAnchorManager();
        UtilityLodestoneWaypoint lodestoneWaypoint = new UtilityLodestoneWaypoint();
        UtilityBellAlert bellAlert = new UtilityBellAlert();
        UtilityTargetBlockTrainer targetBlockTrainer = new UtilityTargetBlockTrainer();

        assertEquals("utility:grindstone:item=iron_sword:xp=11:action=disenchant", grindstoneEvaluator.evaluateDisenchant("iron_sword", java.util.List.of("sharpness", "knockback")));
        assertEquals("utility:furnace_select:item=iron_ore:type=blast_furnace:count=32", furnaceSelector.selectFurnaceType("iron_ore", 32));
        assertTrue(furnaceSelector.isFoodItem("cooked_beef"));
        assertEquals("utility:lectern:place=1,64,1:book=village_rules", lecternManager.placeBook(new BlockPos(1, 64, 1), "village rules"));
        assertEquals("utility:noteblock:instrument=harp:notes=3:first=0", noteBlockComposer.composeSequence(java.util.List.of(0, 12, 24), "harp"));
        java.util.List<String> playlist = jukeboxManager.createPlaylist(java.util.List.of("music_disc_cat", "music_disc_13", "music_disc_pigstep"));
        assertEquals("utility:jukebox_playlist:size=3:first=music_disc_cat", jukeboxManager.emitPlaylistCode(playlist));
        assertEquals("utility:campfire:slots=4:foods=3:first=beef", campfireCooking.planCampfireCooking(java.util.List.of("beef", "salmon", "potato"), 4));
        assertEquals("utility:respawn_anchor:charge=3:need=1", respawnAnchorManager.planRecharge(3));
        lodestoneWaypoint.registerWaypoint("village", new BlockPos(30, 64, -10));
        assertEquals("utility:lodestone:waypoint=village:pos=30,64,-10", lodestoneWaypoint.navigateTo("village"));
        assertEquals("utility:bell:ring=4,64,4:reason=raid_warning", bellAlert.ringBell(new BlockPos(4, 64, 4), "raid_warning"));
        assertEquals("utility:target:accuracy=75:attempts=4", targetBlockTrainer.evaluateAccuracy(3, 4));
    }

    @Test
    void layoutDisplayAndDetectionHelpersStayStable() {
        UtilityLightningRodPlanner lightningRodPlanner = new UtilityLightningRodPlanner();
        UtilitySculkSensorAwareness sculkSensorAwareness = new UtilitySculkSensorAwareness();
        UtilityCopperAgingTracker copperAgingTracker = new UtilityCopperAgingTracker();
        UtilityLightingPlanner lightingPlanner = new UtilityLightingPlanner();
        UtilityFlowerPotPlanner flowerPotPlanner = new UtilityFlowerPotPlanner();
        UtilityArmorStandDisplay armorStandDisplay = new UtilityArmorStandDisplay();
        UtilityItemFrameOrganizer itemFrameOrganizer = new UtilityItemFrameOrganizer();
        UtilityBannerDesigner bannerDesigner = new UtilityBannerDesigner();
        UtilityBedColorManager bedColorManager = new UtilityBedColorManager();
        UtilityPaintingPlacer paintingPlacer = new UtilityPaintingPlacer();
        UtilitySignManager signManager = new UtilitySignManager();
        UtilityTorchVsLanternDecider torchVsLanternDecider = new UtilityTorchVsLanternDecider();

        assertEquals("utility:lightning_rod:pos=8,66,0:range=32", lightningRodPlanner.planPlacement(BlockPos.ORIGIN, 8));
        assertEquals("utility:sculk:risk=low:pos=0,0,0", sculkSensorAwareness.assessVibrationRisk(BlockPos.ORIGIN));
        assertEquals("utility:copper:stage=2:pos=1,64,1", copperAgingTracker.trackAgingStage(new BlockPos(1, 64, 1), 0L, 48000L));
        assertEquals("utility:lighting:type=lantern:count=4:level=15", lightingPlanner.planLighting(BlockPos.ORIGIN, new BlockPos(7, 64, 7), "lantern"));
        assertEquals("utility:flower_pot:pots=3:flower=dandelion", flowerPotPlanner.planDecoration(java.util.List.of("dandelion", "poppy"), 3));
        assertEquals("utility:armor_display:stands=2:first=iron_set:slots=6", armorStandDisplay.planDisplay(java.util.List.of("iron_set", "diamond_set"), 2));
        assertEquals("utility:item_frame:frames=2:first=clock:glow=1", itemFrameOrganizer.organizeFrames(java.util.List.of("clock", "map"), java.util.List.of(BlockPos.ORIGIN, new BlockPos(1, 64, 0))));
        assertEquals("utility:banner:layers=2:pattern=stripe:color=blue", bannerDesigner.designBanner(java.util.List.of("stripe", "flower"), java.util.List.of("blue", "white")));
        bedColorManager.assignBedColor("Alex", "blue");
        assertEquals("utility:bed_color:player=alex:color=blue", bedColorManager.emitCode("Alex"));
        assertEquals("utility:painting:type=painting_2x2:pos=2,64,2", paintingPlacer.planPlacement(new BlockPos(2, 64, 2), "painting_2x2"));
        assertEquals("utility:sign_plan:pos=3,64,3:lines=2:first=base", signManager.planSignContent(new BlockPos(3, 64, 3), java.util.List.of("base", "storage")));
        assertEquals("utility:light_choice:location=base:choice=lantern:torch_level=14", torchVsLanternDecider.decideLightSource("base", false, 4, 2));
    }

    @Test
    void transportEquipmentAndLearningHelpersStayStable() {
        UtilityDispenserController dispenserController = new UtilityDispenserController();
        UtilityHopperManager hopperManager = new UtilityHopperManager();
        UtilityMinecartTransport minecartTransport = new UtilityMinecartTransport();
        UtilityBoatNavigation boatNavigation = new UtilityBoatNavigation();
        UtilityElytraMaintenancePlanner elytraMaintenancePlanner = new UtilityElytraMaintenancePlanner();
        UtilityFireworkCrafter fireworkCrafter = new UtilityFireworkCrafter();
        UtilityTridentManager tridentManager = new UtilityTridentManager();
        UtilityShieldCustomizer shieldCustomizer = new UtilityShieldCustomizer();
        UtilityMapWallCreator mapWallCreator = new UtilityMapWallCreator();
        UtilityLearningTracker learningTracker = new UtilityLearningTracker();

        assertEquals("utility:dispenser_plan:pos=1,64,1:item=arrow:slots=9", dispenserController.planDispenserUsage(new BlockPos(1, 64, 1), "arrow"));
        assertEquals("utility:hopper_pipeline:from=0,0,0:to=5,64,5:length=10:speed=8", hopperManager.designPipeline(BlockPos.ORIGIN, new BlockPos(5, 64, 5), 10));
        assertEquals("utility:minecart:from=0,0,0:to=20,64,0:waypoints=1:powered=8", minecartTransport.planMinecartRoute(BlockPos.ORIGIN, new BlockPos(20, 64, 0), java.util.List.of(new BlockPos(10, 64, 0))));
        assertEquals("utility:boat:from=0,0,0:to=16,0,8:distance=24:speed=8", boatNavigation.planBoatRoute(BlockPos.ORIGIN, new BlockPos(16, 0, 8), null));
        assertEquals("utility:elytra:durability=120:max=432", elytraMaintenancePlanner.checkDurability(120));
        assertEquals("utility:firework:flight=3:color=red:shape=star", fireworkCrafter.planFirework(3, java.util.List.of("red", "blue"), "star"));
        assertEquals("utility:trident:durability=200:max=250:enchant=loyalty", tridentManager.evaluateTrident(200, java.util.List.of("loyalty", "impaling")));
        assertEquals("utility:shield:pattern=stripe:color=blue:durability=336", shieldCustomizer.planShieldDesign("stripe", "blue"));
        assertEquals("utility:map_wall:rows=2:cols=3:start=5,64,5", mapWallCreator.planMapWall(2, 3, new BlockPos(5, 64, 5)));
        learningTracker.addExperience("organize", 180);
        assertEquals("utility:learning_level:xp=180:level=2", learningTracker.emitLevelCode());
    }

    @Test
    void utilityManagementHelpersStayStable() {
        UtilityDailyRoutine dailyRoutine = new UtilityDailyRoutine();
        UtilityReportGenerator reportGenerator = new UtilityReportGenerator();
        UtilityToolDurabilityDashboard durabilityDashboard = new UtilityToolDurabilityDashboard();
        UtilityWorkstationUpgradePath upgradePath = new UtilityWorkstationUpgradePath();
        UtilityAchievements achievements = new UtilityAchievements();
        UtilityResourceBudget resourceBudget = new UtilityResourceBudget();
        UtilityEmergencyResponse emergencyResponse = new UtilityEmergencyResponse();
        UtilityMaintenanceSchedule maintenanceSchedule = new UtilityMaintenanceSchedule();
        UtilityBatchProcessor batchProcessor = new UtilityBatchProcessor();
        UtilityIntegratorTick integratorTick = new UtilityIntegratorTick();

        assertEquals("utility:daily_routine:phase=work:tasks=5", dailyRoutine.generateDailyRoutine(8000L));
        assertEquals("utility:report:systems=2:status=utility.report.ok", reportGenerator.generateReport(java.util.Map.of("furnace", "ok", "chest", "ok")));
        assertEquals("utility:durability_dashboard:tools=2:lowest=pickaxe:percent=18", durabilityDashboard.generateDashboard(java.util.Map.of("pickaxe", 18, "shovel", 62)));
        assertEquals("utility:upgrade_path:current=anvil:next=smithing_table:stages=4", upgradePath.planUpgradePath("anvil", java.util.List.of("iron_ingot", "planks")));
        assertEquals("utility:achievement:id=first_enchant:unlocked=true", achievements.emitCode("first_enchant", true));
        assertEquals("utility:budget:resources=40:tasks=3:safe=true", resourceBudget.calculateBudget(java.util.Map.of("wood", 20, "iron", 20), java.util.List.of("repair", "smelt", "store")));
        assertEquals("utility:emergency:type=utility.emergency.tool_break:action=swap", emergencyResponse.handleEmergency("utility.emergency.tool_break", java.util.Map.of("backup_tool", 1)));
        assertEquals("utility:maintenance:systems=2:first=furnace:tick=73000", maintenanceSchedule.scheduleMaintenace(java.util.List.of("furnace", "chest"), 1000L));
        assertEquals("utility:batch:tasks=3:concurrent=3:first=fuel_furnace", batchProcessor.processBatch(java.util.List.of("fuel_furnace", "repair", "organize"), 3));
        assertEquals("utility:integrator:tick=40:active=true:world=no_world", integratorTick.tick(40L, null));
    }

    @Test
    void redstoneAutomationAndSystemHelpersStayStable() {
        UtilityRedstoneRegistry redstoneRegistry = new UtilityRedstoneRegistry();
        UtilityDispenserController dispenserController = new UtilityDispenserController();
        UtilityHopperManager hopperManager = new UtilityHopperManager();
        UtilityPistonController pistonController = new UtilityPistonController();
        UtilityRedstoneBuilder redstoneBuilder = new UtilityRedstoneBuilder();
        UtilityRoutinePlanner routinePlanner = new UtilityRoutinePlanner();
        UtilityPriorityManager priorityManager = new UtilityPriorityManager();
        UtilitySystemCodec systemCodec = new UtilitySystemCodec();
        UtilityAlertSystem alertSystem = new UtilityAlertSystem();
        UtilitySettings settings = new UtilitySettings();
        UtilityHistory history = new UtilityHistory();
        UtilityFailureReport failureReport = new UtilityFailureReport();
        UtilitySystemHealthCheck healthCheck = new UtilitySystemHealthCheck();
        UtilityLearningTracker learningTracker = new UtilityLearningTracker();
        UtilityEventBus eventBus = new UtilityEventBus();
        UtilitySystemManager systemManager = new UtilitySystemManager();

        history.record("toggle_block");
        history.record("fuel_furnace");
        learningTracker.record(true);
        learningTracker.record(false);
        eventBus.publish("toggle");

        assertEquals("lever", redstoneRegistry.deviceType(net.minecraft.block.Blocks.LEVER.getDefaultState()));
        assertEquals("utility:redstone:type=lever:pos=1,64,1", redstoneRegistry.emitCode("lever", new BlockPos(1, 64, 1)));
        assertEquals("utility:dispenser:mode=loaded:loaded=9", dispenserController.emitCode("loaded", 9));
        assertEquals("utility:hopper:throughput=4:jammed=false", hopperManager.emitCode(4, false));
        assertEquals("utility:piston:mode=extend:extension=1", pistonController.emitCode("extend", 1));
        assertEquals("utility:redstone_build:repeaters=1:dust=6:outputs=2", redstoneBuilder.emitCode(1, 6, 2));
        assertEquals("utility:morning:food=true:tools=true", routinePlanner.morningRoutine(true, true));
        assertEquals("utility:evening:organized=false:bed=true", routinePlanner.eveningRoutine(false, true));
        assertEquals("utility:inventory_routine:junk=2", routinePlanner.inventoryRoutine(2));
        assertEquals("utility:equipment_routine:repair=true", routinePlanner.equipmentRoutine(true));
        assertEquals("utility:base_patrol:pois=5", routinePlanner.basePatrolRoutine(5));
        assertEquals("utility:resource_routine:fuel=3:food=7", routinePlanner.resourceRoutine(3, 7));
        assertEquals("utility:building_routine:workstations=4", routinePlanner.buildingRoutine(4));
        assertEquals("utility:farm_routine:stock=12", routinePlanner.farmRoutine(12));
        assertEquals("utility:animal_routine:products=9", routinePlanner.animalRoutine(9));
        assertEquals("utility:daily_report:tasks=6", routinePlanner.dailyReportRoutine(6));
        assertEquals("utility:priority:top=fuel_furnace:score=80", priorityManager.emitCode("fuel_furnace", 80));
        assertEquals("utility:codec:usage=2", systemCodec.emitCode(systemCodec.encode(java.util.Map.of("bed", 1, "furnace", 2), eventBus.latest())));
        assertEquals("utility:alert:type=fuel_furnace:count=2", alertSystem.emitCode("fuel_furnace", 2));
        assertEquals("utility:settings:alerts=true:return=true", settings.emitCode());
        assertEquals("utility:history:size=2", history.emitCode());
        assertEquals("utility:failure:action=toggle_block:count=3", failureReport.emitCode("toggle_block", 3));
        assertEquals("utility:health:grade=watch:queue=2", healthCheck.emitCode(3, 2, false));
        assertEquals("utility:learning:attempts=2:success=1:rate=50", learningTracker.emitCode());
        assertEquals("utility:event_bus:size=1:latest=toggle", eventBus.emitCode());
        assertEquals("utility:system:priority=fuel_furnace:score=80:health=watch:queue=2:history=2:events=toggle", systemManager.emitCode("utility:priority:top=fuel_furnace:score=80", "utility:health:grade=watch:queue=2", "utility:history:size=2", "utility:event_bus:size=1:latest=toggle"));
    }

    @Test
    void survivalAutomationHelpersStayStable() {
        UtilityFoodStorageManager storageManager = new UtilityFoodStorageManager();
        UtilityFoodSharingController sharingController = new UtilityFoodSharingController();
        UtilityFoodQualityRanker qualityRanker = new UtilityFoodQualityRanker();
        UtilityFoodSlaughterDecider slaughterDecider = new UtilityFoodSlaughterDecider();
        UtilityFoodEmergencySourcing emergencySourcing = new UtilityFoodEmergencySourcing();
        UtilityFoodStockTarget stockTarget = new UtilityFoodStockTarget();
        UtilityBrewingAutoController brewingAutoController = new UtilityBrewingAutoController();
        UtilityXpController xpController = new UtilityXpController();
        UtilityDeathPrevention deathPrevention = new UtilityDeathPrevention();
        UtilityRespawnPrep respawnPrep = new UtilityRespawnPrep();
        UtilityThirstSimulator thirstSimulator = new UtilityThirstSimulator();
        UtilityTemperatureSimulator temperatureSimulator = new UtilityTemperatureSimulator();
        UtilityNightSurvival nightSurvival = new UtilityNightSurvival();
        UtilityAutoEat autoEat = new UtilityAutoEat();
        UtilityResourceAlert resourceAlert = new UtilityResourceAlert();
        UtilityDailyRoutine dailyRoutine = new UtilityDailyRoutine();
        UtilityWeeklyPlanner weeklyPlanner = new UtilityWeeklyPlanner();
        UtilitySeasonAdapter seasonAdapter = new UtilitySeasonAdapter();
        UtilityMultiBaseManager multiBaseManager = new UtilityMultiBaseManager();
        UtilityExplorationChecklist explorationChecklist = new UtilityExplorationChecklist();
        UtilitySafeReturn safeReturn = new UtilitySafeReturn();
        UtilitySurvivalLearner survivalLearner = new UtilitySurvivalLearner();
        UtilitySurvivalScorer survivalScorer = new UtilitySurvivalScorer();
        UtilitySurvivalConfig survivalConfig = new UtilitySurvivalConfig();
        UtilitySurvivalEventBus survivalEventBus = new UtilitySurvivalEventBus();
        UtilitySurvivalManager survivalManager = new UtilitySurvivalManager();
        FoodSecurityReporter foodSecurityReporter = new FoodSecurityReporter();

        survivalLearner.record("use_bed", true);
        survivalLearner.record("fuel_furnace", false);
        survivalEventBus.publish("sleep");

        assertTrue(storageManager.shouldStore(12, 27));
        assertEquals("survival:food_storage:stored=12:target=24", storageManager.emitCode(12, 24));
        assertTrue(sharingController.shouldShare(12, 1));
        assertEquals("survival:food_share:portions=1:allies=1", sharingController.emitCode(1, 1));
        assertEquals("cooked_beef", qualityRanker.topFood(java.util.List.of("bread", "cooked_beef", "carrot")));
        assertEquals("survival:food_quality:item=cooked_beef:score=90", qualityRanker.emitCode("cooked_beef", 90));
        assertTrue(slaughterDecider.shouldCull(18, 6, 12));
        assertEquals("survival:slaughter:animal=livestock:surplus=6", slaughterDecider.emitCode("livestock", 6));
        assertEquals("survival:food_emergency:source=harvest", emergencySourcing.emitCode(emergencySourcing.choose(true, true, false, false)));
        assertEquals("survival:food_target:current=6:target=24", stockTarget.emitCode(6, 24));
        assertTrue(brewingAutoController.shouldQueue(true, 2, 3));
        assertEquals("survival:auto_brew:potion=healing:queue=2", brewingAutoController.emitCode("healing", 2));
        assertEquals(8, xpController.reserveLevel(16));
        assertEquals("survival:xp:current=16:reserve=8:use=enchant", xpController.emitCode(16, 8, "enchant"));
        assertTrue(deathPrevention.shouldPrevent(0.2D, 2, false, false));
        assertEquals("survival:death_prevention:mode=retreat", deathPrevention.emitCode("retreat"));
        assertFalse(respawnPrep.ready(true, false, true));
        assertEquals("survival:respawn:ready=false:missing=1", respawnPrep.emitCode(false, 1));
        assertEquals("survival:thirst:biome=desert:need=2:carry_water=false", thirstSimulator.emitCode("desert", 2, false));
        assertEquals("survival:temperature:biome=desert:profile=hot:action=shade", temperatureSimulator.emitCode("desert", "hot", "shade"));
        assertEquals("survival:night:strategy=sleep", nightSurvival.emitCode("sleep"));
        assertTrue(autoEat.shouldEat(10));
        assertEquals("survival:auto_eat:item=cooked_beef:hunger_restored=8", autoEat.emitCode("cooked_beef", 8));
        assertEquals("wood", resourceAlert.firstLow(java.util.Map.of("wood", 3, "stone", 6, "iron", 8, "food", 12)));
        assertEquals("survival:resource_low:item=wood:count=3", resourceAlert.emitCode("wood", 3));
        assertEquals("survival:routine:phase=work:time=8000", dailyRoutine.emitCode(dailyRoutine.phase(8000L), 8000L));
        assertEquals("survival:weekly_plan:day=3:focus=farming", weeklyPlanner.emitCode(3, weeklyPlanner.focusForDay(3)));
        assertEquals("survival:season:biome=desert:strategy=night_activity", seasonAdapter.emitCode("desert", seasonAdapter.strategy("desert")));
        assertEquals("survival:base:task=survival:recommended=workshop", multiBaseManager.emitCode("survival", multiBaseManager.recommend("survival", java.util.Map.of("home", 60, "workshop", 80, "origin", 50))));
        assertEquals("survival:explore_prep:ready=false:missing=weapon,bed", explorationChecklist.emitCode(false, explorationChecklist.missing(true, false, true, false)));
        assertEquals("survival:safe_return:distance=96:food_enough=false", safeReturn.emitCode(96, false));
        assertEquals("survival:learning:attempts=2:success=1:fail=1", survivalLearner.emitCode());
        assertEquals("survival:score=75", survivalScorer.emitCode(survivalScorer.score(80, 70, 60, 90, 80)));
        assertEquals("survival:food_security:level=warning", foodSecurityReporter.emitSurvivalCode(FoodSecurityReporter.SecurityLevel.WARNING));
        assertEquals("survival:config:auto_eat=14.0:danger=0.25:night=4.0", survivalConfig.emitCode());
        assertEquals("survival:event_bus:size=1:latest=sleep", survivalEventBus.emitCode());
        assertEquals(
            "survival:system:score=75:food=warning:events=1_sleep:config=14.0:danger=0.25:night=4.0",
            survivalManager.emitCode(
                "survival:score=75",
                "survival:food_security:level=warning",
                "survival:event_bus:size=1:latest=sleep",
                "survival:config:auto_eat=14.0:danger=0.25:night=4.0"
            )
        );
    }

    @Test
    void survivalV2PreparationAndHazardHelpersStayStable() {
        UtilityFoodStockTarget foodStockTarget = new UtilityFoodStockTarget();
        UtilitySurvivalPotionStock potionStock = new UtilitySurvivalPotionStock();
        UtilityShelterUrgencyScorer shelterUrgencyScorer = new UtilityShelterUrgencyScorer();
        UtilitySurvivalHostileProtocol hostileProtocol = new UtilitySurvivalHostileProtocol();
        UtilityNightSurvival nightSurvival = new UtilityNightSurvival();
        UtilitySurvivalWaterBucket waterBucket = new UtilitySurvivalWaterBucket();
        UtilitySurvivalTotemPriority totemPriority = new UtilitySurvivalTotemPriority();
        UtilitySurvivalArmorAlert armorAlert = new UtilitySurvivalArmorAlert();
        UtilitySurvivalHungerResponse hungerResponse = new UtilitySurvivalHungerResponse();
        UtilitySurvivalLavaResponse lavaResponse = new UtilitySurvivalLavaResponse();

        assertEquals("survival:food_reserve:current=14:need=18:status=low", foodStockTarget.monitorFoodReserve(java.util.Map.of("bread", 10, "carrot", 4)));
        assertEquals("survival:potion_stock:healing=0:regen=1:plan=brew", potionStock.checkPotionStock(java.util.Map.of("regeneration", 1)));
        assertEquals("survival:shelter_urgency:score=100", shelterUrgencyScorer.emitCode(shelterUrgencyScorer.scoreShelterUrgency(13000L, true, 3.0F)));
        assertEquals("survival:hostile_protocol:mob=skeleton:count=3:mode=cover", hostileProtocol.activateProtocol("skeleton", 3, 16.0F));
        assertEquals("survival:night_routine:mode=sleep:home=5,64,5", nightSurvival.executeNightRoutine(14000L, new BlockPos(5, 64, 5)));
        assertEquals("survival:water_bucket:count=0:status=craft", waterBucket.ensureWaterBucket(java.util.Map.of()));
        assertTrue(totemPriority.shouldEquipTotem(5.0F, true, false));
        assertEquals("survival:armor:critical=chestplate:percent=8", armorAlert.checkArmorStatus(java.util.Map.of("helmet", 30, "chestplate", 8)));
        assertEquals("survival:hunger:level=5:action=eat_now:food=bread", hungerResponse.respondToHunger(5, java.util.Map.of("bread", 3)));
        assertEquals("survival:lava:pos=0,11,0:action=escape:dpt=4", lavaResponse.respondToLava(new BlockPos(0, 11, 0), true, false));
    }

    @Test
    void survivalV2ThreatAndSystemHelpersStayStable() {
        UtilitySurvivalZombieSiege zombieSiege = new UtilitySurvivalZombieSiege();
        UtilitySurvivalEndermanPrevention endermanPrevention = new UtilitySurvivalEndermanPrevention();
        UtilitySurvivalPhantomResponse phantomResponse = new UtilitySurvivalPhantomResponse();
        UtilitySurvivalPiglinManagement piglinManagement = new UtilitySurvivalPiglinManagement();
        UtilitySurvivalWardenStealth wardenStealth = new UtilitySurvivalWardenStealth();
        UtilitySurvivalSkillTracker skillTracker = new UtilitySurvivalSkillTracker();
        UtilitySurvivalBriefing briefing = new UtilitySurvivalBriefing();

        skillTracker.addExperience("survive", 150);
        assertEquals("survival:zombie_siege:count=11:action=fortify:center=2,64,2", zombieSiege.handleZombieSiege(11, new BlockPos(2, 64, 2), true));
        assertEquals("survival:enderman:action=safe:pumpkin=true", endermanPrevention.preventEndermanAggro(true, true));
        assertEquals("survival:phantom:count=1:awake=73000:action=sleep_or_cover", phantomResponse.respondToPhantom(1, 1000L, 74000L));
        assertEquals("survival:piglin:gold=true:opened_chest=true:action=deaggro", piglinManagement.managePiglin(true, true));
        assertEquals("survival:warden:distance=12.0:action=crouch_freeze", wardenStealth.activateStealthMode(new BlockPos(12, -55, 0), BlockPos.ORIGIN));
        assertEquals("survival:skill:xp=150:level=1", skillTracker.emitCode());
        assertEquals("survival:briefing:status=survival.briefing.risk:health=8:food=6:torches=4:dimension=the_nether", briefing.generateBriefing(8.0F, 6, java.util.Map.of("torch", 4), "the_nether"));
    }
}
