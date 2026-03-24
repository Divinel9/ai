package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.dialogue.AnimalCareAdvice;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;

final class AnimalSubsystemIntegrator extends AbstractSubsystemIntegrator {
    private static final int CYCLE_COUNT = 10;

    private final AnimalAllayManager animalAllayManager = new AnimalAllayManager();
    private final AnimalArmadilloManager animalArmadilloManager = new AnimalArmadilloManager();
    private final AnimalArmorEquipper animalArmorEquipper = new AnimalArmorEquipper();
    private final AnimalAutoFeeder animalAutoFeeder = new AnimalAutoFeeder();
    private final AnimalAxolotlBreeder animalAxolotlBreeder = new AnimalAxolotlBreeder();
    private final AnimalBeeKeeper animalBeeKeeper = new AnimalBeeKeeper();
    private final AnimalBehaviorAnalyzer animalBehaviorAnalyzer = new AnimalBehaviorAnalyzer();
    private final AnimalBlazeRodCollector animalBlazeRodCollector = new AnimalBlazeRodCollector();
    private final AnimalBoneCollector animalBoneCollector = new AnimalBoneCollector();
    private final AnimalBreedCooldownTracker animalBreedCooldownTracker = new AnimalBreedCooldownTracker();
    private final AnimalBreedingHistory animalBreedingHistory = new AnimalBreedingHistory();
    private final AnimalBreedingOptimizer animalBreedingOptimizer = new AnimalBreedingOptimizer();
    private final AnimalCamelManager animalCamelManager = new AnimalCamelManager();
    private final AnimalCareAdvice animalCareAdvice = new AnimalCareAdvice();
    private final AnimalCatManager animalCatManager = new AnimalCatManager();
    private final AnimalChestEquipper animalChestEquipper = new AnimalChestEquipper();
    private final AnimalDietManager animalDietManager = new AnimalDietManager();
    private final AnimalDonkeyBreeder animalDonkeyBreeder = new AnimalDonkeyBreeder();
    private final AnimalDyeManager animalDyeManager = new AnimalDyeManager();
    private final AnimalEggCollector animalEggCollector = new AnimalEggCollector();
    private final AnimalEggRoute animalEggRoute = new AnimalEggRoute();
    private final AnimalEnderPearlCollector animalEnderPearlCollector = new AnimalEnderPearlCollector();
    private final AnimalExoticHandler animalExoticHandler = new AnimalExoticHandler();
    private final AnimalFeatherCollector animalFeatherCollector = new AnimalFeatherCollector();
    private final AnimalFeedingSchedule animalFeedingSchedule = new AnimalFeedingSchedule();
    private final AnimalFoxInteraction animalFoxInteraction = new AnimalFoxInteraction();
    private final AnimalFrogBreeder animalFrogBreeder = new AnimalFrogBreeder();
    private final AnimalGhastTearCollector animalGhastTearCollector = new AnimalGhastTearCollector();
    private final AnimalGoalManager animalGoalManager = new AnimalGoalManager();
    private final AnimalGoatManager animalGoatManager = new AnimalGoatManager();
    private final AnimalGunpowderCollector animalGunpowderCollector = new AnimalGunpowderCollector();
    private final AnimalHealthDashboard animalHealthDashboard = new AnimalHealthDashboard();
    private final AnimalHealthTracker animalHealthTracker = new AnimalHealthTracker();
    private final AnimalHorseBreeder animalHorseBreeder = new AnimalHorseBreeder();
    private final AnimalHorseTrainer animalHorseTrainer = new AnimalHorseTrainer();
    private final AnimalInkSacCollector animalInkSacCollector = new AnimalInkSacCollector();
    private final AnimalIronGolemManager animalIronGolemManager = new AnimalIronGolemManager();
    private final AnimalLlamaBreeder animalLlamaBreeder = new AnimalLlamaBreeder();
    private final AnimalLeadManager animalLeadManager = new AnimalLeadManager();
    private final AnimalLeatherTracker animalLeatherTracker = new AnimalLeatherTracker();
    private final AnimalLocationTracker animalLocationTracker = new AnimalLocationTracker();
    private final AnimalMeatProcessor animalMeatProcessor = new AnimalMeatProcessor();
    private final AnimalMilkCollector animalMilkCollector = new AnimalMilkCollector();
    private final AnimalNameRegistry animalNameRegistry = new AnimalNameRegistry();
    private final AnimalNameTagManager animalNameTagManager = new AnimalNameTagManager();
    private final AnimalOcelotManager animalOcelotManager = new AnimalOcelotManager();
    private final AnimalPandaManager animalPandaManager = new AnimalPandaManager();
    private final AnimalParrotCompanion animalParrotCompanion = new AnimalParrotCompanion();
    private final AnimalLlamaCaravan animalLlamaCaravan = new AnimalLlamaCaravan();
    private final AnimalPhantomMembraneCollector animalPhantomMembraneCollector = new AnimalPhantomMembraneCollector();
    private final AnimalPopulationController animalPopulationController = new AnimalPopulationController();
    private final AnimalProductionOptimizer animalProductionOptimizer = new AnimalProductionOptimizer();
    private final AnimalReportGenerator animalReportGenerator = new AnimalReportGenerator();
    private final AnimalRabbitBreeder animalRabbitBreeder = new AnimalRabbitBreeder();
    private final AnimalRabbitFootCollector animalRabbitFootCollector = new AnimalRabbitFootCollector();
    private final AnimalRidingTrainer animalRidingTrainer = new AnimalRidingTrainer();
    private final AnimalSaddleEquipper animalSaddleEquipper = new AnimalSaddleEquipper();
    private final AnimalShearingOptimizer animalShearingOptimizer = new AnimalShearingOptimizer();
    private final AnimalSlimeBallCollector animalSlimeBallCollector = new AnimalSlimeBallCollector();
    private final AnimalSnifferManager animalSnifferManager = new AnimalSnifferManager();
    private final AnimalStriderManager animalStriderManager = new AnimalStriderManager();
    private final AnimalStringCollector animalStringCollector = new AnimalStringCollector();
    private final AnimalSystemManager animalSystemManager = new AnimalSystemManager();
    private final AnimalTamingController animalTamingController = new AnimalTamingController();
    private final AnimalTurtleScuteCollector animalTurtleScuteCollector = new AnimalTurtleScuteCollector();
    private final AnimalFoodPreference animalFoodPreference = new AnimalFoodPreference();
    private final AnimalWolfCommander animalWolfCommander = new AnimalWolfCommander();
    private final AnimalWoolCollector animalWoolCollector = new AnimalWoolCollector();
    // --- wired orphans ---
    private final AnimalBreedingPairOptimizer animalBreedingPairOptimizer = new AnimalBreedingPairOptimizer();
    private final AnimalLureSystem animalLureSystem = new AnimalLureSystem();
    private final AnimalMilkingSchedule animalMilkingSchedule = new AnimalMilkingSchedule();
    private final AnimalPenBuilder animalPenBuilder = new AnimalPenBuilder();
    private final AnimalPenDesignRecommender animalPenDesignRecommender = new AnimalPenDesignRecommender();
    private final AnimalPenningAutomation animalPenningAutomation = new AnimalPenningAutomation();
    private final AnimalPetLoyalty animalPetLoyalty = new AnimalPetLoyalty();
    private final AnimalProductProcessingChain animalProductProcessingChain = new AnimalProductProcessingChain();
    private final AnimalProductQualityScorer animalProductQualityScorer = new AnimalProductQualityScorer();
    private final AnimalRareEncounterLog animalRareEncounterLog = new AnimalRareEncounterLog();
    private final AnimalSeasonalBreeding animalSeasonalBreeding = new AnimalSeasonalBreeding();
    private final AnimalTransportPathfinder animalTransportPathfinder = new AnimalTransportPathfinder();
    private final AnimalWildMigration animalWildMigration = new AnimalWildMigration();
    private final ChickenAnimalSpecialist chickenAnimalSpecialist = new ChickenAnimalSpecialist();
    private final CowAnimalSpecialist cowAnimalSpecialist = new CowAnimalSpecialist();
    private final HorseAnimalSpecialist horseAnimalSpecialist = new HorseAnimalSpecialist();
    private final LlamaAnimalSpecialist llamaAnimalSpecialist = new LlamaAnimalSpecialist();
    private final PigAnimalSpecialist pigAnimalSpecialist = new PigAnimalSpecialist();
    private final RabbitAnimalSpecialist rabbitAnimalSpecialist = new RabbitAnimalSpecialist();
    private final SheepAnimalSpecialist sheepAnimalSpecialist = new SheepAnimalSpecialist();
    private final TurtleAnimalSpecialist turtleAnimalSpecialist = new TurtleAnimalSpecialist();

    private final List<IntegrationSlot> slots = List.of(
        slot(0, this.animalAllayManager, CYCLE_COUNT),
        slot(1, this.animalArmadilloManager, CYCLE_COUNT),
        slot(2, this.animalArmorEquipper, CYCLE_COUNT),
        slot(3, this.animalAutoFeeder, CYCLE_COUNT),
        slot(4, this.animalAxolotlBreeder, CYCLE_COUNT),
        slot(5, this.animalBeeKeeper, CYCLE_COUNT),
        slot(6, this.animalBehaviorAnalyzer, CYCLE_COUNT),
        slot(7, this.animalBlazeRodCollector, CYCLE_COUNT),
        slot(8, this.animalBoneCollector, CYCLE_COUNT),
        slot(9, this.animalBreedCooldownTracker, CYCLE_COUNT),
        slot(10, this.animalBreedingHistory, CYCLE_COUNT),
        slot(11, this.animalBreedingOptimizer, CYCLE_COUNT),
        slot(12, this.animalCamelManager, CYCLE_COUNT),
        slot(13, this.animalCareAdvice, CYCLE_COUNT),
        slot(14, this.animalCatManager, CYCLE_COUNT),
        slot(15, this.animalChestEquipper, CYCLE_COUNT),
        slot(16, this.animalDietManager, CYCLE_COUNT),
        slot(17, this.animalDonkeyBreeder, CYCLE_COUNT),
        slot(18, this.animalDyeManager, CYCLE_COUNT),
        slot(19, this.animalEggCollector, CYCLE_COUNT),
        slot(20, this.animalEggRoute, CYCLE_COUNT),
        slot(21, this.animalEnderPearlCollector, CYCLE_COUNT),
        slot(22, this.animalExoticHandler, CYCLE_COUNT),
        slot(23, this.animalFeatherCollector, CYCLE_COUNT),
        slot(24, this.animalFeedingSchedule, CYCLE_COUNT),
        slot(25, this.animalFoxInteraction, CYCLE_COUNT),
        slot(26, this.animalFrogBreeder, CYCLE_COUNT),
        slot(27, this.animalGhastTearCollector, CYCLE_COUNT),
        slot(28, this.animalGoalManager, CYCLE_COUNT),
        slot(29, this.animalGoatManager, CYCLE_COUNT),
        slot(30, this.animalGunpowderCollector, CYCLE_COUNT),
        slot(31, this.animalHealthDashboard, CYCLE_COUNT),
        slot(32, this.animalHealthTracker, CYCLE_COUNT),
        slot(33, this.animalHorseBreeder, CYCLE_COUNT),
        slot(34, this.animalHorseTrainer, CYCLE_COUNT),
        slot(35, this.animalInkSacCollector, CYCLE_COUNT),
        slot(36, this.animalIronGolemManager, CYCLE_COUNT),
        slot(37, this.animalLlamaBreeder, CYCLE_COUNT),
        slot(38, this.animalLeadManager, CYCLE_COUNT),
        slot(39, this.animalLeatherTracker, CYCLE_COUNT),
        slot(40, this.animalLocationTracker, CYCLE_COUNT),
        slot(41, this.animalMeatProcessor, CYCLE_COUNT),
        slot(42, this.animalMilkCollector, CYCLE_COUNT),
        slot(43, this.animalNameRegistry, CYCLE_COUNT),
        slot(44, this.animalNameTagManager, CYCLE_COUNT),
        slot(45, this.animalOcelotManager, CYCLE_COUNT),
        slot(46, this.animalPandaManager, CYCLE_COUNT),
        slot(47, this.animalParrotCompanion, CYCLE_COUNT),
        slot(48, this.animalLlamaCaravan, CYCLE_COUNT),
        slot(49, this.animalPhantomMembraneCollector, CYCLE_COUNT),
        slot(50, this.animalPopulationController, CYCLE_COUNT),
        slot(51, this.animalProductionOptimizer, CYCLE_COUNT),
        slot(52, this.animalReportGenerator, CYCLE_COUNT),
        slot(53, this.animalRabbitBreeder, CYCLE_COUNT),
        slot(54, this.animalRabbitFootCollector, CYCLE_COUNT),
        slot(55, this.animalRidingTrainer, CYCLE_COUNT),
        slot(56, this.animalSaddleEquipper, CYCLE_COUNT),
        slot(57, this.animalShearingOptimizer, CYCLE_COUNT),
        slot(58, this.animalSlimeBallCollector, CYCLE_COUNT),
        slot(59, this.animalSnifferManager, CYCLE_COUNT),
        slot(60, this.animalStriderManager, CYCLE_COUNT),
        slot(61, this.animalStringCollector, CYCLE_COUNT),
        slot(62, this.animalSystemManager, CYCLE_COUNT),
        slot(63, this.animalTamingController, CYCLE_COUNT),
        slot(64, this.animalTurtleScuteCollector, CYCLE_COUNT),
        slot(65, this.animalFoodPreference, CYCLE_COUNT),
        slot(66, this.animalWolfCommander, CYCLE_COUNT),
        slot(67, this.animalWoolCollector, CYCLE_COUNT),
        // --- wired orphans ---
        slot(68, this.animalBreedingPairOptimizer, CYCLE_COUNT),
        slot(69, this.animalLureSystem, CYCLE_COUNT),
        slot(70, this.animalMilkingSchedule, CYCLE_COUNT),
        slot(71, this.animalPenBuilder, CYCLE_COUNT),
        slot(72, this.animalPenDesignRecommender, CYCLE_COUNT),
        slot(73, this.animalPenningAutomation, CYCLE_COUNT),
        slot(74, this.animalPetLoyalty, CYCLE_COUNT),
        slot(75, this.animalProductProcessingChain, CYCLE_COUNT),
        slot(76, this.animalProductQualityScorer, CYCLE_COUNT),
        slot(77, this.animalRareEncounterLog, CYCLE_COUNT),
        slot(78, this.animalSeasonalBreeding, CYCLE_COUNT),
        slot(79, this.animalTransportPathfinder, CYCLE_COUNT),
        slot(80, this.animalWildMigration, CYCLE_COUNT),
        slot(81, this.chickenAnimalSpecialist, CYCLE_COUNT),
        slot(82, this.cowAnimalSpecialist, CYCLE_COUNT),
        slot(83, this.horseAnimalSpecialist, CYCLE_COUNT),
        slot(84, this.llamaAnimalSpecialist, CYCLE_COUNT),
        slot(85, this.pigAnimalSpecialist, CYCLE_COUNT),
        slot(86, this.rabbitAnimalSpecialist, CYCLE_COUNT),
        slot(87, this.sheepAnimalSpecialist, CYCLE_COUNT),
        slot(88, this.turtleAnimalSpecialist, CYCLE_COUNT)
    );

    void tick(CompanionEntity companion, long currentTick) {
        tickSlots(this.slots, companion, currentTick, CYCLE_COUNT);
    }
}
