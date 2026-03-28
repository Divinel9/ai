package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.automation.HoneyHarvester;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.lang.reflect.Method;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.block.BeehiveBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.CatEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.HorseEntity;
import net.minecraft.entity.passive.LlamaEntity;
import net.minecraft.entity.passive.ParrotEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.DyeItem;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class AnimalTaskController {
    enum AnimalActionState {
        IDLE,
        SCANNING,
        APPROACHING,
        INTERACTING,
        COLLECTING,
        DONE
    }
    record SavedAnimalState(String action, String targetType, UUID targetAnimalId, int progress, long interruptedAtTick) {}

    static final double CULL_THRESHOLD_RATIO = 1.5D;
    static final int MIN_KEEP = 2;
    static final int MAX_ANIMALS_PER_PEN = 10;
    static final int DEFAULT_TARGET = 4;
    static final int FEED_PER_BREED = 2;
    static final int MAX_CONTROLLER_ERRORS = 10;
    static final long ANIMAL_TICK_INTERVAL = 20L;
    static final long EGG_COLLECT_INTERVAL = 200L;
    static final long ANIMAL_HEALTH_CHECK_INTERVAL = 100L;
    static final long ANIMAL_STATS_UPDATE_INTERVAL = 2400L;
    static final long SYSTEM_HEALTH_CHECK_INTERVAL = 6000L;
    static final long ESCAPE_CHECK_INTERVAL = 200L;
    static final double EGG_SCAN_RADIUS = 16.0D;
    static final double WOOL_DROP_COLLECT_RADIUS = 4.0D;
    static final double DEFENSE_SCAN_RADIUS = 16.0D;
    static final double BLOCKS_PER_SECOND = 4.3D;
    static final long TRAVEL_REPORT_INTERVAL = 600L;
    static final double ANIMAL_TRAVEL_HOSTILE_RANGE = 14.0D;
    static final double ANIMAL_TRAVEL_CAUTION_SPEED = 0.85D;
    static final double ANIMAL_TRAVEL_DANGER_SPEED = 0.72D;
    static final String NBT_KEY_ANIMALS = "animal_data";
    static final Map<String, String> ANIMAL_FEED = Map.of(
        "cow", "wheat",
        "sheep", "wheat",
        "pig", "carrot",
        "chicken", "seeds"
    );

    private final InventoryController inventoryController;
    private final AnimalSubsystemIntegrator animalSubIntegrator = new AnimalSubsystemIntegrator();
    private final BreedingOptimizer breedingOptimizer = new BreedingOptimizer();
    private final AnimalStatsDashboard animalStatsDashboard = new AnimalStatsDashboard();
    private final PenDesigner penDesigner = new PenDesigner();
    private final AnimalBreedingScheduler animalBreedingScheduler = new AnimalBreedingScheduler();
    private final AnimalWoolScheduler animalWoolScheduler = new AnimalWoolScheduler();
    private final AnimalMilkScheduler animalMilkScheduler = new AnimalMilkScheduler();
    private final AnimalClassifier animalClassifier = new AnimalClassifier();
    private final AnimalGrowthTracker animalGrowthTracker = new AnimalGrowthTracker();
    private final AnimalEscapeDetector animalEscapeDetector = new AnimalEscapeDetector();
    private final AnimalHealthMonitor animalHealthMonitor = new AnimalHealthMonitor();
    private final AnimalPenDetector animalPenDetector = new AnimalPenDetector();
    private final AnimalTradeAdvisor animalTradeAdvisor = new AnimalTradeAdvisor();
    private final GenerationTracker generationTracker = new GenerationTracker();
    private final AnimalProductHarvester animalProductHarvester = new AnimalProductHarvester();
    private final AnimalProtectionSystem animalProtectionSystem = new AnimalProtectionSystem();
    private final AnimalFestival animalFestival = new AnimalFestival();
    private final HerdManager herdManager = new HerdManager();
    private final FeedStockManager feedStockManager = new FeedStockManager();
    private final FarmReportGenerator farmReportGenerator = new FarmReportGenerator();
    private final AutoSlaughterDecider autoSlaughterDecider = new AutoSlaughterDecider();
    private final AnimalSlaughterDecider animalSlaughterDecider = new AnimalSlaughterDecider();
    private final AnimalHealthTracker animalHealthTracker = new AnimalHealthTracker();
    private final ProductCollector productCollector = new ProductCollector();
    private final AnimalPenLightingManager animalPenLightingManager = new AnimalPenLightingManager();
    private final AnimalPenExpander animalPenExpander = new AnimalPenExpander();
    private final AnimalRelocator animalRelocator = new AnimalRelocator();
    private final AnimalAutoFeeder animalAutoFeeder = new AnimalAutoFeeder();
    private final AnimalPopulationModel animalPopulationModel = new AnimalPopulationModel();
    private final AnimalProductStorage animalProductStorage = new AnimalProductStorage();
    private final AnimalPenSecurityChecker animalPenSecurityChecker = new AnimalPenSecurityChecker();
    private final AnimalJournal animalJournal = new AnimalJournal();
    private final AnimalPipelinePlanner animalPipelinePlanner = new AnimalPipelinePlanner();
    private final AnimalUtilityAnalyzer animalUtilityAnalyzer = new AnimalUtilityAnalyzer();
    private final AnimalSystemCodec animalSystemCodec = new AnimalSystemCodec();
    private final AnimalAlertSystem animalAlertSystem = new AnimalAlertSystem();
    private final AnimalSystemHealthCheck animalSystemHealthCheck = new AnimalSystemHealthCheck();
    private final AnimalSettings animalSettings = new AnimalSettings();
    private final AnimalLearningTracker animalLearningTracker = new AnimalLearningTracker();
    private final AnimalLocationTracker animalLocationTracker = new AnimalLocationTracker();
    private final AnimalReportGenerator animalReportGenerator = new AnimalReportGenerator();
    private final AnimalGoalManager animalGoalManager = new AnimalGoalManager();
    private final AnimalEventBus animalEventBus = new AnimalEventBus();
    private final AnimalSystemManager animalSystemManager = new AnimalSystemManager();
    private final AnimalIntegratorTick animalIntegratorTick = new AnimalIntegratorTick();
    private final AnimalCensus animalCensus = new AnimalCensus();
    private final AnimalBreedCooldownTracker animalBreedCooldownTracker = new AnimalBreedCooldownTracker();
    private final AnimalFoodPreference animalFoodPreference = new AnimalFoodPreference();
    private final Map<String, Long> lastBreedTickByAnimal = new HashMap<>();
    private final Map<String, Long> lastProductHarvestTickByType = new HashMap<>();
    private final Map<String, Integer> targetPopulationByAnimal = new HashMap<>();
    private TradeTaskController tradeTaskController;
    private Map<String, Integer> lastCensusSnapshot = Map.of();
    private long lastCensusTick = Long.MIN_VALUE;
    private int animalFailureCount;
    private double lastTickRuntimeMs;
    private final Map<String, Integer> productTotals = new HashMap<>();
    private final Map<String, String> tamedAnimalKinds = new LinkedHashMap<>();
    private long lastEggCollectTick = Long.MIN_VALUE;
    private long lastStatsUpdateTick = Long.MIN_VALUE;
    private long lastHealthCheckTick = Long.MIN_VALUE;
    private long lastSystemHealthCheckTick = Long.MIN_VALUE;
    private long lastEscapeCheckTick = Long.MIN_VALUE;
    private long lastTravelReportTick = Long.MIN_VALUE;
    private Map<String, Object> cachedAnimalStats = Map.of();
    private String lastAnimalEvent = "";
    private String lastAnimalEmotion = "animal:emotion=calm";
    private AnimalActionState animalActionState = AnimalActionState.IDLE;
    private SavedAnimalState savedAnimalState;

    public AnimalTaskController(InventoryController inventoryController) {
        this.inventoryController = inventoryController;
        this.targetPopulationByAnimal.put("cow", 10);
        this.targetPopulationByAnimal.put("sheep", 8);
        this.targetPopulationByAnimal.put("chicken", 12);
        this.targetPopulationByAnimal.put("pig", 8);
        this.animalIntegratorTick.initSubsystems(
            this.animalHealthMonitor,
            this.animalHealthTracker,
            this.animalEscapeDetector,
            this.animalAutoFeeder,
            this.animalBreedingScheduler,
            this.animalPenDetector,
            this.animalGrowthTracker,
            this.animalProductHarvester,
            this.animalProtectionSystem,
            this.animalLocationTracker,
            this.animalFoodPreference,
            this.animalPenSecurityChecker
        );
    }

    public void setTradeTaskController(TradeTaskController tradeTaskController) {
        this.tradeTaskController = tradeTaskController;
    }

    public boolean startTaming(CompanionEntity companion, String animalType) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return false;
        }
        String normalizedType = animalType == null ? "" : animalType.toLowerCase(java.util.Locale.ROOT);
        String action = switch (normalizedType) {
            case "wolf" -> "tame_wolf";
            case "cat" -> "tame_cat";
            case "horse" -> "tame_horse";
            case "parrot" -> "tame_parrot";
            case "llama" -> "tame_llama";
            default -> "";
        };
        if (action.isBlank()) {
            return false;
        }
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.ANIMALS_ASSIST);
        companion.getBehaviorSettings().setRequestedAnimalAction(action);
        companion.getBehaviorSettings().setRequestedAnimalTarget(normalizedType);
        return true;
    }

    public boolean togglePetPosture(CompanionEntity companion, String animalType, boolean sitting) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return false;
        }
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.ANIMALS_ASSIST);
        companion.getBehaviorSettings().setRequestedAnimalAction(sitting ? "toggle_sit" : "toggle_stand");
        companion.getBehaviorSettings().setRequestedAnimalTarget(animalType == null ? "" : animalType.toLowerCase(java.util.Locale.ROOT));
        return true;
    }

    public boolean summonPet(CompanionEntity companion, String animalType) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return false;
        }
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.ANIMALS_ASSIST);
        companion.getBehaviorSettings().setRequestedAnimalAction("summon_pet");
        companion.getBehaviorSettings().setRequestedAnimalTarget(animalType == null ? "" : animalType.toLowerCase(java.util.Locale.ROOT));
        return true;
    }

    public boolean namePet(CompanionEntity companion, String animalType, String petName) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return false;
        }
        String normalizedType = animalType == null ? "" : animalType.toLowerCase(java.util.Locale.ROOT);
        String normalizedName = petName == null || petName.isBlank() ? "pet_" + (normalizedType.isBlank() ? "animal" : normalizedType) : petName.trim();
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.ANIMALS_ASSIST);
        companion.getBehaviorSettings().setRequestedAnimalAction("name_pet");
        companion.getBehaviorSettings().setRequestedAnimalTarget(normalizedType + ":name=" + normalizedName);
        return true;
    }

    public void tickPetRuntime(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null || this.tamedAnimalKinds.isEmpty()) {
            return;
        }
        long currentTick = Math.max(0L, companion.getWorld().getTime());
        int nearbyHostiles = companion.getWorld()
            .getEntitiesByClass(net.minecraft.entity.mob.HostileEntity.class, companion.getBoundingBox().expand(16.0D), entity -> entity.isAlive())
            .size();
        List<String> missingPets = new java.util.ArrayList<>();
        for (Map.Entry<String, String> entry : new java.util.ArrayList<>(this.tamedAnimalKinds.entrySet())) {
            net.minecraft.entity.Entity entity = resolveTrackedPet(companion, entry.getKey());
            if (!(entity instanceof AnimalEntity animal) || !animal.isAlive()) {
                missingPets.add(entry.getKey());
                continue;
            }
            if (animal.squaredDistanceTo(companion) > 144.0D) {
                animal.refreshPositionAndAngles(companion.getX(), companion.getY(), companion.getZ(), animal.getYaw(), animal.getPitch());
                recordAnimalEvent("summon", entry.getValue());
            }
            if (animal.getMaxHealth() > 0.0D && animal.getHealth() / animal.getMaxHealth() < 0.5D) {
                feedTrackedPet(companion, animal, entry.getValue(), currentTick);
            }
            if (nearbyHostiles > 0 && companion.getTarget() instanceof net.minecraft.entity.mob.HostileEntity hostile && animal instanceof WolfEntity wolf) {
                wolf.setTarget(hostile);
            }
        }
        if (!missingPets.isEmpty()) {
            for (String missingId : missingPets) {
                String type = this.tamedAnimalKinds.remove(missingId);
                String summary = "animal:pet_died:type=" + blankToDash(type);
                this.lastAnimalEvent = summary;
                companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
                updateAnimalDialogueReply(companion, "tame.pet_died", "dialogue:tame:pet_died");
                companion.getMemorySystem().record(MemoryEventType.OBSERVATION, summary, 3, currentTick, companion.getBlockPos());
            }
        }
    }

    public void tick(CompanionEntity companion) {
        long startedAt = System.nanoTime();
        try {
            if (companion == null || companion.getWorld() == null || companion.getBehaviorSettings() == null) {
                return;
            }
            long currentTick = Math.max(0L, companion.getWorld().getTime());
            try {
                this.animalSubIntegrator.tick(companion, currentTick);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[AnimalTaskController] Swallowed exception", e);
            }
            if (this.animalFailureCount >= MAX_CONTROLLER_ERRORS) {
                return;
            }
            tickInternal(companion);
            if (this.animalFailureCount > 0) {
                this.animalFailureCount--;
            }
        } catch (Exception exception) {
            this.animalFailureCount++;
            companion.getBehaviorSettings().setLastWorkCycleSummary("animal:tick:error");
            AiCompanionMod.LOGGER.warn("Animal tick failure count={}", this.animalFailureCount, exception);
        } finally {
            this.lastTickRuntimeMs = Math.max(0.0D, (double) (System.nanoTime() - startedAt) / 1_000_000.0D);
        }
    }

    private void tickInternal(CompanionEntity companion) {
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.ANIMALS_ASSIST) {
            return;
        }
        long currentTick = Math.max(0L, companion.getWorld().getTime());
        if (handlePlayerCommandInterrupt(companion, currentTick)) {
            return;
        }

        if (companion.getBehaviorSettings().getRequestedAnimalTarget().isBlank()) {
            String preferred = preferredAnimalTarget(companion);
            if (!preferred.isBlank()) {
                companion.getBehaviorSettings().setRequestedAnimalTarget(preferred);
            }
        }

        String action = companion.getBehaviorSettings().getRequestedAnimalAction();
        if ("feed_animals".equals(action)) {
            tickFeedAnimals(companion);
            return;
        }
        if ("breed_animals".equals(action)) {
            tickBreedAnimals(companion);
            return;
        }
        if ("shear_sheep".equals(action)) {
            tickShearSheep(companion);
            return;
        }
        if ("milk_cow".equals(action)) {
            tickMilkCow(companion);
            return;
        }
        if ("collect_eggs".equals(action)) {
            tickCollectEggs(companion);
            return;
        }
        if ("hatch_eggs".equals(action)) {
            tickHatchEggs(companion);
            return;
        }
        if ("dye_sheep".equals(action)) {
            tickDyeSheep(companion);
            return;
        }
        if ("harvest_honey".equals(action)) {
            tickHarvestHoney(companion);
            return;
        }
        if ("slaughter_animals".equals(action)) {
            tickSlaughterAnimals(companion);
            return;
        }
        if ("lure_animals".equals(action)) {
            tickLureAnimals(companion);
            return;
        }
        if ("tame_wolf".equals(action)) {
            tickTameWolf(companion);
            return;
        }
        if ("tame_cat".equals(action)) {
            tickTameCat(companion);
            return;
        }
        if ("tame_horse".equals(action)) {
            tickTameHorse(companion);
            return;
        }
        if ("tame_parrot".equals(action)) {
            tickTameParrot(companion);
            return;
        }
        if ("tame_llama".equals(action)) {
            tickTameLlama(companion);
            return;
        }
        if ("name_pet".equals(action)) {
            tickNamePet(companion);
            return;
        }
        if ("toggle_sit".equals(action)) {
            tickTogglePetPosture(companion, true);
            return;
        }
        if ("toggle_stand".equals(action)) {
            tickTogglePetPosture(companion, false);
            return;
        }
        if ("heal_pet".equals(action)) {
            tickHealPet(companion);
            return;
        }
        if ("summon_pet".equals(action)) {
            tickSummonPet(companion);
            return;
        }
        String loopStatus = runAnimalLoop(companion);
        Map<String, Integer> censusSnapshot = censusSnapshot(companion);
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            firstNonBlank(
                loopStatus,
                notifyTradeController(),
                visibleCensusStatus(companion),
                currentCensusStatus(censusSnapshot),
                this.animalIntegratorTick.tick(
                    companion.getWorld().getTime(),
                    companion.getWorld() instanceof ServerWorld world ? world : null
                )
            )
        );
        clear(companion);
    }

    private boolean handlePlayerCommandInterrupt(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return false;
        }
        if (shouldInterruptForPlayerCommand(companion, currentTick)) {
            interruptAnimalTask(companion, currentTick);
            return true;
        }
        if (this.savedAnimalState != null
            && !companion.getBehaviorSettings().hasRecentPlayerCommandHold(currentTick)
            && companion.getBehaviorSettings().getRequestedAnimalAction().isBlank()) {
            return resumeInterruptedAnimalTask(companion, currentTick);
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
        return !companion.getBehaviorSettings().getRequestedAnimalAction().isBlank()
            || this.animalActionState != AnimalActionState.IDLE;
    }

    private void interruptAnimalTask(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return;
        }
        if (this.savedAnimalState == null && !companion.getBehaviorSettings().getRequestedAnimalAction().isBlank()) {
            AnimalEntity targetAnimal = findNearbyAnimals(companion, companion.getBehaviorSettings().getRequestedAnimalTarget()).stream().findFirst().orElse(null);
            this.savedAnimalState = new SavedAnimalState(
                companion.getBehaviorSettings().getRequestedAnimalAction(),
                companion.getBehaviorSettings().getRequestedAnimalTarget(),
                targetAnimal == null ? null : targetAnimal.getUuid(),
                this.animalActionState.ordinal(),
                currentTick
            );
        }
        companion.getNavigation().stop();
        companion.getBehaviorSettings().setRequestedAnimalAction("");
        companion.getBehaviorSettings().setRequestedAnimalTarget("");
        if (this.savedAnimalState != null) {
            String targetId = this.savedAnimalState.targetAnimalId() == null ? "none" : this.savedAnimalState.targetAnimalId().toString();
            String summary = "animal:interrupt:action=" + blankToDash(this.savedAnimalState.action())
                + ":state=" + this.animalActionState.name().toLowerCase(java.util.Locale.ROOT)
                + ":progress=" + Math.max(0, this.savedAnimalState.progress())
                + ":target=" + targetId;
            companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, summary, "interrupted", currentTick);
            companion.getMemorySystem().record(MemoryEventType.OBSERVATION, summary, 1, currentTick, companion.getBlockPos());
        }
    }

    private boolean resumeInterruptedAnimalTask(CompanionEntity companion, long currentTick) {
        if (companion == null || this.savedAnimalState == null) {
            return false;
        }
        AnimalEntity targetAnimal = findSavedAnimalTarget(companion, this.savedAnimalState);
        if (targetAnimal == null) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("animal:resume:cancelled:target_missing");
            this.savedAnimalState = null;
            return true;
        }
        double moveSpeed = "lure_animals".equals(this.savedAnimalState.action()) ? 0.6D : 1.0D;
        if (companion.squaredDistanceTo(targetAnimal) > 9.0D) {
            if (!startAnimalTravel(companion, targetAnimal, blankToDash(this.savedAnimalState.action()), moveSpeed)) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("animal:resume:blocked:target=" + targetAnimal.getUuid());
                this.savedAnimalState = null;
            }
            return true;
        }
        companion.getBehaviorSettings().setRequestedAnimalAction(this.savedAnimalState.action());
        companion.getBehaviorSettings().setRequestedAnimalTarget(blankToDash(this.savedAnimalState.targetType()).equals("-") ? animalTypeKey(targetAnimal) : this.savedAnimalState.targetType());
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            "animal:resume:action=" + blankToDash(this.savedAnimalState.action())
                + ":progress=" + Math.max(0, this.savedAnimalState.progress())
                + ":target=" + targetAnimal.getUuid()
        );
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, companion.getBehaviorSettings().getLastWorkCycleSummary(), 1, currentTick, targetAnimal.getBlockPos());
        this.savedAnimalState = null;
        return true;
    }

    private AnimalEntity findSavedAnimalTarget(CompanionEntity companion, SavedAnimalState state) {
        if (companion == null || state == null || companion.getWorld() == null) {
            return null;
        }
        if (state.targetAnimalId() != null) {
            AnimalEntity exact = companion.getWorld()
                .getEntitiesByClass(
                    AnimalEntity.class,
                    companion.getBoundingBox().expand(32.0D),
                    animal -> animal.isAlive() && state.targetAnimalId().equals(animal.getUuid()))
                .stream()
                .findFirst()
                .orElse(null);
            if (exact != null) {
                return exact;
            }
        }
        return findNearbyAnimals(companion, state.targetType()).stream().findFirst().orElse(null);
    }

    public Map<String, Object> getAnimalStats(long currentTick) {
        long resolvedTick = Math.max(0L, currentTick);
        if (this.cachedAnimalStats.isEmpty() || resolvedTick - this.lastStatsUpdateTick >= ANIMAL_STATS_UPDATE_INTERVAL) {
            this.lastStatsUpdateTick = resolvedTick;
            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("census", new LinkedHashMap<>(this.lastCensusSnapshot));
            stats.put("targets", new LinkedHashMap<>(this.targetPopulationByAnimal));
            stats.put("products", new LinkedHashMap<>(this.productTotals));
            stats.put("tracked_products", trackedProductStock());
            stats.put("errors", this.animalFailureCount);
            stats.put("last_event", this.lastAnimalEvent.isBlank() ? "animal:event:type=none" : this.lastAnimalEvent);
            stats.put("updated_at", resolvedTick);
            this.cachedAnimalStats = Map.copyOf(stats);
        }
        return this.cachedAnimalStats;
    }

    public Map<String, String> getAnimalContextForDialogue() {
        Map<String, String> context = new LinkedHashMap<>();
        context.put("state", "animal:state=" + (this.animalFailureCount > 0 ? "degraded" : "stable"));
        context.put("census", currentCensusStatus(this.lastCensusSnapshot).isBlank() ? "animal:census:empty" : currentCensusStatus(this.lastCensusSnapshot));
        context.put("event", this.lastAnimalEvent.isBlank() ? "animal:event:type=none" : this.lastAnimalEvent);
        context.put("emotion", this.lastAnimalEmotion);
        context.put("products", "animal:products:tracked=" + trackedProductStock());
        context.put("health", this.animalFailureCount >= 3 ? "animal:health:state=watch" : "animal:health:state=healthy");
        return context;
    }

    public void writeAnimalNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtCompound animalNbt = new NbtCompound();
        animalNbt.putLong("LastCensusTick", this.lastCensusTick);
        animalNbt.putLong("LastEggCollectTick", this.lastEggCollectTick);
        animalNbt.putInt("FailureCount", this.animalFailureCount);
        animalNbt.putString("LastEvent", this.lastAnimalEvent);
        animalNbt.putString("LastEmotion", this.lastAnimalEmotion);
        NbtCompound censusNbt = new NbtCompound();
        for (Map.Entry<String, Integer> entry : this.lastCensusSnapshot.entrySet()) {
            censusNbt.putInt(entry.getKey(), Math.max(0, entry.getValue()));
        }
        animalNbt.put("Census", censusNbt);
        NbtCompound productNbt = new NbtCompound();
        for (Map.Entry<String, Integer> entry : this.productTotals.entrySet()) {
            productNbt.putInt(entry.getKey(), Math.max(0, entry.getValue()));
        }
        animalNbt.put("Products", productNbt);
        NbtList tamedList = new NbtList();
        for (Map.Entry<String, String> entry : this.tamedAnimalKinds.entrySet()) {
            NbtCompound tameNbt = new NbtCompound();
            tameNbt.putString("Id", entry.getKey());
            tameNbt.putString("Kind", entry.getValue());
            tamedList.add(tameNbt);
        }
        animalNbt.put("Tamed", tamedList);
        nbt.put(NBT_KEY_ANIMALS, animalNbt);
    }

    public void readAnimalNbt(NbtCompound nbt) {
        this.lastCensusTick = Long.MIN_VALUE;
        this.lastEggCollectTick = Long.MIN_VALUE;
        this.animalFailureCount = 0;
        this.lastAnimalEvent = "";
        this.lastAnimalEmotion = "animal:emotion=calm";
        this.lastCensusSnapshot = Map.of();
        this.productTotals.clear();
        this.tamedAnimalKinds.clear();
        if (nbt == null || !nbt.contains(NBT_KEY_ANIMALS)) {
            return;
        }
        NbtCompound animalNbt = nbt.getCompound(NBT_KEY_ANIMALS);
        this.lastCensusTick = animalNbt.getLong("LastCensusTick");
        this.lastEggCollectTick = animalNbt.getLong("LastEggCollectTick");
        this.animalFailureCount = animalNbt.getInt("FailureCount");
        this.lastAnimalEvent = animalNbt.getString("LastEvent");
        this.lastAnimalEmotion = animalNbt.getString("LastEmotion");
        NbtCompound censusNbt = animalNbt.getCompound("Census");
        Map<String, Integer> census = new LinkedHashMap<>();
        for (String key : censusNbt.getKeys()) {
            census.put(key, censusNbt.getInt(key));
        }
        this.lastCensusSnapshot = Map.copyOf(census);
        NbtCompound productNbt = animalNbt.getCompound("Products");
        for (String key : productNbt.getKeys()) {
            this.productTotals.put(key, productNbt.getInt(key));
        }
        NbtList tamedList = animalNbt.getList("Tamed", NbtElement.COMPOUND_TYPE);
        for (NbtElement element : tamedList) {
            NbtCompound tameNbt = (NbtCompound) element;
            String id = tameNbt.getString("Id");
            String kind = tameNbt.getString("Kind");
            if (!id.isBlank() && !kind.isBlank()) {
                this.tamedAnimalKinds.put(id, kind);
            }
        }
    }

    public void setTargetCount(String animalType, int target) {
        if (animalType == null || animalType.isBlank()) {
            return;
        }
        this.targetPopulationByAnimal.put(animalType.toLowerCase(java.util.Locale.ROOT), Math.max(0, target));
        this.animalSettings.setTarget(animalType, target);
    }

    String receiveFeedCropSignal(Map<String, Integer> cropInventory) {
        Map<String, Integer> safeInventory = cropInventory == null ? Map.of() : cropInventory;
        int available = safeInventory.getOrDefault("wheat", 0)
            + safeInventory.getOrDefault("carrot", 0)
            + safeInventory.getOrDefault("potato", 0);
        int target = this.targetPopulationByAnimal.values().stream().mapToInt(Integer::intValue).sum();
        int need = Math.max(0, target - available);
        return "animal:feed_signal:available=" + available + ":need=" + need;
    }

    int trackedProductStock() {
        return totalTrackedProducts();
    }

    int currentErrorCount() {
        return Math.max(0, this.animalFailureCount);
    }

    double lastTickRuntimeMs() {
        return this.lastTickRuntimeMs;
    }

    String emitIntegrationStatus() {
        int species = (int) this.lastCensusSnapshot.keySet().stream()
            .filter(key -> !key.endsWith("_baby") && !key.endsWith("_adult"))
            .count();
        return "animal:system:products="
            + trackedProductStock()
            + ":targets="
            + this.targetPopulationByAnimal.size()
            + ":species="
            + species
            + ":total="
            + this.animalCensus.totalAnimals(this.lastCensusSnapshot);
    }

    private void tickFeedAnimals(CompanionEntity companion) {
        this.animalActionState = AnimalActionState.SCANNING;
        AnimalEntity animal = findNearbyAnimals(companion, companion.getBehaviorSettings().getRequestedAnimalTarget()).stream().findFirst().orElse(null);
        if (animal == null) {
            fail(companion, "animal:feed:no_target");
            clear(companion);
            return;
        }

        if (companion.squaredDistanceTo(animal) > 9.0D) {
            this.animalActionState = AnimalActionState.APPROACHING;
            if (!startAnimalTravel(companion, animal, "feed_animals", 1.0D)) {
                fail(companion, "animal:travel:feed_animals:blocked");
                clear(companion);
            }
            return;
        }

        if (animal.getBreedingAge() > 0) {
            fail(companion, breedingCooldownStatusCode(animalTypeKey(animal), animal.getBreedingAge()));
            clear(companion);
            return;
        }
        if (animal.isBaby()) {
            fail(companion, "animal:feed:target_is_baby");
            clear(companion);
            return;
        }
        ItemStack food = this.inventoryController.extractAnimalBreedingFood(animal);
        if (food.isEmpty()) {
            fail(companion, "animal:feed:no_food");
            clear(companion);
            return;
        }
        companion.swingHand(Hand.MAIN_HAND);
        animal.lovePlayer(null);
        if (!didFeedAnimal(animal)) {
            this.inventoryController.returnStack(food);
            fail(companion, "animal:feed:not_fed");
            clear(companion);
            return;
        }
        this.animalActionState = AnimalActionState.INTERACTING;

        String animalKey = animalTypeKey(animal);
        this.animalLearningTracker.record(animalKey, true);
        this.animalLocationTracker.update(animalKey, animal.getBlockPos());
        this.animalEventBus.publish("feed", animalKey);
        String summary = this.animalAutoFeeder.emitCode(animalKey, this.animalFoodPreference.getPreferredFood(animalKey), 1);
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, "animal:feed:observed", 3, companion.getWorld().getTime(), animal.getBlockPos());
        companion.getMemorySystem().recordActionOutcome("animal_feed_" + animalKey, true, companion.getWorld().getTime(), animal.getBlockPos(), summary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        updateAnimalDialogueReply(companion, "animal.fed", "dialogue:animal:fed");
        this.animalActionState = AnimalActionState.DONE;
        AiCompanionMod.LOGGER.info("Animal result: fed animal type={}", animal.getType().getTranslationKey());
        clear(companion);
    }

    private void tickBreedAnimals(CompanionEntity companion) {
        this.animalActionState = AnimalActionState.SCANNING;
        List<AnimalEntity> animals = findNearbyAnimals(companion, companion.getBehaviorSettings().getRequestedAnimalTarget());
        if (animals == null || animals.size() < 2) {
            fail(companion, "animal:breed:not_enough_pairs");
            clear(companion);
            return;
        }

        AnimalEntity first = animals.get(0);
        AnimalEntity second = animals.get(1);
        String animalKey = animalTypeKey(first);
        Map<String, Integer> censusSnapshot = censusSnapshot(companion);
        int nearbyHostiles = companion.getWorld().getEntitiesByClass(
            net.minecraft.entity.mob.HostileEntity.class,
            companion.getBoundingBox().expand(10.0D),
            entity -> entity.isAlive()
        ).size();
        boolean threatDetected = this.animalProtectionSystem.detectThreat(nearbyHostiles, nearbyHostiles > 0 ? 8.0D : Double.POSITIVE_INFINITY);
        if (this.animalProtectionSystem.shouldLockGate(threatDetected)) {
            String status = this.animalProtectionSystem.emitProtectionCode(animalKey, "hostile");
            companion.getBehaviorSettings().setLastWorkCycleSummary(status);
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, status);
            updateAnimalDialogueReply(companion, "animal.interrupted_danger", "dialogue:animal:interrupted_danger");
            clear(companion);
            return;
        }
        final int currentCount = Math.max(animals.size(), censusCount(censusSnapshot, animalTypeKey(first)));
        this.animalLearningTracker.record(animalKey, true);
        this.animalLocationTracker.update(animalKey, first.getBlockPos());
        this.animalEventBus.publish("observe", animalKey);
        int targetCount = this.animalSettings.resolveTarget(animalKey, this.targetPopulationByAnimal.getOrDefault(animalKey, DEFAULT_TARGET));
        this.herdManager.updateCount(animalKey, currentCount);
        this.animalBreedingScheduler.setTarget(animalKey, targetCount);
        this.animalBreedCooldownTracker.cleanup(companion.getWorld().getTime());
        this.animalJournal.record(animalKey, "observe");
        List<AnimalEntity> babies = animals.stream().filter(AnimalEntity::isBaby).toList();
        AnimalEntity weakestAnimal = animals.stream().min(Comparator.comparingDouble(AnimalEntity::getHealth)).orElse(first);
        double weakestHealthPct = weakestAnimal.getMaxHealth() <= 0.0D ? 1.0D : weakestAnimal.getHealth() / weakestAnimal.getMaxHealth();
        String classificationStatus = this.animalClassifier.emitCode(animalKey);
        String herdStatus = this.herdManager.emitCode(animalKey);
        String statsStatus = this.animalStatsDashboard.emitDetailedCode(animalKey, currentCount, Math.max(0, currentCount - targetCount), totalTrackedProducts());
        PenDesigner.PenBlueprint penBlueprint = this.penDesigner.designPen(animalKey, targetCount);
        String penDesignStatus = this.penDesigner.emitCode(animalKey, penBlueprint);
        int enclosedBlocks = (int) penBlueprint.blocks().stream().filter(block -> isFenceBlock(block.blockType())).count();
        int perimeter = Math.max(1, (penBlueprint.width() * 2) + (penBlueprint.depth() * 2) - 4);
        int penArea = penBlueprint.width() * penBlueprint.depth();
        String penStatus = this.animalPenDetector.emitCode(
            this.animalPenDetector.detect(first.getBlockPos(), enclosedBlocks, perimeter, penArea)
        );
        int lightLevel = companion.getWorld().getLightLevel(first.getBlockPos());
        String penLightingStatus = this.animalPenLightingManager.emitCode(
            "primary",
            lightLevel,
            this.animalPenLightingManager.torchesNeeded(lightLevel, penArea)
        );
        AnimalPenExpander.ExpansionPlan expansionPlan = this.animalPenExpander.planExpansion(currentCount, penArea);
        String penExpansionStatus = this.animalPenExpander.emitCode(expansionPlan);
        String babyGrowthStatus = babies.isEmpty()
            ? ""
            : this.animalGrowthTracker.emitCode(animalKey, this.animalGrowthTracker.getTimeToAdult(true, 0L));
        int escapedCount = this.animalEscapeDetector.detectEscapedCount(
            animals.stream().map(AnimalEntity::getBlockPos).toList(),
            first.getBlockPos(),
            Math.max(4, Math.max(penBlueprint.width(), penBlueprint.depth()))
        );
        String escapedStatus = escapedCount > 0 ? this.animalEscapeDetector.emitCode(animalKey, escapedCount, "primary") : "";
        String relocateStatus = escapedCount > 0
            ? this.animalRelocator.emitCode(animalKey, "primary", "overflow", Math.max(penBlueprint.width(), penBlueprint.depth()))
            : "";
        String tradeAdviceStatus = this.animalTradeAdvisor.emitCode(animalKey);
        String patrolStatus = this.animalProtectionSystem.patrolPriorityCode(animalKey, threatDetected);
        String specialistStatus = specialistStatus(animalKey, currentCount);
        int availableFeed = countFeedInventory(animalKey);
        int deliveredFeed = this.animalAutoFeeder.deliveredCount(availableFeed, currentCount);
        String autoFeederStatus = this.animalAutoFeeder.emitCode(feedItemForAnimal(animalKey), deliveredFeed);
        int predictedPopulation = this.animalPopulationModel.predictPopulation(animalKey, currentCount, 12000);
        String populationPredictionStatus = this.animalPopulationModel.emitCode(animalKey, predictedPopulation, 12000);
        int penSecurityScore = this.animalPenSecurityChecker.score(
            enclosedBlocks >= perimeter,
            !this.animalPenLightingManager.needsLighting(lightLevel),
            escapedCount == 0
        );
        String penSecurityStatus = this.animalPenSecurityChecker.emitCode("primary", penSecurityScore);
        String journalStatus = this.animalJournal.emitCode();
        String pipelineStatus = pipelineStatus(animalKey, deliveredFeed, currentCount, targetCount);
        String utilityStatus = utilityStatus(animalKey, currentCount, availableFeed, penSecurityScore, escapedCount, penArea);
        String goalStatus = this.animalGoalManager.emitCode(animalKey, currentCount, targetCount);
        String settingsStatus = this.animalSettings.emitCode(animalKey, targetCount);
        String learningStatus = this.animalLearningTracker.emitCode(animalKey);
        String locationStatus = this.animalLocationTracker.emitCode(animalKey);
        String reportStatus = this.animalReportGenerator.emitCode(Map.of(animalKey, currentCount), Map.of(animalKey, targetCount));
        String eventBusStatus = this.animalEventBus.emitCode();
        String systemHealthStatus = this.animalSystemHealthCheck.emitCode(
            animalKey,
            this.animalSystemHealthCheck.grade(feedStatusPreviewSufficient(animalKey, currentCount), penSecurityScore, weakestHealthPct)
        );
        NbtCompound systemSnapshot = this.animalSystemCodec.encode(Map.of(animalKey, currentCount), Map.of(animalKey, targetCount), this.animalEventBus.latest());
        String codecStatus = this.animalSystemCodec.emitCode(systemSnapshot);
        String systemManagerStatus = this.animalSystemManager.emitCode(animalKey, systemHealthStatus, goalStatus, reportStatus, eventBusStatus);
        AnimalHealthTracker.HealthStatus healthStatus = this.animalHealthTracker.checkHealth(
            first.getMaxHealth() <= 0.0D ? 1.0D : first.getHealth() / first.getMaxHealth()
        );
        if (this.animalHealthMonitor.isLowHealth(weakestHealthPct)) {
            String status = this.animalHealthMonitor.emitCode(animalKey, weakestHealthPct, weakestAnimal.getBlockPos());
            companion.getBehaviorSettings().setLastWorkCycleSummary(status);
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, status);
            clear(companion);
            return;
        }
        if (healthStatus != AnimalHealthTracker.HealthStatus.HEALTHY) {
            String status = this.animalHealthTracker.emitCode(animalKey, healthStatus);
            companion.getBehaviorSettings().setLastWorkCycleSummary(status);
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, status);
            clear(companion);
            return;
        }
        FeedStockManager.FeedStatus feedStatus = this.feedStockManager.checkFeedStock(
            animalKey,
            currentCount,
            Map.of(
                "wheat", this.inventoryController.countMatchingTarget("wheat"),
                "carrot", this.inventoryController.countMatchingTarget("carrot"),
                "wheat_seeds", this.inventoryController.countMatchingTarget("wheat_seeds")
            )
        );
        long feedShortageTicks = this.feedStockManager.predictFeedShortage(animalKey, feedStatus.available(), currentCount);
        if (!feedStatus.sufficient()) {
            String status = this.feedStockManager.emitPredictionCode(animalKey, feedStatus, feedShortageTicks);
            this.animalEventBus.publish("feed_shortage", animalKey);
            companion.getBehaviorSettings().setLastWorkCycleSummary(status);
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, status);
            clear(companion);
            return;
        }
        if (!escapedStatus.isBlank()) {
            String alertStatus = this.animalSettings.alertsEnabled() ? this.animalAlertSystem.escapeCode(animalKey, escapedCount) : escapedStatus;
            this.animalEventBus.publish("escape", animalKey);
            companion.getBehaviorSettings().setLastWorkCycleSummary(alertStatus);
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, alertStatus);
            clear(companion);
            return;
        }
        if (!this.breedingOptimizer.shouldBreed(animalKey, currentCount, targetCount)) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                babies.isEmpty() ? populationPlannerStatus(animalKey, currentCount, targetCount) : babyGrowthStatus
            );
            clear(companion);
            return;
        }
        if (checkOvercrowding(currentCount).isPresent()) {
            String status = checkOvercrowding(currentCount).orElse(overcrowdingMessage(animalKey, currentCount));
            companion.getBehaviorSettings().setLastWorkCycleSummary(status);
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, status);
            clear(companion);
            return;
        }
        if (this.autoSlaughterDecider.shouldSlaughter(animalKey, currentCount)) {
            int selected = Math.max(
                this.autoSlaughterDecider.selectForSlaughter(animalKey, currentCount, targetCount),
                this.animalSlaughterDecider.selectForSlaughter(animalKey, currentCount, targetCount, feedShortageTicks)
            );
            String status = this.animalSettings.alertsEnabled()
                ? this.animalAlertSystem.slaughterCode(animalKey, selected)
                : this.animalSlaughterDecider.emitCode(animalKey, selected);
            this.animalEventBus.publish("slaughter", animalKey);
            this.animalJournal.record(animalKey, "slaughter");
            companion.getBehaviorSettings().setLastWorkCycleSummary(status);
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, status);
            clear(companion);
            return;
        }
        if (shouldCull(animalKey, currentCount, targetCount)) {
            String status = cullRecommendationStatusCode(animalKey, getCullCount(currentCount, targetCount));
            companion.getBehaviorSettings().setLastWorkCycleSummary(status);
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, status);
            clear(companion);
            return;
        }
        if (first.getBreedingAge() > 0 || second.getBreedingAge() > 0) {
            long remaining = Math.max(first.getBreedingAge(), second.getBreedingAge());
            String status = breedingCooldownStatusCode(animalKey, remaining);
            companion.getBehaviorSettings().setLastWorkCycleSummary(status);
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, status);
            clear(companion);
            return;
        }
        long readyTick = computeBreedingReadyTick(this.lastBreedTickByAnimal.getOrDefault(animalKey, 0L), breedingCooldownTicks());
        if (isBreedingOnCooldown(readyTick, companion.getWorld().getTime())
            || !this.animalBreedCooldownTracker.canBreed(animalKey, companion.getWorld().getTime())
            || !this.animalBreedingScheduler.shouldBreed(animalKey, currentCount, availableFeed, companion.getWorld().getTime())) {
            long nextReady = Math.max(readyTick, companion.getWorld().getTime() + this.animalBreedCooldownTracker.remainingTicks(animalKey, companion.getWorld().getTime()));
            companion.getBehaviorSettings().setLastWorkCycleSummary(this.animalBreedingScheduler.emitCode(animalKey, nextReady));
            clear(companion);
            return;
        }
        if (companion.squaredDistanceTo(first) > 9.0D) {
            this.animalActionState = AnimalActionState.APPROACHING;
            if (!startAnimalTravel(companion, first, "breed_animals", 1.0D)) {
                fail(companion, "animal:travel:breed_animals:blocked");
                clear(companion);
            }
            return;
        }

        ItemStack firstFood = this.inventoryController.extractAnimalBreedingFood(first);
        ItemStack secondFood = this.inventoryController.extractAnimalBreedingFood(second);
        if (firstFood.isEmpty() || secondFood.isEmpty()) {
            if (!firstFood.isEmpty()) {
                this.inventoryController.returnStack(firstFood);
            }
            fail(companion, "animal:breed:no_food");
            clear(companion);
            return;
        }

        companion.swingHand(Hand.MAIN_HAND);
        first.lovePlayer(null);
        companion.swingHand(Hand.MAIN_HAND);
        second.lovePlayer(null);
        if (!didBreedAnimals(first, second)) {
            this.inventoryController.returnStack(firstFood);
            this.inventoryController.returnStack(secondFood);
            fail(companion, "animal:breed:not_ready");
            clear(companion);
            return;
        }
        this.animalActionState = AnimalActionState.INTERACTING;

        String summary = this.animalBreedingScheduler.emitCode(animalKey, companion.getWorld().getTime() + AnimalBreedingScheduler.BREEDING_COOLDOWN_TICKS);
        boolean babyVerified = verifyBreedingResult(companion, first.getBlockPos(), animalKey);
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, "animal:breed:observed", 3, companion.getWorld().getTime(), first.getBlockPos());
        companion.getMemorySystem().recordActionOutcome("animal_breed_" + animalKey, true, companion.getWorld().getTime(), first.getBlockPos(), summary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        this.lastBreedTickByAnimal.put(animalKey, companion.getWorld().getTime());
        this.animalBreedCooldownTracker.recordBreeding(animalKey, companion.getWorld().getTime());
        this.herdManager.updateCount(animalKey, currentCount + 1);
        this.animalJournal.record(animalKey, "breed");
        this.animalLearningTracker.record(animalKey, true);
        this.animalLocationTracker.update(animalKey, first.getBlockPos());
        this.animalEventBus.publish("birth", animalKey);
        this.generationTracker.registerOriginal(animalKey + ":parent_a");
        this.generationTracker.registerOriginal(animalKey + ":parent_b");
        String childId = animalKey + ":child:" + companion.getWorld().getTime();
        this.generationTracker.recordBirth(childId, animalKey + ":parent_a", animalKey + ":parent_b");
        int remainingFeed = this.inventoryController.countMatchingTarget(feedItemForAnimal(animalKey));
        int remainingBreedRounds = calculateBreedCount(animalKey, Map.of(feedItemForAnimal(animalKey), remainingFeed));
        AnimalStatsDashboard.AnimalStats stats = this.animalStatsDashboard.getStats(Map.of(animalKey, currentCount + 1), Map.of());
        int totalProducts = totalTrackedProducts();
        Optional<String> festival = this.animalFestival.checkFestival(currentCount + 1, totalProducts);
        FarmReportGenerator.FarmReport farmReport = this.farmReportGenerator.generate(Map.of(animalKey, currentCount + 1), currentCount + 1);
        long nextBreedTick = this.animalBreedingScheduler.schedule(animalKey, companion.getWorld().getTime());
        String postBreedStatsStatus = this.animalStatsDashboard.emitDetailedCode(animalKey, currentCount + 1, 1, totalProducts);
        String postBreedHerdStatus = this.herdManager.emitCode(animalKey);
        String generationStatus = this.generationTracker.emitCode(childId);
        String postBreedStorageStatus = this.animalProductStorage.emitCode(this.productCollector.getProductForAnimal(animalKey), totalProducts, first.getBlockPos());
        String birthAlertStatus = this.animalSettings.alertsEnabled() ? this.animalAlertSystem.birthCode(animalKey, 1) : "";
        String postGoalStatus = this.animalGoalManager.emitCode(animalKey, currentCount + 1, targetCount);
        String postLearningStatus = this.animalLearningTracker.emitCode(animalKey);
        String postLocationStatus = this.animalLocationTracker.emitCode(animalKey);
        String postEventBusStatus = this.animalEventBus.emitCode();
        String postReportStatus = this.animalReportGenerator.emitCode(Map.of(animalKey, currentCount + 1), Map.of(animalKey, targetCount));
        String postSystemHealthStatus = this.animalSystemHealthCheck.emitCode(
            animalKey,
            this.animalSystemHealthCheck.grade(true, penSecurityScore, weakestHealthPct)
        );
        String postCodecStatus = this.animalSystemCodec.emitCode(
            this.animalSystemCodec.encode(Map.of(animalKey, currentCount + 1), Map.of(animalKey, targetCount), this.animalEventBus.latest())
        );
        String postSystemManagerStatus = this.animalSystemManager.emitCode(animalKey, postSystemHealthStatus, postGoalStatus, postReportStatus, postEventBusStatus);
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            festival.map(type -> this.animalFestival.emitFestivalCode(type, "herd_milestone".equals(type) ? currentCount + 1 : totalProducts))
                .orElse(firstNonBlank(
                    birthAlertStatus,
                    babyVerified ? "animal:breed:verified=baby" : "",
                    remainingBreedRounds > 0 ? breedingRecommendationStatusCode(animalKey, remainingBreedRounds) : "",
                    babyGrowthStatus,
                    postBreedStatsStatus,
                    pipelineStatus,
                    utilityStatus,
                    postSystemManagerStatus,
                    postSystemHealthStatus,
                    postGoalStatus,
                    settingsStatus,
                    postLearningStatus,
                    postLocationStatus,
                    postEventBusStatus,
                    postCodecStatus,
                    postReportStatus,
                    postBreedStorageStatus,
                    journalStatus,
                    generationStatus,
                    postBreedHerdStatus,
                    penSecurityStatus,
                    penLightingStatus,
                    penExpansionStatus,
                    penStatus,
                    penDesignStatus,
                    autoFeederStatus,
                    populationPredictionStatus,
                    specialistStatus,
                    relocateStatus,
                    tradeAdviceStatus,
                    patrolStatus,
                    classificationStatus,
                    animalFarmStatusCode(animalKey, penArea, this.animalBreedingScheduler.emitCode(animalKey, nextBreedTick))
                ))
        );
        updateAnimalDialogueReply(companion, "animal.bred", "dialogue:animal:bred");
        this.animalActionState = AnimalActionState.DONE;
        AiCompanionMod.LOGGER.info("Animal result: bred nearby animals type={}", first.getType().getTranslationKey());
        clear(companion);
    }

    private void tickShearSheep(CompanionEntity companion) {
        this.animalActionState = AnimalActionState.SCANNING;
        SheepEntity sheep = companion.getWorld()
            .getEntitiesByClass(SheepEntity.class, companion.getBoundingBox().expand(8.0D), entity -> entity.isAlive() && !entity.isSheared() && !entity.isBaby() && matchesAnimalTarget(entity, companion.getBehaviorSettings().getRequestedAnimalTarget()))
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
        if (sheep == null) {
            fail(companion, "animal:shear:no_target");
            clear(companion);
            return;
        }

        if (companion.squaredDistanceTo(sheep) > 9.0D) {
            this.animalActionState = AnimalActionState.APPROACHING;
            if (!startAnimalTravel(companion, sheep, "shear_sheep", 1.0D)) {
                fail(companion, "animal:travel:shear_sheep:blocked");
                clear(companion);
            }
            return;
        }
        long lastHarvestTick = this.lastProductHarvestTickByType.getOrDefault("wool", Long.MIN_VALUE / 4L);
        if (!this.animalProductHarvester.shouldHarvest("wool", lastHarvestTick, companion.getWorld().getTime())) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                this.animalProductHarvester.cooldownStatusCode("wool", this.animalProductHarvester.remainingTicks("wool", lastHarvestTick, companion.getWorld().getTime()))
            );
            clear(companion);
            return;
        }

        ItemStack shears = this.inventoryController.extractUtilityItem(Items.SHEARS).orElse(ItemStack.EMPTY);
        if (shears.isEmpty()) {
            fail(companion, "animal:shear:no_tool");
            clear(companion);
            return;
        }

        companion.swingHand(Hand.MAIN_HAND);
        int woolBefore = this.inventoryController.countMatchingTarget("wool");
        if (companion.getWorld() instanceof ServerWorld serverWorld) {
            sheep.sheared(serverWorld, SoundCategory.NEUTRAL, shears);
        }
        this.inventoryController.returnStack(shears);
        if (!didShearSheep(sheep)) {
            fail(companion, "animal:shear:unchanged");
            clear(companion);
            return;
        }
        this.animalActionState = AnimalActionState.INTERACTING;
        int collectedDrops = collectNearbyDrops(companion, sheep.getBlockPos(), WOOL_DROP_COLLECT_RADIUS);
        int collectedWool = Math.max(0, this.inventoryController.countMatchingTarget("wool") - woolBefore);
        if (collectedWool > 0) {
            recordProduct("wool", collectedWool);
        }
        this.animalActionState = AnimalActionState.COLLECTING;

        String summary = this.animalWoolScheduler.emitCode(
            this.animalWoolScheduler.scheduleWoolCollection(1, companion.getWorld().getTime(), companion.getWorld().getTime())
        );
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, "animal:shear:observed", 3, companion.getWorld().getTime(), sheep.getBlockPos());
        companion.getMemorySystem().recordActionOutcome("animal_shear_sheep", true, companion.getWorld().getTime(), sheep.getBlockPos(), summary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        this.lastProductHarvestTickByType.put("wool", companion.getWorld().getTime());
        this.animalJournal.record("sheep", "shear");
        this.animalLearningTracker.record("sheep", true);
        this.animalLocationTracker.update("sheep", sheep.getBlockPos());
        this.animalEventBus.publish("shear", "sheep");
        int totalProducts = totalTrackedProducts();
        FarmReportGenerator.FarmReport farmReport = this.farmReportGenerator.generate(Map.of("sheep", 1), 1);
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            this.animalFestival.checkFestival(0, totalProducts)
                .map(type -> this.animalFestival.emitFestivalCode(type, totalProducts))
                .orElse(firstNonBlank(
                    collectedDrops > 0 ? "animal:shear:collected=" + collectedDrops : "",
                    collectedWool > 0 ? "animal:product:wool=" + collectedWool : "",
                    notifyTradeController(),
                    this.animalProductStorage.emitCode("wool", this.inventoryController.countMatchingTarget("wool"), sheep.getBlockPos()),
                    this.animalEventBus.emitCode(),
                    this.animalLearningTracker.emitCode("sheep")
                ))
        );
        updateAnimalDialogueReply(companion, "animal.sheared", "dialogue:animal:sheared");
        this.animalActionState = AnimalActionState.DONE;
        AiCompanionMod.LOGGER.info("Animal result: sheared sheep type={}", sheep.getType().getTranslationKey());
        clear(companion);
    }

    private void tickMilkCow(CompanionEntity companion) {
        this.animalActionState = AnimalActionState.SCANNING;
        CowEntity cow = companion.getWorld()
            .getEntitiesByClass(CowEntity.class, companion.getBoundingBox().expand(8.0D), entity -> entity.isAlive() && matchesAnimalTarget(entity, companion.getBehaviorSettings().getRequestedAnimalTarget()))
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
        if (cow == null) {
            fail(companion, "animal:milk:no_target");
            clear(companion);
            return;
        }

        if (companion.squaredDistanceTo(cow) > 9.0D) {
            this.animalActionState = AnimalActionState.APPROACHING;
            if (!startAnimalTravel(companion, cow, "milk_cow", 1.0D)) {
                fail(companion, "animal:travel:milk_cow:blocked");
                clear(companion);
            }
            return;
        }
        long lastHarvestTick = this.lastProductHarvestTickByType.getOrDefault("milk", Long.MIN_VALUE / 4L);
        if (!this.animalProductHarvester.shouldHarvest("milk", lastHarvestTick, companion.getWorld().getTime())) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                this.animalProductHarvester.cooldownStatusCode("milk", this.animalProductHarvester.remainingTicks("milk", lastHarvestTick, companion.getWorld().getTime()))
            );
            clear(companion);
            return;
        }

        ItemStack bucket = this.inventoryController.extractUtilityItem(Items.BUCKET).orElse(ItemStack.EMPTY);
        if (bucket.isEmpty()) {
            fail(companion, "animal:milk:no_bucket");
            clear(companion);
            return;
        }

        int beforeMilkBuckets = this.inventoryController.countMatchingTarget("milk_bucket");
        this.inventoryController.add(new ItemStack(Items.MILK_BUCKET));
        if (!didMilkCow(beforeMilkBuckets, this.inventoryController.countMatchingTarget("milk_bucket"))) {
            fail(companion, "animal:milk:not_collected");
            clear(companion);
            return;
        }
        companion.swingHand(Hand.MAIN_HAND);
        this.animalActionState = AnimalActionState.INTERACTING;

        String summary = this.animalMilkScheduler.emitCode(
            this.animalMilkScheduler.scheduleMilkCollection(1, companion.getWorld().getTime(), companion.getWorld().getTime())
        );
        recordProduct("milk_bucket", 1);
        recordAnimalEvent("milk", "cow");
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, "animal:milk:observed", 3, companion.getWorld().getTime(), cow.getBlockPos());
        companion.getMemorySystem().recordActionOutcome("animal_milk_cow", true, companion.getWorld().getTime(), cow.getBlockPos(), summary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        this.lastProductHarvestTickByType.put("milk", companion.getWorld().getTime());
        this.animalJournal.record("cow", "milk");
        this.animalLearningTracker.record("cow", true);
        this.animalLocationTracker.update("cow", cow.getBlockPos());
        this.animalEventBus.publish("milk", "cow");
        int totalProducts = totalTrackedProducts();
        FarmReportGenerator.FarmReport farmReport = this.farmReportGenerator.generate(Map.of("cow", 1), 1);
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            this.animalFestival.checkFestival(0, totalProducts)
                .map(type -> this.animalFestival.emitFestivalCode(type, totalProducts))
                .orElse(firstNonBlank(
                    notifyTradeController(),
                    this.animalProductStorage.emitCode("milk_bucket", this.inventoryController.countMatchingTarget("milk_bucket"), cow.getBlockPos()),
                    this.animalEventBus.emitCode(),
                    this.animalLearningTracker.emitCode("cow")
                ))
        );
        updateAnimalDialogueReply(companion, "animal.milked", "dialogue:animal:milked");
        this.animalActionState = AnimalActionState.DONE;
        AiCompanionMod.LOGGER.info("Animal result: milked cow type={}", cow.getType().getTranslationKey());
        clear(companion);
    }

    private void tickCollectEggs(CompanionEntity companion) {
        this.animalActionState = AnimalActionState.SCANNING;
        long currentTick = Math.max(0L, companion.getWorld().getTime());
        if (currentTick - this.lastEggCollectTick < EGG_COLLECT_INTERVAL) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                this.animalProductHarvester.cooldownStatusCode("egg", EGG_COLLECT_INTERVAL - (currentTick - this.lastEggCollectTick))
            );
            clear(companion);
            return;
        }
        ItemEntity eggEntity = companion.getWorld()
            .getEntitiesByClass(
                ItemEntity.class,
                companion.getBoundingBox().expand(EGG_SCAN_RADIUS),
                entity -> entity.isAlive()
                    && !entity.getStack().isEmpty()
                    && entity.getStack().isOf(Items.EGG)
                    && companion.canSee(entity)
            )
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
        if (eggEntity == null) {
            fail(companion, "animal:eggs:none_found");
            clear(companion);
            return;
        }
        if (companion.squaredDistanceTo(eggEntity) > 4.0D) {
            this.animalActionState = AnimalActionState.APPROACHING;
            if (!startAnimalTravel(companion, eggEntity, "collect_eggs", 1.0D)) {
                fail(companion, "animal:travel:collect_eggs:blocked");
                clear(companion);
            }
            return;
        }
        int collected = Math.max(1, eggEntity.getStack().getCount());
        this.inventoryController.add(eggEntity.getStack().copy());
        eggEntity.discard();
        this.animalActionState = AnimalActionState.COLLECTING;
        this.lastEggCollectTick = currentTick;
        recordProduct("egg", collected);
        recordAnimalEvent("collect_eggs", "chicken");
        this.animalJournal.record("chicken", "collect_eggs");
        this.animalLearningTracker.record("chicken", true);
        this.animalLocationTracker.update("chicken", companion.getBlockPos());
        this.animalEventBus.publish("collect_eggs", "chicken");
        String summary = this.animalProductHarvester.emitEggCode(collected);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        companion.getMemorySystem().recordActionOutcome("animal_collect_eggs", true, currentTick, companion.getBlockPos(), summary);
        this.animalActionState = AnimalActionState.DONE;
        clear(companion);
    }

    private void tickHatchEggs(CompanionEntity companion) {
        List<ItemStack> eggs = this.inventoryController.extractMatchingStacks("egg", 1);
        if (eggs.isEmpty()) {
            fail(companion, "animal:hatch:no_egg");
            clear(companion);
            return;
        }
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            this.inventoryController.returnStack(eggs.getFirst());
            clear(companion);
            return;
        }
        ChickenEntity chick = (ChickenEntity) EntityType.CHICKEN.create(serverWorld, null);
        if (chick == null) {
            this.inventoryController.returnStack(eggs.getFirst());
            fail(companion, "animal:hatch:spawn_failed");
            clear(companion);
            return;
        }
        chick.setBaby(true);
        chick.refreshPositionAndAngles(companion.getX(), companion.getY(), companion.getZ(), chick.getYaw(), chick.getPitch());
        serverWorld.spawnEntity(chick);
        companion.swingHand(Hand.MAIN_HAND);
        this.herdManager.updateCount("chicken", censusCount(censusSnapshot(companion), "chicken") + 1);
        recordAnimalEvent("hatch", "chicken");
        this.animalEventBus.publish("birth", "chicken");
        this.animalJournal.record("chicken", "hatch");
        this.animalLearningTracker.record("chicken", true);
        this.lastAnimalEmotion = "animal:emotion=happy";
        String summary = "animal:hatch:chicken=1";
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        companion.getMemorySystem().recordActionOutcome("animal_hatch_eggs", true, companion.getWorld().getTime(), companion.getBlockPos(), summary);
        clear(companion);
    }

    private void tickDyeSheep(CompanionEntity companion) {
        SheepEntity sheep = companion.getWorld()
            .getEntitiesByClass(SheepEntity.class, companion.getBoundingBox().expand(8.0D), entity -> entity.isAlive() && !entity.isBaby() && matchesAnimalTarget(entity, companion.getBehaviorSettings().getRequestedAnimalTarget()))
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
        if (sheep == null) {
            fail(companion, "animal:dye:no_target");
            clear(companion);
            return;
        }
        if (companion.squaredDistanceTo(sheep) > 9.0D) {
            companion.getNavigation().startMovingTo(sheep, 1.0D);
            return;
        }
        List<ItemStack> dyeStacks = this.inventoryController.extractMatchingStacks("dye", 1);
        if (dyeStacks.isEmpty() || !(dyeStacks.getFirst().getItem() instanceof DyeItem dyeItem)) {
            if (!dyeStacks.isEmpty()) {
                this.inventoryController.returnStack(dyeStacks.getFirst());
            }
            fail(companion, "animal:dye:no_dye");
            clear(companion);
            return;
        }
        companion.equipStack(EquipmentSlot.MAINHAND, dyeStacks.getFirst().copy());
        sheep.setColor(dyeItem.getColor());
        companion.swingHand(Hand.MAIN_HAND);
        companion.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        recordAnimalEvent("dye", "sheep");
        this.animalEventBus.publish("dye", "sheep");
        this.animalJournal.record("sheep", "dye");
        this.animalLearningTracker.record("sheep", true);
        this.lastAnimalEmotion = "animal:emotion=proud";
        String summary = "animal:dye:sheep=color";
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        clear(companion);
    }

    private void tickHarvestHoney(CompanionEntity companion) {
        BlockPos beehivePos = findNearbyBeehive(companion);
        if (beehivePos == null) {
            fail(companion, "animal:honey:no_hive");
            clear(companion);
            return;
        }
        if (companion.squaredDistanceTo(beehivePos.getX() + 0.5D, beehivePos.getY(), beehivePos.getZ() + 0.5D) > 9.0D) {
            if (!startAnimalTravel(companion, beehivePos, "harvest_honey", 1.0D)) {
                fail(companion, "animal:travel:harvest_honey:blocked");
                clear(companion);
            }
            return;
        }
        HoneyHarvester.HoneyHarvestPlan plan = HoneyHarvester.harvestHoney(beehivePos, pos -> companion.getWorld().getBlockState(pos));
        if (!plan.ready()) {
            fail(companion, plan.statusCode().isBlank() ? "animal:honey:not_ready" : plan.statusCode());
            clear(companion);
            return;
        }
        BlockState state = companion.getWorld().getBlockState(beehivePos);
        int beforeHoney = this.inventoryController.countMatchingTarget("honey_bottle");
        ItemStack bottle = this.inventoryController.extractUtilityItem(Items.GLASS_BOTTLE).orElse(ItemStack.EMPTY);
        ItemStack shears = bottle.isEmpty() ? this.inventoryController.extractUtilityItem(Items.SHEARS).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        if (bottle.isEmpty() && shears.isEmpty()) {
            fail(companion, "animal:honey:no_tool");
            clear(companion);
            return;
        }
        if (!bottle.isEmpty()) {
            this.inventoryController.add(new ItemStack(Items.HONEY_BOTTLE));
            recordProduct("honey_bottle", 1);
        } else {
            this.inventoryController.add(new ItemStack(Items.HONEYCOMB, Math.max(1, plan.harvestCount())));
            this.inventoryController.returnStack(shears);
            recordProduct("honeycomb", Math.max(1, plan.harvestCount()));
        }
        if (state.contains(BeehiveBlock.HONEY_LEVEL)) {
            companion.getWorld().setBlockState(beehivePos, state.with(BeehiveBlock.HONEY_LEVEL, 0));
        }
        companion.swingHand(Hand.MAIN_HAND);
        recordAnimalEvent("honey", "bee");
        this.animalEventBus.publish("honey", "bee");
        this.animalJournal.record("bee", "honey");
        this.animalLearningTracker.record("bee", true);
        this.lastAnimalEmotion = "animal:emotion=happy";
        String summary = beforeHoney < this.inventoryController.countMatchingTarget("honey_bottle")
            ? "animal:honey:bottle=1"
            : "animal:honey:comb=" + Math.max(1, plan.harvestCount());
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        updateAnimalDialogueReply(companion, "animal.honey_harvested", "dialogue:animal:honey_harvested");
        clear(companion);
    }

    private void tickSlaughterAnimals(CompanionEntity companion) {
        this.animalActionState = AnimalActionState.SCANNING;
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            clear(companion);
            return;
        }
        String targetType = blankToAnimalTarget(companion.getBehaviorSettings().getRequestedAnimalTarget());
        List<AnimalEntity> candidates = findNearbyAnimals(companion, targetType).stream()
            .filter(animal -> !animal.isBaby())
            .toList();
        if (candidates.isEmpty()) {
            fail(companion, "animal:slaughter:no_target");
            clear(companion);
            return;
        }
        int currentCount = Math.max(candidates.size(), censusCount(censusSnapshot(companion), animalTypeKey(candidates.getFirst())));
        if (currentCount <= MIN_KEEP) {
            fail(companion, "animal:slaughter:min_keep");
            clear(companion);
            return;
        }
        AnimalEntity target = candidates.stream()
            .max(Comparator.comparingDouble(animal -> targetSlaughterScore(companion, animal)))
            .orElse(candidates.getFirst());
        if (companion.squaredDistanceTo(target) > 9.0D) {
            this.animalActionState = AnimalActionState.APPROACHING;
            if (!startAnimalTravel(companion, target, "slaughter_animals", 1.0D)) {
                fail(companion, "animal:travel:slaughter_animals:blocked");
                clear(companion);
            }
            return;
        }
        int hits = 0;
        double beforeHealth = target.getHealth();
        while (hits < 3 && target.isAlive()) {
            companion.swingHand(Hand.MAIN_HAND);
            companion.tryAttack(serverWorld, target);
            hits++;
        }
        collectNearbyDrops(companion, target.getBlockPos(), 4.0D);
        this.animalActionState = AnimalActionState.COLLECTING;
        if (!target.isAlive() || target.getHealth() < beforeHealth) {
            String animalKey = animalTypeKey(target);
            recordAnimalEvent("slaughter", animalKey);
            this.animalEventBus.publish("slaughter", animalKey);
            this.animalJournal.record(animalKey, "slaughter");
            this.animalLearningTracker.record(animalKey, true);
            this.lastAnimalEmotion = "animal:emotion=sad";
            String summary = this.animalSlaughterDecider.emitCode(animalKey, 1);
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
            companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
            updateAnimalDialogueReply(companion, "animal.slaughtered", "dialogue:animal:slaughtered");
            this.animalActionState = AnimalActionState.DONE;
        } else {
            fail(companion, "animal:slaughter:attack_failed");
        }
        clear(companion);
    }

    private void tickLureAnimals(CompanionEntity companion) {
        this.animalActionState = AnimalActionState.SCANNING;
        AnimalEntity animal = findNearbyAnimals(companion, companion.getBehaviorSettings().getRequestedAnimalTarget()).stream().findFirst().orElse(null);
        if (animal == null) {
            fail(companion, "animal:lure:no_target");
            clear(companion);
            return;
        }
        String animalKey = animalTypeKey(animal);
        String feedItem = feedItemForAnimal(animalKey);
        if (feedItem.isBlank() || this.inventoryController.countMatchingTarget(feedItem) <= 0) {
            fail(companion, "animal:lure:no_food");
            clear(companion);
            return;
        }
        BlockPos gatePos = findNearestFenceGate(companion);
        if (gatePos != null) {
            operateFenceGate(companion, gatePos, true);
        }
        if (companion.squaredDistanceTo(animal) > 9.0D) {
            this.animalActionState = AnimalActionState.APPROACHING;
            if (!startAnimalTravel(companion, animal, "lure_animals", 0.6D)) {
                fail(companion, "animal:travel:lure_animals:blocked");
                clear(companion);
            }
            return;
        }
        companion.getNavigation().startMovingTo(companion.getBlockPos().getX() + 0.5D, companion.getBlockPos().getY(), companion.getBlockPos().getZ() + 0.5D, 0.6D);
        if (gatePos != null) {
            operateFenceGate(companion, gatePos, false);
        }
        recordAnimalEvent("lure", animalKey);
        this.animalEventBus.publish("lure", animalKey);
        this.lastAnimalEmotion = "animal:emotion=focused";
        this.animalActionState = AnimalActionState.DONE;
        String summary = "animal:lure:type=" + animalKey + ":gate=" + (gatePos == null ? "none" : "managed");
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        updateAnimalDialogueReply(companion, "animal.lured", "dialogue:animal:lured");
        clear(companion);
    }

    private void tickTameWolf(CompanionEntity companion) {
        WolfEntity wolf = companion.getWorld()
            .getEntitiesByClass(WolfEntity.class, companion.getBoundingBox().expand(12.0D), entity -> entity.isAlive() && !entity.isTamed())
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
        if (wolf == null) {
            fail(companion, "animal:tame:wolf:none");
            clear(companion);
            return;
        }
        if (companion.squaredDistanceTo(wolf) > 9.0D) {
            if (!startAnimalTravel(companion, wolf, "tame_wolf", 0.9D)) {
                fail(companion, "animal:travel:tame_wolf:blocked");
                clear(companion);
            }
            return;
        }
        if (this.inventoryController.extractUtilityItem(Items.BONE).isEmpty()) {
            fail(companion, "animal:tame:wolf:no_bone");
            clear(companion);
            return;
        }
        if (!tryTameWithOwner(companion, wolf, "wolf")) {
            fail(companion, "animal:tame:wolf:failed");
            clear(companion);
            return;
        }
        String summary = "animal:tame:wolf=success";
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        clear(companion);
    }

    private void tickTameCat(CompanionEntity companion) {
        CatEntity cat = companion.getWorld()
            .getEntitiesByClass(CatEntity.class, companion.getBoundingBox().expand(12.0D), entity -> entity.isAlive() && !entity.isTamed())
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
        if (cat == null) {
            fail(companion, "animal:tame:cat:none");
            clear(companion);
            return;
        }
        if (companion.squaredDistanceTo(cat) > 16.0D) {
            if (!startAnimalTravel(companion, cat, "tame_cat", 0.6D)) {
                fail(companion, "animal:travel:tame_cat:blocked");
                clear(companion);
            }
            return;
        }
        List<ItemStack> fish = this.inventoryController.extractMatchingStacks("cod", 1);
        if (fish.isEmpty()) {
            fish = this.inventoryController.extractMatchingStacks("salmon", 1);
        }
        if (fish.isEmpty()) {
            fail(companion, "animal:tame:cat:no_fish");
            clear(companion);
            return;
        }
        if (!tryTameWithOwner(companion, cat, "cat")) {
            fail(companion, "animal:tame:cat:failed");
            clear(companion);
            return;
        }
        String summary = "animal:tame:cat=success";
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        clear(companion);
    }

    private void tickTameHorse(CompanionEntity companion) {
        HorseEntity horse = companion.getWorld()
            .getEntitiesByClass(HorseEntity.class, companion.getBoundingBox().expand(12.0D), entity -> entity.isAlive() && !entity.isTame())
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
        if (horse == null) {
            fail(companion, "animal:tame:horse:none");
            clear(companion);
            return;
        }
        if (companion.squaredDistanceTo(horse) > 9.0D) {
            if (!startAnimalTravel(companion, horse, "tame_horse", 0.9D)) {
                fail(companion, "animal:travel:tame_horse:blocked");
                clear(companion);
            }
            return;
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null || !tryBondHorse(horse, owner)) {
            fail(companion, "animal:tame:horse:failed");
            clear(companion);
            return;
        }
        if (this.inventoryController.countMatchingTarget("saddle") > 0) {
            this.animalJournal.record("horse", "saddle_ready");
        }
        registerTamedAnimal("horse", horse);
        recordAnimalEvent("tame", "horse");
        this.lastAnimalEmotion = "animal:emotion=proud";
        String summary = "animal:tame:horse=success";
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        clear(companion);
    }

    private void tickTameParrot(CompanionEntity companion) {
        ParrotEntity parrot = companion.getWorld()
            .getEntitiesByClass(ParrotEntity.class, companion.getBoundingBox().expand(12.0D), entity -> entity.isAlive() && !entity.isTamed())
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
        if (parrot == null) {
            fail(companion, "animal:tame:parrot:none");
            clear(companion);
            return;
        }
        if (companion.squaredDistanceTo(parrot) > 9.0D) {
            if (!startAnimalTravel(companion, parrot, "tame_parrot", 0.8D)) {
                fail(companion, "animal:travel:tame_parrot:blocked");
                clear(companion);
            }
            return;
        }
        List<ItemStack> seeds = this.inventoryController.extractMatchingStacks("seed", 1);
        if (seeds.isEmpty()) {
            fail(companion, "animal:tame:parrot:no_seed");
            clear(companion);
            return;
        }
        companion.equipStack(EquipmentSlot.MAINHAND, seeds.getFirst().copy());
        companion.swingHand(Hand.MAIN_HAND);
        if (!tryTameWithOwner(companion, parrot, "parrot")) {
            fail(companion, "animal:tame:parrot:failed");
            clear(companion);
            return;
        }
        String summary = "animal:tame:parrot=success";
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        clear(companion);
    }

    private void tickTameLlama(CompanionEntity companion) {
        LlamaEntity llama = companion.getWorld()
            .getEntitiesByClass(LlamaEntity.class, companion.getBoundingBox().expand(12.0D), entity -> entity.isAlive() && !entity.isTame())
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
        if (llama == null) {
            fail(companion, "animal:tame:llama:none");
            clear(companion);
            return;
        }
        if (companion.squaredDistanceTo(llama) > 9.0D) {
            if (!startAnimalTravel(companion, llama, "tame_llama", 0.9D)) {
                fail(companion, "animal:travel:tame_llama:blocked");
                clear(companion);
            }
            return;
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null || !tryBondRideable(llama, owner, companion, "llama")) {
            fail(companion, "animal:tame:llama:failed");
            clear(companion);
            return;
        }
        String summary = "animal:tame:llama=success";
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        clear(companion);
    }

    private void tickNamePet(CompanionEntity companion) {
        String requested = blankToAnimalTarget(companion.getBehaviorSettings().getRequestedAnimalTarget());
        String petName = requested.contains(":name=") ? requested.substring(requested.indexOf(":name=") + 6) : "pet";
        String targetType = requested.contains(":name=") ? requested.substring(0, requested.indexOf(":name=")) : requested;
        AnimalEntity target = findTrackedPet(companion, targetType).orElse(null);
        if (target == null) {
            fail(companion, "animal:name:no_tamed_entity");
            clear(companion);
            return;
        }
        if (this.inventoryController.extractUtilityItem(Items.NAME_TAG).isEmpty()) {
            fail(companion, "animal:name:no_name_tag");
            clear(companion);
            return;
        }
        if (companion.squaredDistanceTo(target) > 9.0D) {
            if (!startAnimalTravel(companion, target, "name_pet", 1.0D)) {
                fail(companion, "animal:travel:name_pet:blocked");
                clear(companion);
            }
            return;
        }
        target.setCustomName(Text.literal(petName));
        target.setCustomNameVisible(true);
        companion.swingHand(Hand.MAIN_HAND);
        String summary = "animal:name:target=" + blankToDash(targetType) + ":name=" + petName;
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        updateAnimalDialogueReply(companion, "tame.named", "dialogue:tame:named");
        clear(companion);
    }

    private void tickTogglePetPosture(CompanionEntity companion, boolean sitting) {
        AnimalEntity target = findTrackedPet(companion, blankToAnimalTarget(companion.getBehaviorSettings().getRequestedAnimalTarget())).orElse(null);
        if (!(target instanceof WolfEntity wolf)) {
            fail(companion, "animal:posture:no_tamed_entity");
            clear(companion);
            return;
        }
        if (companion.squaredDistanceTo(wolf) > 9.0D) {
            if (!startAnimalTravel(companion, wolf, sitting ? "toggle_sit" : "toggle_stand", 1.0D)) {
                fail(companion, "animal:travel:posture:blocked");
                clear(companion);
            }
            return;
        }
        wolf.setSitting(sitting);
        companion.swingHand(Hand.MAIN_HAND);
        String summary = "animal:posture:type=wolf:sitting=" + sitting;
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        updateAnimalDialogueReply(companion, sitting ? "tame.sit" : "tame.stand", sitting ? "dialogue:tame:sit" : "dialogue:tame:stand");
        clear(companion);
    }

    private void tickHealPet(CompanionEntity companion) {
        AnimalEntity target = findLowestHealthTrackedPet(companion).orElse(null);
        if (target == null) {
            fail(companion, "animal:heal:no_tamed_entity");
            clear(companion);
            return;
        }
        String animalType = animalTypeKey(target);
        if (!feedTrackedPet(companion, target, animalType, companion.getWorld().getTime())) {
            fail(companion, "animal:heal:no_food");
            clear(companion);
            return;
        }
        clear(companion);
    }

    private void tickSummonPet(CompanionEntity companion) {
        AnimalEntity target = findTrackedPet(companion, blankToAnimalTarget(companion.getBehaviorSettings().getRequestedAnimalTarget())).orElse(null);
        if (target == null) {
            fail(companion, "animal:summon:no_tamed_entity");
            clear(companion);
            return;
        }
        target.refreshPositionAndAngles(companion.getX(), companion.getY(), companion.getZ(), target.getYaw(), target.getPitch());
        companion.swingHand(Hand.MAIN_HAND);
        String summary = "animal:summon:type=" + animalTypeKey(target) + ":pos=" + companion.getBlockPos().getX() + "," + companion.getBlockPos().getY() + "," + companion.getBlockPos().getZ();
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        updateAnimalDialogueReply(companion, "tame.summoned", "dialogue:tame:summoned");
        clear(companion);
    }

    private int totalTrackedProducts() {
        return this.inventoryController.countMatchingTarget("wool")
            + this.inventoryController.countMatchingTarget("milk_bucket")
            + this.inventoryController.countMatchingTarget("egg")
            + this.inventoryController.countMatchingTarget("honey_bottle")
            + this.inventoryController.countMatchingTarget("honeycomb");
    }

    private Map<String, Integer> censusSnapshot(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return this.lastCensusSnapshot;
        }
        long worldTime = Math.max(0L, companion.getWorld().getTime());
        if (!this.lastCensusSnapshot.isEmpty() && worldTime - this.lastCensusTick < AnimalCensus.CENSUS_INTERVAL) {
            return this.lastCensusSnapshot;
        }
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return this.lastCensusSnapshot;
        }
        this.lastCensusSnapshot = this.animalCensus.conductCensus(serverWorld, companion.getBlockPos(), AnimalCensus.CENSUS_DEFAULT_RADIUS);
        this.lastCensusTick = worldTime;
        return this.lastCensusSnapshot;
    }

    private String currentCensusStatus(Map<String, Integer> censusSnapshot) {
        return this.animalCensus.totalAnimals(censusSnapshot) > 0 ? this.animalCensus.emitCode(censusSnapshot) : "";
    }

    private String visibleCensusStatus(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        Map<String, Integer> visibleCounts = new LinkedHashMap<>();
        for (AnimalEntity animal : companion.getWorld().getEntitiesByClass(
            AnimalEntity.class,
            companion.getBoundingBox().expand(8.0D),
            entity -> entity.isAlive() && companion.canSee(entity)
        )) {
            visibleCounts.merge(animalTypeKey(animal), 1, Integer::sum);
        }
        if (visibleCounts.isEmpty()) {
            return "animal:census:visible=0";
        }
        int totalVisible = visibleCounts.values().stream().mapToInt(Integer::intValue).sum();
        String topType = visibleCounts.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("animal");
        int topCount = visibleCounts.getOrDefault(topType, 0);
        return "animal:census:visible=" + totalVisible + ":primary=" + topType + ":count=" + topCount;
    }

    private int censusCount(Map<String, Integer> censusSnapshot, String animalType) {
        if (animalType == null || animalType.isBlank() || censusSnapshot == null || censusSnapshot.isEmpty()) {
            return 0;
        }
        return Math.max(0, censusSnapshot.getOrDefault(animalType, 0));
    }

    private List<AnimalEntity> findNearbyAnimals(CompanionEntity companion, String target) {
        return companion.getWorld()
            .getEntitiesByClass(
                AnimalEntity.class,
                companion.getBoundingBox().expand(8.0D),
                animal -> animal.isAlive() && matchesAnimalTarget(animal, target) && companion.canSee(animal)
            )
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .toList();
    }

    private boolean matchesAnimalTarget(AnimalEntity animal, String target) {
        if (target == null || target.isBlank()) {
            return true;
        }
        String type = animal.getType().getTranslationKey();
        return type.contains(target);
    }

    private void fail(CompanionEntity companion, String summary) {
        String animalType = companion.getBehaviorSettings().getRequestedAnimalTarget();
        if (animalType != null && !animalType.isBlank()) {
            this.animalLearningTracker.record(animalType, false);
            this.animalEventBus.publish("fail", animalType);
        }
        this.lastAnimalEvent = "animal:event:type=fail:target=" + (animalType == null || animalType.isBlank() ? "animal" : animalType);
        this.lastAnimalEmotion = "animal:emotion=frustrated";
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, summary, 2, companion.getWorld().getTime(), companion.getBlockPos());
        companion.getMemorySystem().recordActionOutcome("animal_" + companion.getBehaviorSettings().getRequestedAnimalAction(), false, companion.getWorld().getTime(), companion.getBlockPos(), summary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        updateAnimalFailureDialogueReply(companion, summary);
        companion.getMemorySystem().setActionCooldown("animal_" + companion.getBehaviorSettings().getRequestedAnimalAction(), companion.getWorld().getTime() + 160L);
        AiCompanionMod.LOGGER.info("Animal result: {}", summary);
    }

    private void updateAnimalDialogueReply(CompanionEntity companion, String key, String fallback) {
        if (companion == null || companion.getBehaviorSettings() == null || key == null || key.isBlank()) {
            return;
        }
        companion.getBehaviorSettings().setLastDialogueReply(ResponseTemplateLoader.get(key, fallback == null || fallback.isBlank() ? key : fallback));
    }

    private void updateAnimalFailureDialogueReply(CompanionEntity companion, String summary) {
        String normalized = blankToAnimalTarget(summary);
        String action = blankToAnimalTarget(companion == null || companion.getBehaviorSettings() == null
            ? ""
            : companion.getBehaviorSettings().getRequestedAnimalAction());
        if (normalized.isBlank()) {
            return;
        }
        if (normalized.contains("no_tool") && "shear_sheep".equals(action)) {
            updateAnimalDialogueReply(companion, "animal.no_shears", "dialogue:animal:no_shears");
        } else if (normalized.contains("animal:honey:no_hive")) {
            updateAnimalDialogueReply(companion, "animal.no_hive", "dialogue:animal:no_hive");
        } else if (normalized.contains("animal:honey:not_ready")) {
            updateAnimalDialogueReply(companion, "animal.honey_not_ready", "dialogue:animal:honey_not_ready");
        } else if (normalized.contains("animal:honey:no_tool")) {
            updateAnimalDialogueReply(companion, "animal.no_honey_tool", "dialogue:animal:no_honey_tool");
        } else if (normalized.contains("no_bucket")) {
            updateAnimalDialogueReply(companion, "animal.no_bucket", "dialogue:animal:no_bucket");
        } else if (normalized.contains("no_food")) {
            updateAnimalDialogueReply(companion, "animal.no_food", "dialogue:animal:no_food");
        } else if (normalized.contains("not_enough_pairs")) {
            updateAnimalDialogueReply(companion, "animal.need_pair", "dialogue:animal:need_pair");
        } else if (normalized.contains("animal:slaughter:min_keep")) {
            updateAnimalDialogueReply(companion, "animal.keep_minimum", "dialogue:animal:keep_minimum");
        } else if (normalized.contains("animal:slaughter:attack_failed")) {
            updateAnimalDialogueReply(companion, "animal.slaughter_failed", "dialogue:animal:slaughter_failed");
        } else if (normalized.contains("travel:") && normalized.contains(":blocked")) {
            updateAnimalDialogueReply(companion, "animal.chase_failed", "dialogue:animal:chase_failed");
        } else if (normalized.contains("hostile") || normalized.contains("danger")) {
            updateAnimalDialogueReply(companion, "animal.interrupted_danger", "dialogue:animal:interrupted_danger");
        } else if (normalized.contains("no_target")) {
            if ("shear_sheep".equals(action)) {
                updateAnimalDialogueReply(companion, "animal.no_sheep", "dialogue:animal:no_sheep");
            } else if ("milk_cow".equals(action)) {
                updateAnimalDialogueReply(companion, "animal.no_cow", "dialogue:animal:no_cow");
            } else if ("harvest_honey".equals(action)) {
                updateAnimalDialogueReply(companion, "animal.no_hive", "dialogue:animal:no_hive");
            } else {
                updateAnimalDialogueReply(companion, "animal.no_animal", "dialogue:animal:no_animal");
            }
        }
    }

    static boolean didFeedAnimal(AnimalEntity animal) {
        return animal != null && animal.isInLove();
    }

    static boolean didBreedAnimals(AnimalEntity first, AnimalEntity second) {
        return didFeedAnimal(first) && didFeedAnimal(second);
    }

    static boolean didShearSheep(SheepEntity sheep) {
        return sheep != null && sheep.isSheared();
    }

    static boolean didMilkCow(int beforeMilkBuckets, int afterMilkBuckets) {
        return afterMilkBuckets > beforeMilkBuckets;
    }

    private void clear(CompanionEntity companion) {
        companion.getBehaviorSettings().setRequestedAnimalAction("");
        companion.getBehaviorSettings().setRequestedAnimalTarget("");
        companion.getBehaviorSettings().setCurrentDirective(companion.getBehaviorSettings().resolvePostTaskDirective(companion.getPerceptionSnapshot().isOwnerFarAway()));
    }

    private String blankToDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private String preferredAnimalTarget(CompanionEntity companion) {
        String inventoryPreferred = this.inventoryController.preferredAnimalTarget();
        if (!inventoryPreferred.isBlank()) {
            return inventoryPreferred;
        }
        Map<String, Integer> censusSnapshot = censusSnapshot(companion);
        String censusPreferred = this.targetPopulationByAnimal.keySet().stream()
            .filter(animalType -> censusCount(censusSnapshot, animalType) > 0)
            .max(Comparator.comparingDouble(animalType -> preferredAnimalScore(companion, animalType, censusCount(censusSnapshot, animalType))))
            .orElse("");
        if (!censusPreferred.isBlank()) {
            return censusPreferred;
        }
        return findNearbyAnimals(companion, "").stream()
            .max(Comparator.comparingDouble(animal ->
                this.inventoryController.breedingFoodScoreFor(animal)
                    + companion.getMemorySystem().getActionOutcome("animal_breed_" + animalTypeKey(animal)).successRate() * 4.0D
                    + companion.getMemorySystem().getActionOutcome("animal_feed_" + animalTypeKey(animal)).successRate() * 2.0D))
            .map(this::animalTypeKey)
            .orElse("");
    }

    private double preferredAnimalScore(CompanionEntity companion, String animalType, int censusCount) {
        int targetCount = this.animalSettings.resolveTarget(animalType, this.targetPopulationByAnimal.getOrDefault(animalType, DEFAULT_TARGET));
        int availableFeed = countFeedInventory(animalType);
        double shortageBias = Math.max(0, targetCount - censusCount) * 3.0D;
        double surplusPenalty = Math.max(0, censusCount - targetCount) * 1.5D;
        double feedBias = availableFeed > 0 ? 1.5D : -1.0D;
        double memoryBias = companion.getMemorySystem().getActionOutcome("animal_breed_" + animalType).successRate() * 4.0D
            + companion.getMemorySystem().getActionOutcome("animal_feed_" + animalType).successRate() * 2.0D;
        return shortageBias - surplusPenalty + feedBias + memoryBias;
    }

    private String animalTypeKey(AnimalEntity animal) {
        String key = Registries.ENTITY_TYPE.getId(animal.getType()).getPath();
        return switch (key) {
            case "mooshroom" -> "cow";
            default -> key;
        };
    }

    private String runAnimalLoop(CompanionEntity companion) {
        this.animalActionState = AnimalActionState.IDLE;
        long currentTick = Math.max(0L, companion.getWorld().getTime());
        if (this.lastHealthCheckTick == Long.MIN_VALUE || currentTick - this.lastHealthCheckTick >= ANIMAL_HEALTH_CHECK_INTERVAL) {
            this.lastHealthCheckTick = currentTick;
            String healthStatus = checkAnimalHealth(companion);
            if (!healthStatus.isBlank()) {
                return healthStatus;
            }
        }
        if (this.lastEscapeCheckTick == Long.MIN_VALUE || currentTick - this.lastEscapeCheckTick >= ESCAPE_CHECK_INTERVAL) {
            this.lastEscapeCheckTick = currentTick;
            String escapeStatus = detectEscapedAnimals(companion);
            if (!escapeStatus.isBlank()) {
                return escapeStatus;
            }
        }
        String defenseStatus = defendAnimalFarm(companion);
        if (!defenseStatus.isBlank()) {
            return defenseStatus;
        }
        String feedStatus = checkFeedStock(companion);
        if (!feedStatus.isBlank()) {
            return feedStatus;
        }
        if (currentTick - this.lastEggCollectTick >= EGG_COLLECT_INTERVAL) {
            ItemEntity eggEntity = companion.getWorld()
                .getEntitiesByClass(
                    ItemEntity.class,
                    companion.getBoundingBox().expand(EGG_SCAN_RADIUS),
                    entity -> entity.isAlive()
                        && !entity.getStack().isEmpty()
                        && entity.getStack().isOf(Items.EGG)
                        && companion.canSee(entity)
                )
                .stream()
                .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
                .findFirst()
                .orElse(null);
            if (eggEntity != null) {
                companion.getBehaviorSettings().setRequestedAnimalAction("collect_eggs");
                return "animal:loop:collect_eggs";
            }
        }
        if (this.lastSystemHealthCheckTick == Long.MIN_VALUE || currentTick - this.lastSystemHealthCheckTick >= SYSTEM_HEALTH_CHECK_INTERVAL) {
            this.lastSystemHealthCheckTick = currentTick;
            return performAnimalSystemHealthCheck(companion);
        }
        getAnimalStats(currentTick);
        return "";
    }

    private String checkAnimalHealth(CompanionEntity companion) {
        Map<String, Integer> census = censusSnapshot(companion);
        List<AnimalEntity> animals = companion.getWorld()
            .getEntitiesByClass(AnimalEntity.class, companion.getBoundingBox().expand(16.0D), AnimalEntity::isAlive);
        AnimalEntity lowHealth = animals.stream()
            .filter(animal -> animal.getMaxHealth() > 0.0D)
            .filter(animal -> animal.getHealth() / animal.getMaxHealth() < 0.5D)
            .min(Comparator.comparingDouble(animal -> animal.getHealth() / Math.max(1.0D, animal.getMaxHealth())))
            .orElse(null);
        if (lowHealth != null) {
            String animalKey = animalTypeKey(lowHealth);
            String status = this.animalHealthMonitor.emitCode(animalKey, lowHealth.getHealth() / Math.max(1.0D, lowHealth.getMaxHealth()), lowHealth.getBlockPos());
            this.lastAnimalEvent = "animal:event:type=low_health:target=" + animalKey;
            return status;
        }
        int hostiles = companion.getWorld()
            .getEntitiesByClass(net.minecraft.entity.mob.HostileEntity.class, companion.getBoundingBox().expand(DEFENSE_SCAN_RADIUS), net.minecraft.entity.mob.HostileEntity::isAlive)
            .size();
        if (hostiles > 0 && this.animalCensus.totalAnimals(census) > 0) {
            return this.animalProtectionSystem.emitProtectionCode("farm", "hostile");
        }
        return "";
    }

    private String detectEscapedAnimals(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return "";
        }
        AnimalEntity reference = companion.getWorld()
            .getEntitiesByClass(AnimalEntity.class, companion.getBoundingBox().expand(16.0D), AnimalEntity::isAlive)
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
        if (reference == null) {
            return "";
        }
        Map<String, Integer> census = censusSnapshot(companion);
        String animalKey = animalTypeKey(reference);
        int expected = Math.max(censusCount(census, animalKey), 0);
        int nearby = countAnimals(reference.getType(), reference.getBlockPos(), 10.0D, serverWorld);
        int escaped = detectEscaped(expected, nearby);
        if (escaped <= 0) {
            return "";
        }
        this.lastAnimalEvent = "animal:event:type=escape:target=" + animalKey;
        return escapedStatusCode(animalKey, escaped);
    }

    private String defendAnimalFarm(CompanionEntity companion) {
        int hostiles = companion.getWorld()
            .getEntitiesByClass(net.minecraft.entity.mob.HostileEntity.class, companion.getBoundingBox().expand(DEFENSE_SCAN_RADIUS), net.minecraft.entity.mob.HostileEntity::isAlive)
            .size();
        if (hostiles <= 0) {
            return "";
        }
        this.lastAnimalEvent = "animal:event:type=defense:target=farm";
        this.lastAnimalEmotion = "animal:emotion=alert";
        return protectionModeStatusCode();
    }

    private String checkFeedStock(CompanionEntity companion) {
        Map<String, Integer> census = censusSnapshot(companion);
        for (String animalType : this.targetPopulationByAnimal.keySet()) {
            int currentCount = censusCount(census, animalType);
            if (currentCount <= 0) {
                continue;
            }
            FeedStockManager.FeedStatus status = this.feedStockManager.checkFeedStock(
                animalType,
                currentCount,
                Map.of(
                    "wheat", this.inventoryController.countMatchingTarget("wheat"),
                    "carrot", this.inventoryController.countMatchingTarget("carrot"),
                    "wheat_seeds", this.inventoryController.countMatchingTarget("wheat_seeds")
                )
            );
            if (!status.sufficient()) {
                return this.feedStockManager.emitPredictionCode(
                    animalType,
                    status,
                    this.feedStockManager.predictFeedShortage(animalType, status.available(), currentCount)
                );
            }
        }
        return "";
    }

    private String performAnimalSystemHealthCheck(CompanionEntity companion) {
        String grade = overallAnimalGrade(this.lastCensusSnapshot, this.targetPopulationByAnimal);
        String eventStatus = this.animalEventBus.emitCode();
        String reportStatus = this.animalReportGenerator.emitCode(this.lastCensusSnapshot, this.targetPopulationByAnimal);
        return this.animalSystemManager.emitCode("animal", "animal:health:state=" + grade.toLowerCase(java.util.Locale.ROOT), grade, reportStatus, eventStatus);
    }

    private BlockPos findNearbyBeehive(CompanionEntity companion) {
        for (BlockPos pos : BlockPos.iterate(companion.getBlockPos().add(-8, -2, -8), companion.getBlockPos().add(8, 4, 8))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if ((state.isOf(Blocks.BEEHIVE) || state.isOf(Blocks.BEE_NEST)) && hasBlockLineOfSight(companion, pos)) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private int collectNearbyDrops(CompanionEntity companion, BlockPos center, double radius) {
        int collected = 0;
        for (ItemEntity entity : companion.getWorld().getEntitiesByClass(
            ItemEntity.class,
            companion.getBoundingBox().expand(radius),
            item -> item.isAlive()
                && !item.getStack().isEmpty()
                && item.getBlockPos().isWithinDistance(center, radius)
                && companion.canSee(item)
        )) {
            this.inventoryController.add(entity.getStack().copy());
            collected += Math.max(0, entity.getStack().getCount());
            entity.discard();
        }
        return collected;
    }

    private boolean startAnimalTravel(CompanionEntity companion, net.minecraft.entity.Entity target, String action, double speed) {
        if (companion == null || target == null || companion.getWorld() == null) {
            return false;
        }
        long currentTick = Math.max(0L, companion.getWorld().getTime());
        int hostileCount = countVisibleAnimalTravelHostiles(companion, target.getBlockPos(), ANIMAL_TRAVEL_HOSTILE_RANGE);
        boolean nightTravel = isNightTime(currentTick);
        int feedStock = animalTravelFeedStock(action, target);
        boolean gateReady = !"lure_animals".equals(action) || findNearestFenceGate(companion) != null;
        double adjustedSpeed = adjustedAnimalTravelSpeed(speed, action, hostileCount, nightTravel, feedStock, gateReady);
        boolean started = companion.getNavigation().startMovingTo(target, adjustedSpeed);
        int etaSeconds = estimateTravelSeconds(companion.getBlockPos(), target.getBlockPos());
        String risk = animalTravelRisk(action, hostileCount, nightTravel, feedStock, gateReady);
        String status = started
            ? "animal:travel:action="
                + action
                + ":target="
                + target.getUuid()
                + ":eta="
                + etaSeconds
                + ":risk="
                + risk
                + ":night="
                + nightTravel
                + ":hostiles="
                + hostileCount
                + ":feed="
                + feedStock
                + ":gate="
                + gateReady
                + ":speed="
                + String.format(java.util.Locale.ROOT, "%.2f", adjustedSpeed)
            : "animal:travel:action="
                + action
                + ":target="
                + target.getUuid()
                + ":blocked=true"
                + ":risk="
                + risk
                + ":night="
                + nightTravel
                + ":hostiles="
                + hostileCount
                + ":gate="
                + gateReady;
        if (currentTick - this.lastTravelReportTick >= TRAVEL_REPORT_INTERVAL || !started) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(status);
            companion.getMemorySystem().record(MemoryEventType.OBSERVATION, status, 1, currentTick, target.getBlockPos());
            this.lastTravelReportTick = currentTick;
        }
        return started;
    }

    private boolean startAnimalTravel(CompanionEntity companion, BlockPos target, String action, double speed) {
        if (companion == null || target == null || companion.getWorld() == null) {
            return false;
        }
        long currentTick = Math.max(0L, companion.getWorld().getTime());
        int hostileCount = countVisibleAnimalTravelHostiles(companion, target, ANIMAL_TRAVEL_HOSTILE_RANGE);
        boolean nightTravel = isNightTime(currentTick);
        int feedStock = animalTravelFeedStock(action, null);
        boolean gateReady = !"lure_animals".equals(action) || findNearestFenceGate(companion) != null;
        double adjustedSpeed = adjustedAnimalTravelSpeed(speed, action, hostileCount, nightTravel, feedStock, gateReady);
        boolean started = companion.getNavigation().startMovingTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D, adjustedSpeed);
        int etaSeconds = estimateTravelSeconds(companion.getBlockPos(), target);
        String risk = animalTravelRisk(action, hostileCount, nightTravel, feedStock, gateReady);
        String status = started
            ? "animal:travel:action="
                + action
                + ":target="
                + target.getX()
                + ","
                + target.getY()
                + ","
                + target.getZ()
                + ":eta="
                + etaSeconds
                + ":risk="
                + risk
                + ":night="
                + nightTravel
                + ":hostiles="
                + hostileCount
                + ":feed="
                + feedStock
                + ":gate="
                + gateReady
                + ":speed="
                + String.format(java.util.Locale.ROOT, "%.2f", adjustedSpeed)
            : "animal:travel:action="
                + action
                + ":target="
                + target.getX()
                + ","
                + target.getY()
                + ","
                + target.getZ()
                + ":blocked=true"
                + ":risk="
                + risk
                + ":night="
                + nightTravel
                + ":hostiles="
                + hostileCount
                + ":gate="
                + gateReady;
        if (currentTick - this.lastTravelReportTick >= TRAVEL_REPORT_INTERVAL || !started) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(status);
            companion.getMemorySystem().record(MemoryEventType.OBSERVATION, status, 1, currentTick, target);
            this.lastTravelReportTick = currentTick;
        }
        return started;
    }

    private boolean hasBlockLineOfSight(CompanionEntity companion, BlockPos pos) {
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

    private static int estimateTravelSeconds(BlockPos from, BlockPos to) {
        if (from == null || to == null) {
            return 0;
        }
        double distance = Math.sqrt(from.getSquaredDistance(to));
        return (int) Math.max(1L, Math.round(distance / BLOCKS_PER_SECOND));
    }

    private int countVisibleAnimalTravelHostiles(CompanionEntity companion, BlockPos targetPos, double range) {
        if (companion == null || companion.getWorld() == null) {
            return 0;
        }
        return companion.getWorld().getEntitiesByClass(
            net.minecraft.entity.mob.HostileEntity.class,
            companion.getBoundingBox().expand(range),
            hostile -> hostile != null
                && hostile.isAlive()
                && companion.canSee(hostile)
                && (targetPos == null || hostile.getBlockPos().isWithinDistance(targetPos, range))
        ).size();
    }

    private int animalTravelFeedStock(String action, net.minecraft.entity.Entity target) {
        if (!requiresAnimalTravelFeed(action)) {
            return 0;
        }
        if (target instanceof AnimalEntity animalEntity) {
            return countFeedInventory(animalTypeKey(animalEntity));
        }
        String targetType = this.savedAnimalState == null ? "" : blankToDash(this.savedAnimalState.targetType());
        return countFeedInventory(targetType);
    }

    private static boolean requiresAnimalTravelFeed(String action) {
        return "feed_animals".equals(action) || "breed_animals".equals(action) || "lure_animals".equals(action);
    }

    private static double adjustedAnimalTravelSpeed(double baseSpeed, String action, int hostileCount, boolean nightTravel, int feedStock, boolean gateReady) {
        double adjusted = Math.max(0.55D, baseSpeed);
        if (hostileCount >= 3 || (!gateReady && "lure_animals".equals(action))) {
            return Math.min(adjusted, ANIMAL_TRAVEL_DANGER_SPEED);
        }
        if (hostileCount > 0 || nightTravel || (requiresAnimalTravelFeed(action) && feedStock <= 0)) {
            return Math.min(adjusted, ANIMAL_TRAVEL_CAUTION_SPEED);
        }
        return adjusted;
    }

    private static String animalTravelRisk(String action, int hostileCount, boolean nightTravel, int feedStock, boolean gateReady) {
        if (hostileCount >= 3 || !gateReady) {
            return "danger";
        }
        if (hostileCount > 0 || nightTravel || (requiresAnimalTravelFeed(action) && feedStock <= 0)) {
            return "caution";
        }
        return "steady";
    }

    private static boolean isNightTime(long worldTime) {
        long normalized = Math.floorMod(worldTime, 24000L);
        return normalized >= 12000L && normalized <= 23000L;
    }

    private void recordProduct(String productType, int count) {
        String normalized = productType == null || productType.isBlank() ? "product" : productType.toLowerCase(java.util.Locale.ROOT);
        this.productTotals.merge(normalized, Math.max(0, count), Integer::sum);
    }

    private void recordAnimalEvent(String eventType, String animalType) {
        String normalizedEvent = eventType == null || eventType.isBlank() ? "event" : eventType.toLowerCase(java.util.Locale.ROOT);
        String normalizedAnimal = animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(java.util.Locale.ROOT);
        this.lastAnimalEvent = "animal:event:type=" + normalizedEvent + ":target=" + normalizedAnimal;
    }

    private boolean tryTameWithOwner(CompanionEntity companion, Object tameable, String animalType) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null || tameable == null) {
            return false;
        }
        try {
            Method setOwner = null;
            for (Method method : tameable.getClass().getMethods()) {
                if (!"setOwner".equals(method.getName()) || method.getParameterCount() != 1) {
                    continue;
                }
                setOwner = method;
                break;
            }
            if (setOwner != null) {
                setOwner.invoke(tameable, owner);
            }
            Method setTamed = tameable.getClass().getMethod("setTamed", boolean.class, boolean.class);
            setTamed.invoke(tameable, true, true);
            Method isTamed = tameable.getClass().getMethod("isTamed");
            boolean success = Boolean.TRUE.equals(isTamed.invoke(tameable));
            if (success) {
                registerTamedAnimal(animalType, tameable);
                recordAnimalEvent("tame", animalType);
                this.lastAnimalEmotion = "animal:emotion=proud";
            }
            return success;
        } catch (ReflectiveOperationException exception) {
            AiCompanionMod.LOGGER.debug("Animal tame reflection failed type={}", animalType, exception);
            return false;
        }
    }

    private boolean tryBondHorse(HorseEntity horse, ServerPlayerEntity owner) {
        try {
            Method bondWithPlayer = horse.getClass().getMethod("bondWithPlayer", net.minecraft.entity.player.PlayerEntity.class);
            bondWithPlayer.invoke(horse, owner);
            return horse.isTame();
        } catch (ReflectiveOperationException exception) {
            AiCompanionMod.LOGGER.debug("Horse bond reflection failed", exception);
            return false;
        }
    }

    private boolean tryBondRideable(AnimalEntity animal, ServerPlayerEntity owner, CompanionEntity companion, String animalType) {
        if (animal == null || owner == null || companion == null) {
            return false;
        }
        try {
            Method bondWithPlayer = animal.getClass().getMethod("bondWithPlayer", net.minecraft.entity.player.PlayerEntity.class);
            bondWithPlayer.invoke(animal, owner);
            Method isTame = animal.getClass().getMethod("isTame");
            boolean success = Boolean.TRUE.equals(isTame.invoke(animal));
            if (success) {
                registerTamedAnimal(animalType, animal);
                companion.startRiding(animal, true);
                companion.stopRiding();
            }
            return success;
        } catch (ReflectiveOperationException exception) {
            AiCompanionMod.LOGGER.debug("Rideable tame reflection failed type={}", animalType, exception);
            return false;
        }
    }

    private void registerTamedAnimal(String animalType, Object animal) {
        if (!(animal instanceof net.minecraft.entity.Entity entity)) {
            return;
        }
        this.tamedAnimalKinds.put(entity.getUuidAsString(), animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(java.util.Locale.ROOT));
    }

    private net.minecraft.entity.Entity resolveTrackedPet(CompanionEntity companion, String uuidString) {
        if (companion == null || companion.getWorld() == null || uuidString == null || uuidString.isBlank()) {
            return null;
        }
        try {
            if (companion.getWorld() instanceof net.minecraft.server.world.ServerWorld serverWorld) {
                return serverWorld.getEntity(UUID.fromString(uuidString));
            }
            return null;
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private Optional<AnimalEntity> findTrackedPet(CompanionEntity companion, String requestedType) {
        if (companion == null || companion.getWorld() == null) {
            return Optional.empty();
        }
        String normalizedType = requestedType == null ? "" : requestedType.toLowerCase(java.util.Locale.ROOT);
        return this.tamedAnimalKinds.entrySet().stream()
            .filter(entry -> normalizedType.isBlank() || normalizedType.equals(entry.getValue()))
            .map(entry -> resolveTrackedPet(companion, entry.getKey()))
            .filter(AnimalEntity.class::isInstance)
            .map(AnimalEntity.class::cast)
            .filter(AnimalEntity::isAlive)
            .min(Comparator.comparingDouble(companion::squaredDistanceTo));
    }

    private Optional<AnimalEntity> findLowestHealthTrackedPet(CompanionEntity companion) {
        return this.tamedAnimalKinds.entrySet().stream()
            .map(entry -> resolveTrackedPet(companion, entry.getKey()))
            .filter(AnimalEntity.class::isInstance)
            .map(AnimalEntity.class::cast)
            .filter(AnimalEntity::isAlive)
            .filter(animal -> animal.getMaxHealth() > 0.0D)
            .min(Comparator.comparingDouble(animal -> animal.getHealth() / animal.getMaxHealth()));
    }

    private boolean feedTrackedPet(CompanionEntity companion, AnimalEntity animal, String animalType, long currentTick) {
        ItemStack food = switch (animalType == null ? "" : animalType) {
            case "wolf" -> firstMatchingUtilityStack("cooked_beef", "beef", "cooked_chicken", "chicken", "cooked_porkchop", "porkchop");
            case "cat" -> firstMatchingUtilityStack("cod", "salmon");
            case "parrot" -> firstMatchingUtilityStack("seed");
            case "horse", "llama" -> firstMatchingUtilityStack("wheat", "hay_block");
            default -> ItemStack.EMPTY;
        };
        if (food.isEmpty()) {
            return false;
        }
        if (companion.squaredDistanceTo(animal) > 9.0D) {
            return startAnimalTravel(companion, animal, "heal_pet", 1.0D);
        }
        companion.equipStack(EquipmentSlot.MAINHAND, food.copy());
        companion.swingHand(Hand.MAIN_HAND);
        animal.heal((float) 4.0D);
        String summary = "animal:heal:type=" + blankToDash(animalType) + ":health=" + Math.round(animal.getHealth());
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        updateAnimalDialogueReply(companion, "tame.heal", "dialogue:tame:heal");
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, summary, 2, currentTick, animal.getBlockPos());
        return true;
    }

    private ItemStack firstMatchingUtilityStack(String... targets) {
        if (targets == null) {
            return ItemStack.EMPTY;
        }
        for (String target : targets) {
            List<ItemStack> extracted = this.inventoryController.extractMatchingStacks(target, 1);
            if (!extracted.isEmpty() && !extracted.getFirst().isEmpty()) {
                return extracted.getFirst();
            }
        }
        return ItemStack.EMPTY;
    }

    private int countAnimals(EntityType<?> type, BlockPos center, double radius, ServerWorld world) {
        if (type == null || center == null || world == null) {
            return 0;
        }
        return world.getEntitiesByClass(
            AnimalEntity.class,
            new net.minecraft.util.math.Box(
                center.getX() - radius,
                center.getY() - radius,
                center.getZ() - radius,
                center.getX() + radius,
                center.getY() + radius,
                center.getZ() + radius
            ),
            animal -> animal.isAlive() && animal.getType() == type
        ).size();
    }

    private double targetSlaughterScore(CompanionEntity companion, AnimalEntity animal) {
        double distancePenalty = companion.squaredDistanceTo(animal);
        double healthPenalty = animal.getHealth();
        return -distancePenalty - healthPenalty;
    }

    private boolean verifyBreedingResult(CompanionEntity companion, BlockPos areaCenter, String animalType) {
        return !companion.getWorld()
            .getEntitiesByClass(
                AnimalEntity.class,
                companion.getBoundingBox().expand(8.0D),
                animal -> animal.isAlive()
                    && animal.isBaby()
                    && animalType.equals(animalTypeKey(animal))
                    && animal.getBlockPos().isWithinDistance(areaCenter, 8.0D)
            )
            .isEmpty();
    }

    private BlockPos findNearestFenceGate(CompanionEntity companion) {
        return BlockPos.stream(companion.getBlockPos().add(-8, -2, -8), companion.getBlockPos().add(8, 2, 8))
            .filter(pos -> companion.getWorld().getBlockState(pos).getBlock() instanceof FenceGateBlock)
            .map(BlockPos::toImmutable)
            .min(Comparator.comparingDouble(pos -> companion.squaredDistanceTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D)))
            .orElse(null);
    }

    private void operateFenceGate(CompanionEntity companion, BlockPos gatePos, boolean open) {
        if (companion == null || gatePos == null) {
            return;
        }
        BlockState gateState = companion.getWorld().getBlockState(gatePos);
        if (!(gateState.getBlock() instanceof FenceGateBlock) || !gateState.contains(net.minecraft.state.property.Properties.OPEN)) {
            return;
        }
        if (gateState.get(net.minecraft.state.property.Properties.OPEN) == open) {
            return;
        }
        companion.getWorld().setBlockState(gatePos, gateState.with(net.minecraft.state.property.Properties.OPEN, open));
        companion.swingHand(Hand.MAIN_HAND);
    }

    private String blankToAnimalTarget(String value) {
        return value == null || value.isBlank() ? "" : value;
    }

    private String specialistStatus(String animalType, int currentCount) {
        int c = Math.max(0, currentCount);
        return switch (animalType) {
            case "cow" -> "animal:cow:count=" + c
                + ":milk=" + Math.max(0, this.inventoryController.countMatchingTarget("milk_bucket"))
                + ":leather=" + Math.max(0, this.inventoryController.countMatchingTarget("leather"));
            case "sheep" -> "animal:sheep:count=" + c
                + ":wool=" + Math.max(0, this.inventoryController.countMatchingTarget("wool"))
                + ":shear_ready=" + (this.inventoryController.countMatchingTarget("wool") > 0);
            case "chicken" -> "animal:chicken:count=" + c
                + ":eggs=" + Math.max(0, this.inventoryController.countMatchingTarget("egg"))
                + ":feathers=" + Math.max(0, this.inventoryController.countMatchingTarget("feather"));
            case "pig" -> "animal:pig:count=" + c
                + ":carrots=" + Math.max(0, this.inventoryController.countMatchingTarget("carrot"))
                + ":saddles=" + Math.max(0, this.inventoryController.countMatchingTarget("saddle"));
            case "rabbit" -> "animal:rabbit:count=" + c
                + ":hide=" + Math.max(0, this.inventoryController.countMatchingTarget("rabbit_hide"))
                + ":foot=" + Math.max(0, this.inventoryController.countMatchingTarget("rabbit_foot"));
            case "horse" -> "animal:horse:count=" + c
                + ":saddles=" + Math.max(0, this.inventoryController.countMatchingTarget("saddle"))
                + ":armor=" + Math.max(0, this.inventoryController.countMatchingTarget("horse_armor"))
                + ":transport_ready=" + (this.inventoryController.countMatchingTarget("saddle") > 0);
            case "llama" -> "animal:llama:count=" + c
                + ":carriers=" + Math.max(0, this.inventoryController.countMatchingTarget("chest"))
                + ":storage=" + Math.max(0, this.inventoryController.countMatchingTarget("chest") * 15);
            case "cat" -> "animal:cat:count=" + c + ":creeper_buffer=6";
            case "wolf" -> "animal:wolf:count=" + c + ":escort=" + Math.max(0, currentCount * 2);
            case "parrot" -> "animal:parrot:count=" + c + ":alert_range=12";
            case "bee" -> "animal:bee:count=" + c
                + ":hives=" + Math.max(1, currentCount / 3)
                + ":honey=" + Math.max(0, this.inventoryController.countMatchingTarget("honey_bottle"));
            case "fox" -> "animal:fox:count=" + c
                + ":collected=" + Math.max(0, this.inventoryController.countMatchingTarget("sweet_berries"));
            case "turtle" -> "animal:turtle:count=" + c
                + ":scutes=" + Math.max(0, this.inventoryController.countMatchingTarget("scute"));
            default -> "";
        };
    }

    private String pipelineStatus(String animalType, int deliveredFeed, int currentCount, int targetCount) {
        return switch (animalType) {
            case "sheep" -> this.animalPipelinePlanner.woolCode(
                this.inventoryController.countMatchingTarget("wool"),
                this.inventoryController.countMatchingTarget("dye")
            );
            case "cow" -> this.animalPipelinePlanner.milkCode(
                this.inventoryController.countMatchingTarget("milk_bucket"),
                this.inventoryController.countMatchingTarget("bucket")
            );
            case "chicken" -> this.animalPipelinePlanner.eggCode(
                this.inventoryController.countMatchingTarget("egg"),
                this.inventoryController.countMatchingTarget("wheat_seeds")
            );
            case "bee" -> this.animalPipelinePlanner.beeCode(
                this.inventoryController.countMatchingTarget("honey_bottle"),
                this.inventoryController.countMatchingTarget("sugar")
            );
            case "horse" -> this.animalPipelinePlanner.horseCode(
                this.inventoryController.countMatchingTarget("saddle"),
                this.inventoryController.countMatchingTarget("horse_armor")
            );
            case "wolf" -> this.animalPipelinePlanner.wolfCode(currentCount, currentCount * 2);
            default -> currentCount < targetCount
                ? this.animalPipelinePlanner.feedBreedCode(animalType, deliveredFeed, targetCount)
                : this.animalPipelinePlanner.tradeCode(animalType, totalTrackedProducts());
        };
    }

    private String utilityStatus(String animalType, int currentCount, int availableFeed, int penSecurityScore, int escapedCount, int penArea) {
        int distinctAnimalTypes = this.targetPopulationByAnimal.size();
        if (escapedCount > 0) {
            return this.animalUtilityAnalyzer.transportCode(animalType, escapedCount * 4);
        }
        if (penSecurityScore < 80) {
            return this.animalUtilityAnalyzer.efficiencyCode(animalType, penSecurityScore);
        }
        if (availableFeed < currentCount * FEED_PER_BREED) {
            return this.animalUtilityAnalyzer.feedEfficiencyCode(animalType, availableFeed, currentCount);
        }
        if (penArea > 0 && currentCount > 0) {
            return this.animalUtilityAnalyzer.stressCode(animalType, currentCount, penArea);
        }
        return this.animalUtilityAnalyzer.diversityCode(distinctAnimalTypes);
    }

    private int countFeedInventory(String animalType) {
        String feedItem = feedItemForAnimal(animalType);
        if ("seeds".equals(feedItem)) {
            return this.inventoryController.countMatchingTarget("wheat_seeds")
                + this.inventoryController.countMatchingTarget("beetroot_seeds")
                + this.inventoryController.countMatchingTarget("pumpkin_seeds")
                + this.inventoryController.countMatchingTarget("melon_seeds");
        }
        return feedItem.isBlank() ? 0 : this.inventoryController.countMatchingTarget(feedItem);
    }

    private boolean feedStatusPreviewSufficient(String animalType, int currentCount) {
        FeedStockManager.FeedStatus preview = this.feedStockManager.checkFeedStock(
            animalType,
            currentCount,
            Map.of(
                "wheat", this.inventoryController.countMatchingTarget("wheat"),
                "carrot", this.inventoryController.countMatchingTarget("carrot"),
                "wheat_seeds", this.inventoryController.countMatchingTarget("wheat_seeds")
            )
        );
        return preview.sufficient();
    }

    private String firstNonBlank(String... statuses) {
        if (statuses == null) {
            return "";
        }
        for (String status : statuses) {
            if (status != null && !status.isBlank()) {
                return status;
            }
        }
        return "";
    }

    private String notifyTradeController() {
        if (this.tradeTaskController == null) {
            return "";
        }
        String status = "";
        int wool = this.inventoryController.countMatchingTarget("wool");
        int leather = this.inventoryController.countMatchingTarget("leather");
        int milk = this.inventoryController.countMatchingTarget("milk_bucket");
        if (wool >= 16) {
            status = this.tradeTaskController.registerSupplyCandidate("wool", wool, "animal");
        }
        if (leather >= 8) {
            status = this.tradeTaskController.registerSupplyCandidate("leather", leather, "animal");
        }
        if (milk >= 8 && status.isBlank()) {
            status = this.tradeTaskController.registerSupplyCandidate("milk_bucket", milk, "animal");
        }
        return status;
    }

    static boolean isOvercrowded(int nearbyCount) {
        return nearbyCount >= 20;
    }

    static String overcrowdingMessage(String animalType, int count) {
        return "animal:overcrowded:" + animalType + ":" + count;
    }

    static Optional<String> checkOvercrowding(int animalCount) {
        if (animalCount > MAX_ANIMALS_PER_PEN) {
            return Optional.of("animal:overcrowded:count=" + animalCount + ":max=" + MAX_ANIMALS_PER_PEN);
        }
        return Optional.empty();
    }

    static boolean shouldCull(String animalType, int currentCount, int targetCount) {
        return currentCount >= Math.ceil(targetCount * CULL_THRESHOLD_RATIO) && getCullCount(currentCount, targetCount) > 0;
    }

    static int getCullCount(int currentCount, int targetCount) {
        int desiredCull = Math.max(0, currentCount - Math.max(targetCount, MIN_KEEP));
        int maxAllowedCull = Math.max(0, currentCount - MIN_KEEP);
        return Math.min(desiredCull, maxAllowedCull);
    }

    static String cullRecommendationStatusCode(String animalType, int count) {
        return "animal:cull_recommended:" + animalType + ":" + Math.max(0, count);
    }

    static String populationPlannerStatus(String animalType, int current, int target) {
        if (current < target) {
            return "animal:population_plan:" + animalType + ":under";
        }
        if (current > target) {
            return "animal:population_plan:" + animalType + ":over";
        }
        return "animal:population_plan:" + animalType + ":optimal";
    }

    static String feedItemForAnimal(String animalType) {
        if (animalType == null || animalType.isBlank()) {
            return "";
        }
        return ANIMAL_FEED.getOrDefault(animalType.toLowerCase(java.util.Locale.ROOT), "");
    }

    static int calculateBreedCount(String animalType, Map<String, Integer> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return 0;
        }
        String feedItem = feedItemForAnimal(animalType);
        if (feedItem.isBlank()) {
            return 0;
        }
        return Math.max(0, inventory.getOrDefault(feedItem, 0) / FEED_PER_BREED);
    }

    static String overallAnimalGrade(Map<String, Integer> populations, Map<String, Integer> targets) {
        if (populations == null || populations.isEmpty()) {
            return "CRITICAL";
        }
        boolean critical = populations.entrySet().stream()
            .anyMatch(entry -> entry.getValue() <= 0 || checkOvercrowding(entry.getValue()).isPresent());
        if (critical) {
            return "CRITICAL";
        }
        boolean warning = populations.entrySet().stream()
            .anyMatch(entry -> entry.getValue() < targets.getOrDefault(entry.getKey(), DEFAULT_TARGET));
        return warning ? "WARNING" : "HEALTHY";
    }

    static List<String> animalManagementReport(Map<String, Integer> populations, Map<String, Integer> targets) {
        if (populations == null || populations.isEmpty()) {
            return List.of("animal:report:empty", "animal:grade:CRITICAL");
        }
        List<String> report = populations.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(entry -> "animal:report:" + entry.getKey() + "=" + entry.getValue() + "/" + targets.getOrDefault(entry.getKey(), DEFAULT_TARGET))
            .toList();
        List<String> summary = new java.util.ArrayList<>(report);
        summary.add("animal:grade:" + overallAnimalGrade(populations, targets));
        return summary;
    }

    static boolean shouldSwitchStrategyAfterFailures(int consecutiveFailures) {
        return consecutiveFailures >= 3;
    }

    static boolean isBreedCooldownExpired(long lastBreedTick, long currentTick) {
        return (currentTick - lastBreedTick) >= 6000L;
    }

    static long computeBreedCooldownRemaining(long lastBreedTick, long currentTick) {
        return Math.max(0L, 6000L - (currentTick - lastBreedTick));
    }

    static boolean canBreedPair(int animalCount, int foodCount) {
        return animalCount >= 2 && foodCount >= 2;
    }

    static boolean didConsumeBreedingFood(int beforeFood, int afterFood, int pairsAttempted) {
        return (beforeFood - afterFood) >= pairsAttempted;
    }

    static String breedingFoodShortageMessage(String animalType, int missingFood) {
        return "animal:breed_food_missing:" + animalType + ":" + missingFood;
    }

    static String breedingSuccessMessage(String animalType) {
        return "animal:breed:" + animalType + ":growth=24000:cooldown=6000";
    }

    static long breedingCooldownTicks() {
        return 6000L;
    }

    static String animalFailureStrategyStage(int failures) {
        if (failures >= 6) return "abort";
        if (failures >= 3) return "switch";
        return "continue";
    }

    static int missingBreedingFoodCount(int available, int needed) {
        return Math.max(0, needed - available);
    }

    static boolean needsBreeding(int current, int target) {
        return current < target;
    }

    static boolean isOverpopulated(int current, int max) {
        return current > max * 2;
    }

    static String populationStatusCode(String type, int current, int target) {
        return "animal:population:" + type + ":" + current + "/" + target;
    }

    static long computeBreedingReadyTick(long lastBreedTick, long cooldown) {
        return lastBreedTick + cooldown;
    }

    static boolean isBreedingOnCooldown(long readyTick, long currentTick) {
        return currentTick < readyTick;
    }

    static String breedingCooldownStatusCode(String type, long remaining) {
        return "animal:breeding_cooldown:" + type + ":" + remaining;
    }

    static int computeFeedNeeded(int pairs, int foodPerPair) {
        return pairs * foodPerPair;
    }

    static int computeFeedShortage(int needed, int available) {
        return Math.max(0, needed - available);
    }

    static String feedShortageStatusCode(String food, int shortage) {
        return "animal:feed_shortage:" + food + ":" + shortage;
    }

    public enum AnimalPurpose { FOOD, RESOURCE, TRANSPORT, PET }

    static java.util.List<AnimalPurpose> classifyAnimal(String type) {
        if (type == null) return java.util.List.of();
        return switch (type.toLowerCase(java.util.Locale.ROOT)) {
            case "cow", "mooshroom" -> java.util.List.of(AnimalPurpose.FOOD, AnimalPurpose.RESOURCE);
            case "pig" -> java.util.List.of(AnimalPurpose.FOOD);
            case "chicken" -> java.util.List.of(AnimalPurpose.FOOD, AnimalPurpose.RESOURCE);
            case "sheep" -> java.util.List.of(AnimalPurpose.RESOURCE);
            case "horse", "donkey", "mule" -> java.util.List.of(AnimalPurpose.TRANSPORT);
            case "cat", "wolf" -> java.util.List.of(AnimalPurpose.PET);
            default -> java.util.List.of();
        };
    }

    static boolean isForPurpose(String type, AnimalPurpose purpose) {
        return classifyAnimal(type).contains(purpose);
    }

    static String animalPurposeStatusCode(String type, java.util.List<AnimalPurpose> purposes) {
        return "animal:purpose:" + type + ":" + purposes.stream().map(Enum::name).collect(java.util.stream.Collectors.joining(","));
    }

    static long computeGrowthDuration(long bornTick, long grownTick) {
        return Math.max(0L, grownTick - bornTick);
    }

    static String babyGrowthOutcomeKey(String type) {
        return "animal_growth_" + type;
    }

    static String babyGrowthStatusCode(String type, long remainingTicks) {
        return "animal:baby_growth:" + type + ":" + remainingTicks;
    }

    static int detectEscaped(int before, int after) {
        return Math.max(0, before - after);
    }

    static String escapedStatusCode(String type, int count) {
        return "animal:escaped:" + type + ":" + count;
    }

    static boolean isOptimalBreedingTime(int current, int target, boolean overcrowded, int maxCapacity, int foodAvailable) {
        return current < target && !overcrowded && foodAvailable >= 2;
    }

    static int recommendedBreedingRounds(int current, int target, int maxCapacity, int foodAvailable) {
        int needed = Math.max(0, target - current);
        int maxByCapacity = Math.max(0, maxCapacity - current);
        return Math.min(needed, maxByCapacity);
    }

    static String breedingRecommendationStatusCode(String type, int rounds) {
        return "animal:breed_recommend:" + type + ":" + rounds;
    }

    static boolean isThreatNearAnimals(int nearbyHostiles) {
        return nearbyHostiles > 0;
    }

    static String threatDetectedStatusCode(String threatType, int distance) {
        return "animal:threat_detected:" + threatType + ":" + distance;
    }

    static String protectionModeStatusCode() {
        return "animal:protection_mode:active";
    }

    static boolean isFenceBlock(String blockId) {
        return blockId != null && blockId.toLowerCase(java.util.Locale.ROOT).contains("fence");
    }

    static String fenceGapStatusCode(int gapCount) {
        return "animal:fence_gap:" + gapCount;
    }

    static boolean hasFenceGap(int enclosedBlocks, int totalPerimeter) {
        return enclosedBlocks < totalPerimeter;
    }

    static String animalStatsStatusCode(java.util.Map<String, Integer> stats) {
        return "animal:stats:" + stats.entrySet().stream()
            .sorted(java.util.Comparator.comparing(java.util.Map.Entry::getKey))
            .map(e -> e.getKey() + "=" + e.getValue())
            .collect(java.util.stream.Collectors.joining(":"));
    }

    static String formatAnimalStatsEntry(String type, int count) {
        return type + "=" + count;
    }

    static int computeOptimalBreedCount(int current, int target, int maxCapacity) {
        if (current < 0 || target <= 0 || current >= maxCapacity || current >= target) return 0;
        int needed = target - current;
        int allowed = maxCapacity - current;
        return Math.min(needed, allowed);
    }

    static String animalFarmStatusCode(String animalType, int penArea, String statsCode) {
        return "animal:farm:type=" + animalType + ":pen_area=" + Math.max(0, penArea) + ":" + statsCode;
    }
}
