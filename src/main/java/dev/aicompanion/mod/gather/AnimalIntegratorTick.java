package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class AnimalIntegratorTick {
    static final int SUBSYSTEM_COUNT = 30;
    static final int STAGGER_OFFSET = 3;
    static final double TICK_BUDGET_MS = 2.0D;
    static final int ANIMAL_INTEGRATOR_INTERVAL = 20;

    // --- Original subsystems (owned) ---
    private final AnimalAlertSystem alertSystem = new AnimalAlertSystem();
    private final AnimalDailyRoutine dailyRoutine = new AnimalDailyRoutine();
    private final AnimalCensus animalCensus = new AnimalCensus();
    private final AnimalSystemHealthCheck animalSystemHealthCheck = new AnimalSystemHealthCheck();

    // --- Newly integrated orphaned subsystems (owned) ---
    private final AnimalNightShelter nightShelter = new AnimalNightShelter();
    private final AnimalPredatorDefense predatorDefense = new AnimalPredatorDefense();
    private final AnimalWaterSupplyChecker waterSupplyChecker = new AnimalWaterSupplyChecker();
    private final AnimalBabyProtector babyProtector = new AnimalBabyProtector();
    private final AnimalDeathNotifier deathNotifier = new AnimalDeathNotifier();
    private final AnimalFeedOptimizer feedOptimizer = new AnimalFeedOptimizer();
    private final AnimalComfortScorer comfortScorer = new AnimalComfortScorer();
    private final AnimalHappinessEstimator happinessEstimator = new AnimalHappinessEstimator();
    private final AnimalPastureRotation pastureRotation = new AnimalPastureRotation();
    private final AnimalFlockManager flockManager = new AnimalFlockManager();
    // --- Wave 2 orphaned subsystems ---
    private final AnimalAgeTracker ageTracker = new AnimalAgeTracker();
    private final AnimalBreedingAchievements breedingAchievements = new AnimalBreedingAchievements();
    private final AnimalBreedingQuota breedingQuota = new AnimalBreedingQuota();
    private final AnimalDefenseFormation defenseFormation = new AnimalDefenseFormation();
    private final AnimalEggCollectionRoute eggCollectionRoute = new AnimalEggCollectionRoute();
    private final AnimalEmergencyEvacuation emergencyEvacuation = new AnimalEmergencyEvacuation();
    private final AnimalFeedStorageManager feedStorageManager = new AnimalFeedStorageManager();
    private final AnimalHerdBehavior herdBehavior = new AnimalHerdBehavior();
    private final AnimalHoneyTracker honeyTracker = new AnimalHoneyTracker();
    private final AnimalHusbandrySkill husbandrySkill = new AnimalHusbandrySkill();
    private final AnimalLineageTracker lineageTracker = new AnimalLineageTracker();
    private final AnimalPenCleaner penCleaner = new AnimalPenCleaner();
    private final AnimalProductTracker productTracker = new AnimalProductTracker();
    private final AnimalProductionHistory productionHistory = new AnimalProductionHistory();
    private final AnimalVetCheck vetCheck = new AnimalVetCheck();
    private final AnimalWeatherProtection weatherProtection = new AnimalWeatherProtection();

    // --- Shared subsystem references (set by AnimalTaskController) ---
    private AnimalHealthMonitor healthMonitor;
    private AnimalHealthTracker healthTracker;
    private AnimalEscapeDetector escapeDetector;
    private AnimalAutoFeeder autoFeeder;
    private AnimalBreedingScheduler breedingScheduler;
    private AnimalPenDetector penDetector;
    private AnimalGrowthTracker growthTracker;
    private AnimalProductHarvester productHarvester;
    private AnimalProtectionSystem protectionSystem;
    private AnimalLocationTracker locationTracker;
    private AnimalFoodPreference foodPreference;
    private AnimalPenSecurityChecker penSecurityChecker;

    // --- Stagger state ---
    private final List<String> lastCycleResults = new ArrayList<>();
    private String lastIntegratorEvent = "";

    /**
     * Inject shared subsystem references from AnimalTaskController so the
     * integrator can run passive monitoring using the same instances.
     */
    void initSubsystems(
            AnimalHealthMonitor healthMonitor,
            AnimalHealthTracker healthTracker,
            AnimalEscapeDetector escapeDetector,
            AnimalAutoFeeder autoFeeder,
            AnimalBreedingScheduler breedingScheduler,
            AnimalPenDetector penDetector,
            AnimalGrowthTracker growthTracker,
            AnimalProductHarvester productHarvester,
            AnimalProtectionSystem protectionSystem,
            AnimalLocationTracker locationTracker,
            AnimalFoodPreference foodPreference,
            AnimalPenSecurityChecker penSecurityChecker) {
        this.healthMonitor = healthMonitor;
        this.healthTracker = healthTracker;
        this.escapeDetector = escapeDetector;
        this.autoFeeder = autoFeeder;
        this.breedingScheduler = breedingScheduler;
        this.penDetector = penDetector;
        this.growthTracker = growthTracker;
        this.productHarvester = productHarvester;
        this.protectionSystem = protectionSystem;
        this.locationTracker = locationTracker;
        this.foodPreference = foodPreference;
        this.penSecurityChecker = penSecurityChecker;
    }

    String tick(long currentTick, ServerWorld world) {
        if (Math.floorMod(currentTick, ANIMAL_INTEGRATOR_INTERVAL) != 0L) {
            return "animal:integrator:tick=skip";
        }
        long startNanos = System.nanoTime();
        this.lastCycleResults.clear();

        // --- Phase 0: Original core checks (every cycle) ---
        Map<String, Integer> census = this.animalCensus.conductCensus(world, BlockPos.ORIGIN, AnimalCensus.CENSUS_DEFAULT_RADIUS);
        List<String> routine = dailyRoutine.generateDailyRoutine(List.of("primary"), currentTick);
        int hostiles = alertSystem.checkHostileNearPen(BlockPos.ORIGIN, AnimalAlertSystem.ALERT_HOSTILE_RADIUS, world);
        String grade = this.animalSystemHealthCheck.grade(hostiles == 0, hostiles == 0 ? 100 : 60, 1.0D);

        int totalAnimals = census.values().stream().mapToInt(Integer::intValue).sum();

        // --- Staggered subsystem ticking ---
        // Use cycle index to spread work: each subsystem runs on a specific offset
        // within a 10-cycle window (200 ticks = 10 seconds total rotation)
        int cycleIndex = (int) ((currentTick / ANIMAL_INTEGRATOR_INTERVAL) % 10);

        // Phase 1 (cycle 0): Health monitoring - critical, runs frequently
        if (cycleIndex == 0 || cycleIndex == 5) {
            tickHealthMonitoring(census, totalAnimals);
        }

        // Phase 2 (cycle 1): Escape detection - critical
        if (cycleIndex == 1 || cycleIndex == 6) {
            tickEscapeDetection(census);
        }

        // Phase 3 (cycle 2): Auto-feeding check
        if (cycleIndex == 2) {
            tickAutoFeederCheck(census, currentTick);
        }

        // Phase 4 (cycle 3): Breeding schedule check
        if (cycleIndex == 3) {
            tickBreedingScheduleCheck(census, currentTick);
        }

        // Phase 5 (cycle 4): Pen detection & security
        if (cycleIndex == 4) {
            tickPenSecurityCheck(census, world);
        }

        // Phase 6 (cycle 5 - shared with health): Growth tracking
        if (cycleIndex == 5) {
            tickGrowthTracking(census, currentTick);
        }

        // Phase 7 (cycle 6 - shared with escape): Product harvest readiness
        if (cycleIndex == 6) {
            tickProductHarvestCheck(currentTick);
        }

        // Phase 8 (cycle 7): Protection & predator defense
        if (cycleIndex == 7) {
            tickProtectionCheck(hostiles, world, currentTick);
        }

        // Phase 9 (cycle 8): Location tracking, night shelter, water supply
        if (cycleIndex == 8) {
            tickEnvironmentalChecks(world, currentTick);
        }

        // Phase 10 (cycle 9): Feed optimizer, comfort, happiness, pasture rotation
        if (cycleIndex == 9) {
            tickWelfareChecks(census, currentTick);
        }

        // --- Wave 2: Additional subsystem ticking (less frequent, every 20 cycles = 400 ticks) ---
        int wave2Index = (int) ((currentTick / ANIMAL_INTEGRATOR_INTERVAL) % 20);
        if (wave2Index >= 10) {
            tickWave2Subsystems(wave2Index - 10, census, world, currentTick);
        }

        // Budget guard: if we exceeded tick budget, log a warning
        double elapsedMs = (System.nanoTime() - startNanos) / 1_000_000.0D;
        if (elapsedMs > TICK_BUDGET_MS) {
            AiCompanionMod.LOGGER.debug("AnimalIntegratorTick exceeded budget: {:.2f}ms > {}ms", elapsedMs, TICK_BUDGET_MS);
        }

        String subsystemSummary = this.lastCycleResults.isEmpty() ? "" : ":" + String.join("|", this.lastCycleResults);
        return "animal:integrator:tick=run:hostiles=" + hostiles
            + ":routine=" + routine.size()
            + ":animals=" + totalAnimals
            + ":cycle=" + cycleIndex
            + subsystemSummary;
    }

    // ---- Staggered subsystem tick methods ----

    private void tickHealthMonitoring(Map<String, Integer> census, int totalAnimals) {
        try {
            if (this.healthMonitor == null || this.healthTracker == null) {
                return;
            }
            // Passive health summary using census data
            for (Map.Entry<String, Integer> entry : census.entrySet()) {
                if (entry.getValue() <= 0) {
                    continue;
                }
                // Use healthTracker to produce a status code per animal type
                AnimalHealthTracker.HealthStatus status = this.healthTracker.checkHealth(1.0D);
                this.lastCycleResults.add(this.healthTracker.emitCode(entry.getKey(), status));
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("AnimalIntegrator health monitoring error", e);
        }
    }

    private void tickEscapeDetection(Map<String, Integer> census) {
        try {
            if (this.escapeDetector == null || this.penDetector == null) {
                return;
            }
            for (String animalType : census.keySet()) {
                int count = census.getOrDefault(animalType, 0);
                if (count <= 0) {
                    continue;
                }
                // Check if pen is overcrowded (escape risk factor)
                boolean overcrowded = this.penDetector.isOvercrowded(count, AnimalPenDetector.MAX_PEN_AREA);
                if (overcrowded) {
                    this.lastCycleResults.add(this.escapeDetector.emitCode(animalType, 0, "primary") + ":overcrowded=true");
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("AnimalIntegrator escape detection error", e);
        }
    }

    private void tickAutoFeederCheck(Map<String, Integer> census, long currentTick) {
        try {
            if (this.autoFeeder == null || this.foodPreference == null) {
                return;
            }
            for (Map.Entry<String, Integer> entry : census.entrySet()) {
                if (entry.getValue() <= 0) {
                    continue;
                }
                String animalType = entry.getKey();
                boolean shouldFeed = this.autoFeeder.shouldFeed(animalType, 0L, currentTick);
                if (shouldFeed) {
                    String food = this.autoFeeder.getFeedItem(animalType);
                    this.lastCycleResults.add(this.autoFeeder.emitCode(animalType, food, 0));
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("AnimalIntegrator auto-feeder check error", e);
        }
    }

    private void tickBreedingScheduleCheck(Map<String, Integer> census, long currentTick) {
        try {
            if (this.breedingScheduler == null) {
                return;
            }
            for (Map.Entry<String, Integer> entry : census.entrySet()) {
                String animalType = entry.getKey();
                int count = entry.getValue();
                int deficit = this.breedingScheduler.breedDeficit(animalType, count);
                if (deficit > 0) {
                    long nextBreed = this.breedingScheduler.getNextBreedTime(animalType);
                    this.lastCycleResults.add(this.breedingScheduler.emitCode(animalType, nextBreed));
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("AnimalIntegrator breeding schedule error", e);
        }
    }

    private void tickPenSecurityCheck(Map<String, Integer> census, ServerWorld world) {
        try {
            if (this.penSecurityChecker == null) {
                return;
            }
            int totalAnimals = census.values().stream().mapToInt(Integer::intValue).sum();
            // Passive security assessment
            boolean isNight = world != null && (Math.floorMod(world.getTime(), 24000L) >= 13000L);
            int lightLevel = 15; // default daylight; real value would need block query
            int securityScore = this.penSecurityChecker.checkSecurity(true, true, 0, lightLevel);
            String mobRisk = this.penSecurityChecker.getMobAttackRisk(lightLevel, isNight);
            this.lastCycleResults.add(this.penSecurityChecker.emitCode(securityScore, mobRisk));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("AnimalIntegrator pen security error", e);
        }
    }

    private void tickGrowthTracking(Map<String, Integer> census, long currentTick) {
        try {
            if (this.growthTracker == null) {
                return;
            }
            for (String animalType : census.keySet()) {
                String stage = this.growthTracker.getGrowthStage(false, 0L);
                this.lastCycleResults.add(this.growthTracker.emitCode(animalType, stage, census.getOrDefault(animalType, 0)));
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("AnimalIntegrator growth tracking error", e);
        }
    }

    private void tickProductHarvestCheck(long currentTick) {
        try {
            if (this.productHarvester == null) {
                return;
            }
            // Check harvest readiness for wool, milk, eggs
            for (String product : List.of("wool", "milk", "egg")) {
                boolean ready = this.productHarvester.shouldHarvest(product, 0L, currentTick);
                if (ready) {
                    this.lastCycleResults.add(this.productHarvester.emitHarvestCode(product, 0));
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("AnimalIntegrator product harvest error", e);
        }
    }

    private void tickProtectionCheck(int hostiles, ServerWorld world, long currentTick) {
        try {
            if (this.protectionSystem == null) {
                return;
            }
            boolean threatDetected = this.protectionSystem.detectThreat(hostiles, hostiles > 0 ? 8.0D : Double.POSITIVE_INFINITY);
            if (threatDetected) {
                this.lastCycleResults.add(this.protectionSystem.emitProtectionCode("farm", "hostile"));
                this.lastIntegratorEvent = "animal:integrator:event=threat_detected";
            }
            // Predator defense (orphaned subsystem)
            if (hostiles > 0) {
                String defenseCode = this.predatorDefense.activateDefense("hostile", BlockPos.ORIGIN, BlockPos.ORIGIN);
                this.lastCycleResults.add(defenseCode);
            }
            // Baby protection check (orphaned subsystem)
            List<String> babyThreats = this.babyProtector.prioritizeBabyProtection(
                hostiles > 0 ? List.of("zombie", "skeleton") : List.of(),
                BlockPos.ORIGIN
            );
            if (!babyThreats.isEmpty()) {
                this.lastCycleResults.add(babyThreats.getFirst());
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("AnimalIntegrator protection check error", e);
        }
    }

    private void tickEnvironmentalChecks(ServerWorld world, long currentTick) {
        try {
            // Night shelter check (orphaned subsystem)
            if (world != null) {
                boolean shelterNeeded = this.nightShelter.ensureNightShelter(BlockPos.ORIGIN, world, world.getTime());
                if (shelterNeeded) {
                    this.lastCycleResults.add(this.nightShelter.emitCode(BlockPos.ORIGIN, true));
                }
            }

            // Location tracker passive update
            if (this.locationTracker != null) {
                this.lastCycleResults.add(this.locationTracker.emitCode("farm"));
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("AnimalIntegrator environmental check error", e);
        }
    }

    private void tickWelfareChecks(Map<String, Integer> census, long currentTick) {
        try {
            // Feed optimizer (orphaned subsystem)
            Map<String, Integer> feedPlan = this.feedOptimizer.optimizeFeedDistribution(Map.of(), census);
            this.lastCycleResults.add(this.feedOptimizer.emitCode(feedPlan));

            // Comfort scorer (orphaned subsystem)
            int comfort = this.comfortScorer.calculateComfort(64, 15, true, true);
            this.lastCycleResults.add(this.comfortScorer.emitCode(comfort));

            // Happiness estimator (orphaned subsystem)
            int totalAnimals = census.values().stream().mapToInt(Integer::intValue).sum();
            int happiness = this.happinessEstimator.estimateHappiness(64, totalAnimals, true, true);
            this.lastCycleResults.add(this.happinessEstimator.emitCode(happiness));

            // Pasture rotation (orphaned subsystem)
            List<String> rotation = this.pastureRotation.planPastureRotation(List.of("primary"), totalAnimals);
            if (!rotation.isEmpty()) {
                this.lastCycleResults.add(rotation.getFirst());
            }

            // Flock manager (orphaned subsystem)
            for (Map.Entry<String, Integer> entry : census.entrySet()) {
                String flockStatus = this.flockManager.manageFlockSize(entry.getKey(), entry.getValue(), 8);
                this.lastCycleResults.add(flockStatus);
                break; // one per cycle is enough
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("AnimalIntegrator welfare check error", e);
        }
    }

    // ---- Original helper methods ----

    NbtCompound sanitizeSnapshot(NbtCompound snapshot) {
        NbtCompound safeSnapshot = snapshot == null ? new NbtCompound() : snapshot.copy();
        if (!safeSnapshot.contains("animal_census")) {
            safeSnapshot.put("animal_census", new NbtCompound());
        }
        if (!safeSnapshot.contains("animal_pens")) {
            safeSnapshot.put("animal_pens", new NbtCompound());
        }
        if (!safeSnapshot.contains("event")) {
            safeSnapshot.putString("event", "none");
        }
        return safeSnapshot;
    }

    String emitNbtCode(NbtCompound snapshot) {
        NbtCompound safeSnapshot = sanitizeSnapshot(snapshot);
        return "animal:integrator_nbt:census="
            + safeSnapshot.getCompound("animal_census").getKeys().size()
            + ":pens="
            + safeSnapshot.getCompound("animal_pens").getKeys().size();
    }

    String getLastIntegratorEvent() {
        return this.lastIntegratorEvent;
    }

    // --- Wave 2 subsystem ticking (lower frequency, data-driven) ---
    private void tickWave2Subsystems(int subIndex, Map<String, Integer> census, ServerWorld world, long currentTick) {
        try {
            switch (subIndex) {
                case 0 -> {
                    // Breeding quota check against census
                    try {
                        for (Map.Entry<String, Integer> entry : census.entrySet()) {
                            this.breedingQuota.setQuota(entry.getKey(), Math.max(2, entry.getValue()));
                        }
                    } catch (Exception e) { AiCompanionMod.LOGGER.debug("AnimalBreedingQuota error", e); }
                    // Breeding achievements
                    try {
                        this.breedingAchievements.checkAchievement("census_check", census);
                    } catch (Exception e) { AiCompanionMod.LOGGER.debug("AnimalBreedingAchievements error", e); }
                }
                case 1 -> {
                    // Feed storage status check
                    try {
                        int wheatStock = this.feedStorageManager.checkFeedStock("wheat");
                        int seedStock = this.feedStorageManager.checkFeedStock("seeds");
                        if (wheatStock <= 0 && seedStock <= 0) {
                            this.lastCycleResults.add("animal:feed_storage:low");
                        }
                    } catch (Exception e) { AiCompanionMod.LOGGER.debug("AnimalFeedStorageManager error", e); }
                }
                case 2 -> {
                    // Husbandry skill experience from census
                    try {
                        int totalAnimals = census.values().stream().mapToInt(Integer::intValue).sum();
                        if (totalAnimals > 0) {
                            this.husbandrySkill.addExperience("census_management", totalAnimals);
                        }
                    } catch (Exception e) { AiCompanionMod.LOGGER.debug("AnimalHusbandrySkill error", e); }
                }
                case 3 -> {
                    // Product tracking summary
                    try {
                        for (String animalType : census.keySet()) {
                            this.productTracker.trackProduct(animalType, "passive_check", 0);
                        }
                    } catch (Exception e) { AiCompanionMod.LOGGER.debug("AnimalProductTracker error", e); }
                }
                default -> { }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Wave2 subsystem error at index {}", subIndex, e);
        }
    }
}
