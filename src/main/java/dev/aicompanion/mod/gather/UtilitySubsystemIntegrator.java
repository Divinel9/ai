package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;

final class UtilitySubsystemIntegrator extends AbstractSubsystemIntegrator {
    private static final int CYCLE_COUNT = 10;

    private final UtilityArmorStandPlacer utilityArmorStandPlacer = new UtilityArmorStandPlacer();
    private final UtilityAnvilController utilityAnvilController = new UtilityAnvilController();
    private final UtilityBannerDesigner utilityBannerDesigner = new UtilityBannerDesigner();
    private final UtilityBarrelManager utilityBarrelManager = new UtilityBarrelManager();
    private final UtilityBeaconController utilityBeaconController = new UtilityBeaconController();
    private final UtilityBedManager utilityBedManager = new UtilityBedManager();
    private final UtilityBedColorManager utilityBedColorManager = new UtilityBedColorManager();
    private final UtilityBlastFurnaceManager utilityBlastFurnaceManager = new UtilityBlastFurnaceManager();
    private final UtilityBoatController utilityBoatController = new UtilityBoatController();
    private final UtilityBrewingController utilityBrewingController = new UtilityBrewingController();
    private final UtilityBrushController utilityBrushController = new UtilityBrushController();
    private final UtilityBundleManager utilityBundleManager = new UtilityBundleManager();
    private final UtilityCampfireCooker utilityCampfireCooker = new UtilityCampfireCooker();
    private final UtilityCartographyManager utilityCartographyManager = new UtilityCartographyManager();
    private final UtilityCartographyController utilityCartographyController = new UtilityCartographyController();
    private final UtilityCauldronManager utilityCauldronManager = new UtilityCauldronManager();
    private final UtilityChiseledBookshelfManager utilityChiseledBookshelfManager = new UtilityChiseledBookshelfManager();
    private final UtilityComparatorManager utilityComparatorManager = new UtilityComparatorManager();
    private final UtilityComposerController utilityComposerController = new UtilityComposerController();
    private final UtilityComposterManager utilityComposterManager = new UtilityComposterManager();
    private final UtilityConduitBuilder utilityConduitBuilder = new UtilityConduitBuilder();
    private final UtilityCopperBulbManager utilityCopperBulbManager = new UtilityCopperBulbManager();
    private final UtilityDaylightDetector utilityDaylightDetector = new UtilityDaylightDetector();
    private final UtilityDecoratedPotManager utilityDecoratedPotManager = new UtilityDecoratedPotManager();
    private final UtilityDispenserManager utilityDispenserManager = new UtilityDispenserManager();
    private final UtilityDropperManager utilityDropperManager = new UtilityDropperManager();
    private final UtilityElytraController utilityElytraController = new UtilityElytraController();
    private final UtilityEndCrystalPlacer utilityEndCrystalPlacer = new UtilityEndCrystalPlacer();
    private final UtilityEnderChestManager utilityEnderChestManager = new UtilityEnderChestManager();
    private final UtilityFireChargeShooter utilityFireChargeShooter = new UtilityFireChargeShooter();
    private final UtilityFishingController utilityFishingController = new UtilityFishingController();
    private final UtilityFletchingTableManager utilityFletchingTableManager = new UtilityFletchingTableManager();
    private final UtilityFlowerPotPlacer utilityFlowerPotPlacer = new UtilityFlowerPotPlacer();
    private final UtilityFuelManager utilityFuelManager = new UtilityFuelManager();
    private final UtilityGoatHornPlayer utilityGoatHornPlayer = new UtilityGoatHornPlayer();
    private final UtilityGrindstoneController utilityGrindstoneController = new UtilityGrindstoneController();
    private final UtilityHeavyCoreManager utilityHeavyCoreManager = new UtilityHeavyCoreManager();
    private final UtilityHopperManager utilityHopperManager = new UtilityHopperManager();
    private final UtilityItemFramePlacer utilityItemFramePlacer = new UtilityItemFramePlacer();
    private final UtilityJukeboxManager utilityJukeboxManager = new UtilityJukeboxManager();
    private final UtilityLecternManager utilityLecternManager = new UtilityLecternManager();
    private final UtilityLightSourcePlacer utilityLightSourcePlacer = new UtilityLightSourcePlacer();
    private final UtilityLightingPlanner utilityLightingPlanner = new UtilityLightingPlanner();
    private final UtilityLodestoneManager utilityLodestoneManager = new UtilityLodestoneManager();
    private final UtilityLoomController utilityLoomController = new UtilityLoomController();
    private final UtilityMaceController utilityMaceController = new UtilityMaceController();
    private final UtilityMapExplorer utilityMapExplorer = new UtilityMapExplorer();
    private final UtilityMapManager utilityMapManager = new UtilityMapManager();
    private final UtilityMinecartController utilityMinecartController = new UtilityMinecartController();
    private final UtilityNoteBlockManager utilityNoteBlockManager = new UtilityNoteBlockManager();
    private final UtilityObserverManager utilityObserverManager = new UtilityObserverManager();
    private final UtilityPaintingPlacer utilityPaintingPlacer = new UtilityPaintingPlacer();
    private final UtilityPistonManager utilityPistonManager = new UtilityPistonManager();
    private final UtilityPortalBuilder utilityPortalBuilder = new UtilityPortalBuilder();
    private final UtilityPriorityManager utilityPriorityManager = new UtilityPriorityManager();
    private final UtilityRepeaterManager utilityRepeaterManager = new UtilityRepeaterManager();
    private final UtilityRepairManager utilityRepairManager = new UtilityRepairManager();
    private final UtilityRespawnAnchorManager utilityRespawnAnchorManager = new UtilityRespawnAnchorManager();
    private final UtilityRocketLauncher utilityRocketLauncher = new UtilityRocketLauncher();
    private final UtilityRoutinePlanner utilityRoutinePlanner = new UtilityRoutinePlanner();
    private final UtilitySculkManager utilitySculkManager = new UtilitySculkManager();
    private final UtilityShulkerBoxManager utilityShulkerBoxManager = new UtilityShulkerBoxManager();
    private final UtilityShulkerLoader utilityShulkerLoader = new UtilityShulkerLoader();
    private final UtilitySignWriter utilitySignWriter = new UtilitySignWriter();
    private final UtilitySmithingController utilitySmithingController = new UtilitySmithingController();
    private final UtilitySmokestoneManager utilitySmokestoneManager = new UtilitySmokestoneManager();
    private final UtilitySmokerManager utilitySmokerManager = new UtilitySmokerManager();
    private final UtilitySpawnPointSetter utilitySpawnPointSetter = new UtilitySpawnPointSetter();
    private final UtilitySpyglassController utilitySpyglassController = new UtilitySpyglassController();
    private final UtilityStonecutterController utilityStonecutterController = new UtilityStonecutterController();
    private final UtilitySuspiciousBlockManager utilitySuspiciousBlockManager = new UtilitySuspiciousBlockManager();
    private final UtilityTargetBlockManager utilityTargetBlockManager = new UtilityTargetBlockManager();
    private final UtilityTNTIgniter utilityTNTIgniter = new UtilityTNTIgniter();
    private final UtilityTotemTracker utilityTotemTracker = new UtilityTotemTracker();
    private final UtilityTrialKeyManager utilityTrialKeyManager = new UtilityTrialKeyManager();
    private final UtilityTridentController utilityTridentController = new UtilityTridentController();
    private final UtilityTridentManager utilityTridentManager = new UtilityTridentManager();
    private final UtilityTripwireManager utilityTripwireManager = new UtilityTripwireManager();
    private final UtilityVaultManager utilityVaultManager = new UtilityVaultManager();
    private final UtilityWindChargeController utilityWindChargeController = new UtilityWindChargeController();
    private final UtilityWolfArmorManager utilityWolfArmorManager = new UtilityWolfArmorManager();
    private final UtilityRecoveryCompassTracker utilityRecoveryCompassTracker = new UtilityRecoveryCompassTracker();
    private final UtilityBookshelfPlacer utilityBookshelfPlacer = new UtilityBookshelfPlacer();
    private final UtilitySystemManager utilitySystemManager = new UtilitySystemManager();
    private final UtilityWeeklyPlanner utilityWeeklyPlanner = new UtilityWeeklyPlanner();
    private final UtilityXpController utilityXpController = new UtilityXpController();
    private final UtilityXpManager utilityXpManager = new UtilityXpManager();
    // --- wired orphans ---
    private final UtilityBellAlert utilityBellAlert = new UtilityBellAlert();
    private final UtilityChestSorter utilityChestSorter = new UtilityChestSorter();
    private final UtilityCopperAgingTracker utilityCopperAgingTracker = new UtilityCopperAgingTracker();
    private final UtilityElytraMaintenancePlanner utilityElytraMaintenancePlanner = new UtilityElytraMaintenancePlanner();
    private final UtilityEnchantingController utilityEnchantingController = new UtilityEnchantingController();
    private final UtilityFireworkCrafter utilityFireworkCrafter = new UtilityFireworkCrafter();
    private final UtilityIntegratorTick utilityIntegratorTick = new UtilityIntegratorTick();
    private final UtilityLightningRodPlanner utilityLightningRodPlanner = new UtilityLightningRodPlanner();
    private final UtilityLodestoneWaypoint utilityLodestoneWaypoint = new UtilityLodestoneWaypoint();
    private final UtilityMapWallCreator utilityMapWallCreator = new UtilityMapWallCreator();
    private final UtilityPortalTraveler utilityPortalTraveler = new UtilityPortalTraveler();
    private final UtilityRidingController utilityRidingController = new UtilityRidingController();
    private final UtilitySculkSensorAwareness utilitySculkSensorAwareness = new UtilitySculkSensorAwareness();
    private final UtilityShieldCustomizer utilityShieldCustomizer = new UtilityShieldCustomizer();
    private final UtilityTargetBlockTrainer utilityTargetBlockTrainer = new UtilityTargetBlockTrainer();
    private final UtilityToolDurabilityDashboard utilityToolDurabilityDashboard = new UtilityToolDurabilityDashboard();
    private final UtilityTorchVsLanternDecider utilityTorchVsLanternDecider = new UtilityTorchVsLanternDecider();
    private final UtilityWorkstationUpgradePath utilityWorkstationUpgradePath = new UtilityWorkstationUpgradePath();

    private final List<IntegrationSlot> slots = List.of(
        slot(0, this.utilityArmorStandPlacer, CYCLE_COUNT),
        slot(1, this.utilityAnvilController, CYCLE_COUNT),
        slot(2, this.utilityBannerDesigner, CYCLE_COUNT),
        slot(3, this.utilityBarrelManager, CYCLE_COUNT),
        slot(4, this.utilityBeaconController, CYCLE_COUNT),
        slot(5, this.utilityBedManager, CYCLE_COUNT),
        slot(6, this.utilityBedColorManager, CYCLE_COUNT),
        slot(7, this.utilityBlastFurnaceManager, CYCLE_COUNT),
        slot(8, this.utilityBoatController, CYCLE_COUNT),
        slot(9, this.utilityBrewingController, CYCLE_COUNT),
        slot(10, this.utilityBrushController, CYCLE_COUNT),
        slot(11, this.utilityBundleManager, CYCLE_COUNT),
        slot(12, this.utilityCampfireCooker, CYCLE_COUNT),
        slot(13, this.utilityCartographyManager, CYCLE_COUNT),
        slot(14, this.utilityCartographyController, CYCLE_COUNT),
        slot(15, this.utilityCauldronManager, CYCLE_COUNT),
        slot(16, this.utilityChiseledBookshelfManager, CYCLE_COUNT),
        slot(17, this.utilityComparatorManager, CYCLE_COUNT),
        slot(18, this.utilityComposerController, CYCLE_COUNT),
        slot(19, this.utilityComposterManager, CYCLE_COUNT),
        slot(20, this.utilityConduitBuilder, CYCLE_COUNT),
        slot(21, this.utilityCopperBulbManager, CYCLE_COUNT),
        slot(22, this.utilityDaylightDetector, CYCLE_COUNT),
        slot(23, this.utilityDecoratedPotManager, CYCLE_COUNT),
        slot(24, this.utilityDispenserManager, CYCLE_COUNT),
        slot(25, this.utilityDropperManager, CYCLE_COUNT),
        slot(26, this.utilityElytraController, CYCLE_COUNT),
        slot(27, this.utilityEndCrystalPlacer, CYCLE_COUNT),
        slot(28, this.utilityEnderChestManager, CYCLE_COUNT),
        slot(29, this.utilityFireChargeShooter, CYCLE_COUNT),
        slot(30, this.utilityFishingController, CYCLE_COUNT),
        slot(31, this.utilityFletchingTableManager, CYCLE_COUNT),
        slot(32, this.utilityFlowerPotPlacer, CYCLE_COUNT),
        slot(33, this.utilityFuelManager, CYCLE_COUNT),
        slot(34, this.utilityGoatHornPlayer, CYCLE_COUNT),
        slot(35, this.utilityGrindstoneController, CYCLE_COUNT),
        slot(36, this.utilityHeavyCoreManager, CYCLE_COUNT),
        slot(37, this.utilityHopperManager, CYCLE_COUNT),
        slot(38, this.utilityItemFramePlacer, CYCLE_COUNT),
        slot(39, this.utilityJukeboxManager, CYCLE_COUNT),
        slot(40, this.utilityLecternManager, CYCLE_COUNT),
        slot(41, this.utilityLightSourcePlacer, CYCLE_COUNT),
        slot(42, this.utilityLightingPlanner, CYCLE_COUNT),
        slot(43, this.utilityLodestoneManager, CYCLE_COUNT),
        slot(44, this.utilityLoomController, CYCLE_COUNT),
        slot(45, this.utilityMaceController, CYCLE_COUNT),
        slot(46, this.utilityMapExplorer, CYCLE_COUNT),
        slot(47, this.utilityMapManager, CYCLE_COUNT),
        slot(48, this.utilityMinecartController, CYCLE_COUNT),
        slot(49, this.utilityNoteBlockManager, CYCLE_COUNT),
        slot(50, this.utilityObserverManager, CYCLE_COUNT),
        slot(51, this.utilityPaintingPlacer, CYCLE_COUNT),
        slot(52, this.utilityPistonManager, CYCLE_COUNT),
        slot(53, this.utilityPortalBuilder, CYCLE_COUNT),
        slot(54, this.utilityPriorityManager, CYCLE_COUNT),
        slot(55, this.utilityRepeaterManager, CYCLE_COUNT),
        slot(56, this.utilityRepairManager, CYCLE_COUNT),
        slot(57, this.utilityRespawnAnchorManager, CYCLE_COUNT),
        slot(58, this.utilityRocketLauncher, CYCLE_COUNT),
        slot(59, this.utilityRoutinePlanner, CYCLE_COUNT),
        slot(60, this.utilitySculkManager, CYCLE_COUNT),
        slot(61, this.utilityShulkerBoxManager, CYCLE_COUNT),
        slot(62, this.utilityShulkerLoader, CYCLE_COUNT),
        slot(63, this.utilitySignWriter, CYCLE_COUNT),
        slot(64, this.utilitySmithingController, CYCLE_COUNT),
        slot(65, this.utilitySmokestoneManager, CYCLE_COUNT),
        slot(66, this.utilitySmokerManager, CYCLE_COUNT),
        slot(67, this.utilitySpawnPointSetter, CYCLE_COUNT),
        slot(68, this.utilitySpyglassController, CYCLE_COUNT),
        slot(69, this.utilityStonecutterController, CYCLE_COUNT),
        slot(70, this.utilitySuspiciousBlockManager, CYCLE_COUNT),
        slot(71, this.utilitySystemManager, CYCLE_COUNT),
        slot(72, this.utilityTargetBlockManager, CYCLE_COUNT),
        slot(73, this.utilityTNTIgniter, CYCLE_COUNT),
        slot(74, this.utilityTotemTracker, CYCLE_COUNT),
        slot(75, this.utilityTrialKeyManager, CYCLE_COUNT),
        slot(76, this.utilityTridentController, CYCLE_COUNT),
        slot(77, this.utilityTridentManager, CYCLE_COUNT),
        slot(78, this.utilityTripwireManager, CYCLE_COUNT),
        slot(79, this.utilityVaultManager, CYCLE_COUNT),
        slot(80, this.utilityWeeklyPlanner, CYCLE_COUNT),
        slot(81, this.utilityWindChargeController, CYCLE_COUNT),
        slot(82, this.utilityWolfArmorManager, CYCLE_COUNT),
        slot(83, this.utilityRecoveryCompassTracker, CYCLE_COUNT),
        slot(84, this.utilityBookshelfPlacer, CYCLE_COUNT),
        slot(85, this.utilityXpController, CYCLE_COUNT),
        slot(86, this.utilityXpManager, CYCLE_COUNT),
        // --- wired orphans ---
        slot(87, this.utilityBellAlert, CYCLE_COUNT),
        slot(88, this.utilityChestSorter, CYCLE_COUNT),
        slot(89, this.utilityCopperAgingTracker, CYCLE_COUNT),
        slot(90, this.utilityElytraMaintenancePlanner, CYCLE_COUNT),
        slot(91, this.utilityEnchantingController, CYCLE_COUNT),
        slot(92, this.utilityFireworkCrafter, CYCLE_COUNT),
        slot(93, this.utilityIntegratorTick, CYCLE_COUNT),
        slot(94, this.utilityLightningRodPlanner, CYCLE_COUNT),
        slot(95, this.utilityLodestoneWaypoint, CYCLE_COUNT),
        slot(96, this.utilityMapWallCreator, CYCLE_COUNT),
        slot(97, this.utilityPortalTraveler, CYCLE_COUNT),
        slot(98, this.utilityRidingController, CYCLE_COUNT),
        slot(99, this.utilitySculkSensorAwareness, CYCLE_COUNT),
        slot(100, this.utilityShieldCustomizer, CYCLE_COUNT),
        slot(101, this.utilityTargetBlockTrainer, CYCLE_COUNT),
        slot(102, this.utilityToolDurabilityDashboard, CYCLE_COUNT),
        slot(103, this.utilityTorchVsLanternDecider, CYCLE_COUNT),
        slot(104, this.utilityWorkstationUpgradePath, CYCLE_COUNT)
    );

    void tick(CompanionEntity companion, long currentTick) {
        tickSlots(this.slots, companion, currentTick, CYCLE_COUNT);
    }
}
