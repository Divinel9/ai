package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.ai.CompanionPerceptionSystem;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.dialogue.RegistryLexicon;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.observation.dynamic.DynamicScanRadius;
import dev.aicompanion.mod.observation.autonomy.AnimalOvercrowdingDetector;
import dev.aicompanion.mod.observation.autonomy.CreeperDistanceKeeper;
import dev.aicompanion.mod.observation.autonomy.DangerWarningProposer;
import dev.aicompanion.mod.observation.autonomy.FallPreventionChecker;
import dev.aicompanion.mod.observation.autonomy.HarvestDetector;
import dev.aicompanion.mod.observation.autonomy.InventoryFullDetector;
import dev.aicompanion.mod.observation.autonomy.ItemDiscoveryReporter;
import dev.aicompanion.mod.observation.autonomy.LavaAvoidancePlanner;
import dev.aicompanion.mod.observation.autonomy.LowHealthWarner;
import dev.aicompanion.mod.observation.autonomy.StructureDiscoveryReporter;
import dev.aicompanion.mod.observation.autonomy.ThreatRetreatDecider;
import dev.aicompanion.mod.observation.autonomy.ToolDurabilityWarner;
import dev.aicompanion.mod.observation.autonomy.VillagerDetector;
import dev.aicompanion.mod.observation.autonomy.WaterEscapePlanner;
import dev.aicompanion.mod.observation.autonomy.WeatherPreparationSuggester;
import dev.aicompanion.mod.observation.hazard.ExplosionDetector;
import dev.aicompanion.mod.observation.hazard.EnvironmentRiskMap;
import dev.aicompanion.mod.observation.hazard.FireDetector;
import dev.aicompanion.mod.observation.hazard.DangerCorridorMapper;
import dev.aicompanion.mod.observation.hazard.SafePathFinder;
import dev.aicompanion.mod.observation.hazard.SafeZoneDetector;
import dev.aicompanion.mod.observation.hazard.SafeZoneIdentifier;
import dev.aicompanion.mod.observation.hazard.WeatherRiskAssessor;
import dev.aicompanion.mod.observation.player.NearbyPlayerDetector;
import dev.aicompanion.mod.observation.priority.ObservationPrioritizer;
import dev.aicompanion.mod.observation.queue.ObservationEventQueue;
import dev.aicompanion.mod.observation.report.CompanionStatusReport;
import dev.aicompanion.mod.observation.report.EnvironmentReporter;
import dev.aicompanion.mod.observation.reporting.ReportFrequencyController;
import dev.aicompanion.mod.observation.scanner.BossMobDetector;
import dev.aicompanion.mod.observation.scanner.DayNightDetector;
import dev.aicompanion.mod.observation.scanner.DeepslateDetector;
import dev.aicompanion.mod.observation.scanner.ExperienceOrbDetector;
import dev.aicompanion.mod.observation.scanner.BiomeEntryDetector;
import dev.aicompanion.mod.observation.scanner.LightLevelAnalyzer;
import dev.aicompanion.mod.observation.scanner.OreDetector;
import dev.aicompanion.mod.observation.scanner.RareMobDetector;
import dev.aicompanion.mod.observation.scanner.StructureClassifier;
import dev.aicompanion.mod.observation.scanner.TraversabilityAnalyzer;
import dev.aicompanion.mod.observation.scanner.WeatherChangeDetector;
import dev.aicompanion.mod.observation.status.StatusEffectDetector;
import dev.aicompanion.mod.observation.threat.HostileClusterDetector;
import dev.aicompanion.mod.observation.threat.HostilePatrolAnalyzer;
import dev.aicompanion.mod.observation.threat.MobSpawnDensityTracker;
import dev.aicompanion.mod.observation.threat.PhantomSpawnRiskCalculator;
import dev.aicompanion.mod.observation.threat.RaidWarningSystem;
import dev.aicompanion.mod.observation.threat.SpawnerTracker;
import dev.aicompanion.mod.observation.threat.ThreatPredictor;
import dev.aicompanion.mod.observation.threat.ChunkDangerRater;
import dev.aicompanion.mod.observation.threat.WardenProximityAlert;
import dev.aicompanion.mod.observation.visibility.NightVisionLimiter;
import dev.aicompanion.mod.observation.player.PlayerHungerDetector;
import dev.aicompanion.mod.observation.player.PlayerHealthDetector;
import dev.aicompanion.mod.observation.player.PlayerBehaviorAnalyzer;
import dev.aicompanion.mod.task.learning.EnvironmentRiskTracker;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LightType;

public final class ObservationReportHandler {
    private static final double INSPECT_RANGE = 6.0D;
    private static final double COUNT_RANGE = 32.0D;
    private static final long AUTONOMOUS_HOSTILE_REPORT_INTERVAL_TICKS = 1200L;
    private static final int ESTIMATED_CAPACITY_SLOTS = 36;
    static final double VILLAGE_DETECT_RANGE = 48.0D;
    static final int VILLAGE_MIN_VILLAGERS = 5;
    static final double VILLAGE_DEDUP_RANGE = 32.0D;
    static final double DUNGEON_DETECT_RANGE = 16.0D;
    static final int DUNGEON_MIN_MOSSY = 3;
    static final int DEEP_AREA_THRESHOLD = -40;
    static final long NIGHT_START_TICK = 13000L;
    static final long DAWN_TICK = 23000L;
    static final double ANIMAL_CROWD_RANGE = 16.0D;
    static final int ANIMAL_CROWD_THRESHOLD = 15;
    static final double EXPLOSION_DETECT_RANGE = 16.0D;
    static final int EXPLOSION_COOLDOWN_TICKS = 60;
    static final double FIRE_DETECT_RANGE = 12.0D;
    static final int FIRE_MIN_COUNT = 3;
    static final int FIRE_COOLDOWN_TICKS = 200;
    static final double LAVA_DETECT_RANGE = 8.0D;
    static final int LAVA_COOLDOWN_TICKS = 400;
    static final int HUNGER_WARNING_THRESHOLD = 8;
    static final int HUNGER_COOLDOWN_TICKS = 600;
    static final int INVENTORY_FULL_THRESHOLD = 3;
    static final int INVENTORY_FULL_COOLDOWN_TICKS = 1200;
    static final double RARE_MOB_DETECT_RANGE = 24.0D;
    static final int RARE_MOB_COOLDOWN_TICKS = 2400;
    static final double XP_ORB_DETECT_RANGE = 8.0D;
    static final int XP_ORB_MIN_COUNT = 3;
    static final int XP_ORB_COOLDOWN_TICKS = 200;
    static final Set<String> RARE_MOBS = Set.of("enderman", "witch", "evoker", "vindicator", "warden", "elder_guardian");
    private static final String LOG_PREFIX = "[AI-COMPANION]";
    private static final int MAX_LOG_MESSAGE_LENGTH = 500;
    private static final int LOG_RATE_LIMIT_PER_MINUTE = 60;
    private static final String THREAT_NORMAL = "[정상]";
    private static final String THREAT_CAUTION = "[주의]";
    private static final String THREAT_DANGER = "[위험]";
    private static final String THREAT_CRITICAL = "[긴박]";
    private static final String TAG_DANGER = THREAT_DANGER + " ";
    private static final String TAG_CAUTION = THREAT_CAUTION + " ";
    private static final String TAG_CRITICAL = THREAT_CRITICAL + " ";
    private static final Pattern SUMMARY_ENTRY_PATTERN = Pattern.compile("(\\d+)x([^,]+)");
    private static final String NBT_OBSERVATION_REPORT_KEY = "observation_report_state";
    private final ThreatPredictor threatPredictor = new ThreatPredictor();
    private final EnvironmentReporter environmentReporter = new EnvironmentReporter();
    private final ObservationPrioritizer observationPrioritizer = new ObservationPrioritizer();
    private final DynamicScanRadius dynamicScanRadius = new DynamicScanRadius();
    private final NightVisionLimiter nightVisionLimiter = new NightVisionLimiter();
    private final ReportFrequencyController reportFrequencyController = new ReportFrequencyController();
    private final ThreatRetreatDecider threatRetreatDecider = new ThreatRetreatDecider();
    private final LavaAvoidancePlanner lavaAvoidancePlanner = new LavaAvoidancePlanner();
    private final CreeperDistanceKeeper creeperDistanceKeeper = new CreeperDistanceKeeper();
    private final FallPreventionChecker fallPreventionChecker = new FallPreventionChecker();
    private final WaterEscapePlanner waterEscapePlanner = new WaterEscapePlanner();
    private final HarvestDetector harvestDetector = new HarvestDetector();
    private final VillagerDetector villagerDetector = new VillagerDetector();
    private final DangerWarningProposer dangerWarningProposer = new DangerWarningProposer();
    private final ItemDiscoveryReporter itemDiscoveryReporter = new ItemDiscoveryReporter();
    private final WeatherPreparationSuggester weatherPreparationSuggester = new WeatherPreparationSuggester();
    private final StructureDiscoveryReporter structureDiscoveryReporter = new StructureDiscoveryReporter();
    private final AnimalOvercrowdingDetector animalOvercrowdingDetector = new AnimalOvercrowdingDetector();
    private final InventoryFullDetector inventoryFullDetector = new InventoryFullDetector();
    private final ToolDurabilityWarner toolDurabilityWarner = new ToolDurabilityWarner();
    private final LowHealthWarner lowHealthWarner = new LowHealthWarner();
    private final DeepslateDetector deepslateDetector = new DeepslateDetector();
    private final DayNightDetector dayNightDetector = new DayNightDetector();
    private final WeatherChangeDetector weatherChangeDetector = new WeatherChangeDetector();
    private final ExplosionDetector explosionDetector = new ExplosionDetector();
    private final FireDetector fireDetector = new FireDetector();
    private final EnvironmentRiskMap environmentRiskMap = new EnvironmentRiskMap();
    private final DangerCorridorMapper dangerCorridorMapper = new DangerCorridorMapper();
    private final SafePathFinder safePathFinder = new SafePathFinder();
    private final SafeZoneDetector safeZoneDetector = new SafeZoneDetector();
    private final SafeZoneIdentifier safeZoneIdentifier = new SafeZoneIdentifier();
    private final StatusEffectDetector statusEffectDetector = new StatusEffectDetector();
    private final PlayerHungerDetector playerHungerDetector = new PlayerHungerDetector();
    private final PlayerHealthDetector playerHealthDetector = new PlayerHealthDetector();
    private final PlayerBehaviorAnalyzer playerBehaviorAnalyzer = new PlayerBehaviorAnalyzer();
    private final NearbyPlayerDetector nearbyPlayerDetector = new NearbyPlayerDetector();
    private final RareMobDetector rareMobDetector = new RareMobDetector();
    private final ExperienceOrbDetector experienceOrbDetector = new ExperienceOrbDetector();
    private final BiomeEntryDetector biomeEntryDetector = new BiomeEntryDetector();
    private final HostileClusterDetector hostileClusterDetector = new HostileClusterDetector();
    private final HostilePatrolAnalyzer hostilePatrolAnalyzer = new HostilePatrolAnalyzer();
    private final MobSpawnDensityTracker mobSpawnDensityTracker = new MobSpawnDensityTracker();
    private final RaidWarningSystem raidWarningSystem = new RaidWarningSystem();
    private final ChunkDangerRater chunkDangerRater = new ChunkDangerRater();
    private final WardenProximityAlert wardenProximityAlert = new WardenProximityAlert();
    private final SpawnerTracker spawnerTracker = new SpawnerTracker();
    private final PhantomSpawnRiskCalculator phantomSpawnRiskCalculator = new PhantomSpawnRiskCalculator();
    private final BossMobDetector bossMobDetector = new BossMobDetector();
    private final OreDetector oreDetector = new OreDetector();
    private final StructureClassifier structureClassifier = new StructureClassifier();
    private final TraversabilityAnalyzer traversabilityAnalyzer = new TraversabilityAnalyzer();
    private final LightLevelAnalyzer lightLevelAnalyzer = new LightLevelAnalyzer();
    private final WeatherRiskAssessor weatherRiskAssessor = new WeatherRiskAssessor();
    private final CompanionStatusReport companionStatusReport = new CompanionStatusReport();
    private final ObservationEventQueue observationEventQueue = new ObservationEventQueue();
    private final CompanionPerceptionSystem directPerception = new CompanionPerceptionSystem();
    private int ticksSinceLastReport;
    private boolean inDeepArea;
    private boolean wasNight;
    private boolean wasRaining;
    private int explosionCooldown;
    private int fireCooldown;
    private int hungerCooldown;
    private int inventoryFullCooldown;
    private int lavaCooldown;
    private int xpOrbCooldown;
    private String lastBiomeId = "";
    private int previousObservedY = Integer.MAX_VALUE;
    private long previousObservedTime = Long.MIN_VALUE;
    private String previousObservedWeather = "";
    private final Map<String, Integer> rareMobCooldowns = new HashMap<>();
    private UUID pendingIdleItemId;
    private BlockPos pendingIdleCropPos;
    private long lastCompanionStatusTick = Long.MIN_VALUE;
    private static final int RUN_INTERVAL = 100;
    private static final int REPORT_OFFSET = 20;
    private static final int CACHE_VALID_TICKS = 100;
    private long lastCachedReportTick = Long.MIN_VALUE;
    private String cachedAutonomousSummary = "";
    private final Map<String, LogWindow> logWindows = new HashMap<>();
    private final ArrayDeque<String> recentVisibleObservationCodes = new ArrayDeque<>();
    private final Map<String, Long> visibleObservationCooldowns = new HashMap<>();
    private boolean visibleNightAnnounced;
    private boolean visibleRainingAnnounced;
    private String visibleBiomeId = "";

    public String reportInventory(CompanionEntity companion) {
        return formatInventoryReport(companion.getBehaviorSettings().getLastInventorySummary());
    }

    public String interactiveScanAreaStatus(CompanionEntity companion, String filter) {
        if (companion == null) {
            return "";
        }
        String resolvedTarget = resolveEntityFilter(filter);
        List<String> nearbyEntityIds = companion.getWorld().getOtherEntities(
            companion,
            new Box(companion.getBlockPos()).expand(COUNT_RANGE),
            entity -> entity.isAlive() && !entity.isSpectator() && companion.canSee(entity)
        ).stream()
            .map(entity -> Registries.ENTITY_TYPE.getId(entity.getType()).getPath())
            .toList();
        String status = buildScanAreaStatus(nearbyEntityIds, resolvedTarget);
        return emitManagedReport(companion, "explore", status, true);
    }

    public String interactiveInventoryReportStatus(CompanionEntity companion) {
        if (companion == null) {
            return "";
        }
        String status = buildInventoryReportStatus(companion.getBehaviorSettings().getLastInventorySummary());
        return emitManagedReport(companion, "peace", status, true);
    }

    public String interactiveTimeWeatherStatus(ServerWorld world, CompanionEntity companion) {
        if (world == null) {
            return "";
        }
        String status = buildTimeWeatherStatus(world.getTimeOfDay(), world.isRaining(), world.isThundering());
        return companion == null ? status : emitManagedReport(companion, "explore", status, true);
    }

    public String interactiveInspectTargetStatus(CompanionEntity companion) {
        if (companion == null) {
            return "";
        }
        HitResult blockHit = companion.raycast(INSPECT_RANGE, 0.0F, false);
        Entity focusedEntity = findFocusedEntity(companion);
        String status;
        if (focusedEntity != null) {
            String entityId = Registries.ENTITY_TYPE.getId(focusedEntity.getType()).getPath();
            if (focusedEntity instanceof LivingEntity living) {
                status = buildInspectTargetEntityStatus(entityId, living.getHealth(), living.getMaxHealth());
            } else {
                status = buildInspectTargetEntityStatus(entityId, 0.0F, 0.0F);
            }
        } else if (blockHit instanceof BlockHitResult blockHitResult) {
            BlockPos pos = blockHitResult.getBlockPos();
            BlockState state = companion.getWorld().getBlockState(pos);
            String blockId = Registries.BLOCK.getId(state.getBlock()).getPath();
            status = buildInspectTargetBlockStatus(blockId);
        } else {
            status = buildInspectTargetNoneStatus();
        }
        return emitManagedReport(companion, "explore", status, true);
    }

    public List<String> recentReportContext(int limit) {
        return this.reportFrequencyController.recentReportContext(limit);
    }

    public List<String> recentVisibleObservationContext(int limit) {
        if (limit <= 0 || this.recentVisibleObservationCodes.isEmpty()) {
            return List.of();
        }
        List<String> context = new ArrayList<>();
        int remaining = limit;
        for (String code : this.recentVisibleObservationCodes) {
            if (code == null || code.isBlank()) {
                continue;
            }
            context.add(code);
            remaining--;
            if (remaining <= 0) {
                break;
            }
        }
        return List.copyOf(context);
    }

    public void writeNbt(NbtCompound root) {
        if (root == null) {
            return;
        }
        NbtCompound state = new NbtCompound();
        state.putInt("TicksSinceLastReport", this.ticksSinceLastReport);
        state.putBoolean("InDeepArea", this.inDeepArea);
        state.putBoolean("WasNight", this.wasNight);
        state.putBoolean("WasRaining", this.wasRaining);
        state.putInt("PreviousObservedY", this.previousObservedY);
        state.putLong("PreviousObservedTime", this.previousObservedTime);
        state.putString("PreviousObservedWeather", this.previousObservedWeather);
        state.putString("LastBiomeId", this.lastBiomeId);
        state.putLong("LastCompanionStatusTick", this.lastCompanionStatusTick);
        state.putLong("LastCachedReportTick", this.lastCachedReportTick);
        state.putString("CachedAutonomousSummary", this.cachedAutonomousSummary);
        state.putBoolean("VisibleNightAnnounced", this.visibleNightAnnounced);
        state.putBoolean("VisibleRainingAnnounced", this.visibleRainingAnnounced);
        state.putString("VisibleBiomeId", this.visibleBiomeId);
        state.putString("VisibleRecentCodes", String.join("|", this.recentVisibleObservationCodes));
        this.reportFrequencyController.writeNbt(state);
        root.put(NBT_OBSERVATION_REPORT_KEY, state);
    }

    public void readNbt(NbtCompound root) {
        if (root == null || !root.contains(NBT_OBSERVATION_REPORT_KEY)) {
            return;
        }
        NbtCompound state = root.getCompound(NBT_OBSERVATION_REPORT_KEY);
        this.ticksSinceLastReport = state.getInt("TicksSinceLastReport");
        this.inDeepArea = state.getBoolean("InDeepArea");
        this.wasNight = state.getBoolean("WasNight");
        this.wasRaining = state.getBoolean("WasRaining");
        this.previousObservedY = state.contains("PreviousObservedY") ? state.getInt("PreviousObservedY") : Integer.MAX_VALUE;
        this.previousObservedTime = state.contains("PreviousObservedTime") ? state.getLong("PreviousObservedTime") : Long.MIN_VALUE;
        this.previousObservedWeather = state.getString("PreviousObservedWeather");
        this.lastBiomeId = state.getString("LastBiomeId");
        this.lastCompanionStatusTick = state.contains("LastCompanionStatusTick") ? state.getLong("LastCompanionStatusTick") : Long.MIN_VALUE;
        this.lastCachedReportTick = state.contains("LastCachedReportTick") ? state.getLong("LastCachedReportTick") : Long.MIN_VALUE;
        this.cachedAutonomousSummary = state.getString("CachedAutonomousSummary");
        this.visibleNightAnnounced = state.getBoolean("VisibleNightAnnounced");
        this.visibleRainingAnnounced = state.getBoolean("VisibleRainingAnnounced");
        this.visibleBiomeId = state.getString("VisibleBiomeId");
        this.recentVisibleObservationCodes.clear();
        String recentCodes = state.getString("VisibleRecentCodes");
        if (recentCodes != null && !recentCodes.isBlank()) {
            for (String code : recentCodes.split("\\|")) {
                if (code == null || code.isBlank()) {
                    continue;
                }
                if (this.recentVisibleObservationCodes.size() >= 8) {
                    break;
                }
                this.recentVisibleObservationCodes.addLast(code);
            }
        }
        this.reportFrequencyController.readNbt(state);
    }

    public String formatLogMessage(String subsystem, String level, String message) {
        String safeSubsystem = subsystem == null || subsystem.isBlank() ? "observation" : subsystem.trim().toUpperCase(Locale.ROOT);
        String safeLevel = level == null || level.isBlank() ? "INFO" : level.trim().toUpperCase(Locale.ROOT);
        String safeMessage = message == null ? "" : message.replaceAll("\\s+", " ").trim();
        if (safeMessage.length() > MAX_LOG_MESSAGE_LENGTH) {
            safeMessage = safeMessage.substring(0, MAX_LOG_MESSAGE_LENGTH);
        }
        return LOG_PREFIX + "[" + safeSubsystem + "][" + safeLevel + "] " + safeMessage;
    }

    public boolean shouldLog(String subsystem, long currentTick) {
        String key = subsystem == null || subsystem.isBlank() ? "observation" : subsystem.toLowerCase(Locale.ROOT);
        LogWindow window = this.logWindows.get(key);
        if (window == null || currentTick - window.windowStartTick() >= 1200L) {
            this.logWindows.put(key, new LogWindow(Math.max(0L, currentTick), 0));
            return true;
        }
        return window.count() < LOG_RATE_LIMIT_PER_MINUTE;
    }

    public Optional<String> recordLog(String subsystem, String level, String message, long currentTick) {
        if (!shouldLog(subsystem, currentTick)) {
            return Optional.empty();
        }
        String key = subsystem == null || subsystem.isBlank() ? "observation" : subsystem.toLowerCase(Locale.ROOT);
        LogWindow window = this.logWindows.getOrDefault(key, new LogWindow(Math.max(0L, currentTick), 0));
        this.logWindows.put(key, new LogWindow(window.windowStartTick(), window.count() + 1));
        return Optional.of(formatLogMessage(subsystem, level, message));
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - REPORT_OFFSET, RUN_INTERVAL) == 0L;
    }

    public String cacheAutonomousSummary(String summary, long tick) {
        if (summary == null || summary.isBlank()) {
            return this.cachedAutonomousSummary;
        }
        if (!shouldRun(tick) && tick - this.lastCachedReportTick <= CACHE_VALID_TICKS) {
            return this.cachedAutonomousSummary;
        }
        this.lastCachedReportTick = Math.max(0L, tick);
        this.cachedAutonomousSummary = summary;
        return this.cachedAutonomousSummary;
    }

    public String reportTimeWeather(ServerWorld world) {
        return describeTimeWeather(world.getTimeOfDay(), world.isRaining(), world.isThundering());
    }

    public String countEntities(CompanionEntity companion, String filter) {
        String resolvedTarget = resolveEntityFilter(filter);
        List<String> nearbyEntityIds = companion.getWorld().getOtherEntities(
            companion,
            new Box(companion.getBlockPos()).expand(COUNT_RANGE),
            entity -> entity.isAlive() && !entity.isSpectator()
        ).stream()
            .map(entity -> Registries.ENTITY_TYPE.getId(entity.getType()).getPath())
            .toList();
        return formatEntityCountReport(nearbyEntityIds, resolvedTarget);
    }

    public String inspectTarget(CompanionEntity companion) {
        HitResult blockHit = companion.raycast(INSPECT_RANGE, 0.0F, false);
        Entity focusedEntity = findFocusedEntity(companion);
        if (focusedEntity != null) {
            String entityId = Registries.ENTITY_TYPE.getId(focusedEntity.getType()).getPath();
            if (focusedEntity instanceof LivingEntity living) {
                return "앞에 체력 " + formatHealthValue(living.getHealth()) + "/" + formatHealthValue(living.getMaxHealth())
                    + "인 " + displayEntityName(entityId) + "가 있어요";
            }
            return "앞에 " + displayEntityName(entityId) + "가 있어요";
        }
        if (blockHit instanceof BlockHitResult blockHitResult) {
            BlockPos pos = blockHitResult.getBlockPos();
            BlockState state = companion.getWorld().getBlockState(pos);
            String blockId = Registries.BLOCK.getId(state.getBlock()).getPath();
            return "앞에 " + displayBlockName(blockId) + "이 있어요";
        }
        return "시선 앞에서 확인할 대상이 없어요";
    }

    static String buildScanAreaStatus(List<String> entityIds, String resolvedFilter) {
        String safeFilter = sanitizeStatusToken(resolvedFilter == null || resolvedFilter.isBlank() ? "all" : resolvedFilter);
        Map<String, Integer> counts = entityTypeCounts(entityIds, resolvedFilter);
        int count = counts.values().stream().mapToInt(Integer::intValue).sum();
        String top = counts.keySet().stream().findFirst().map(ObservationReportHandler::sanitizeStatusToken).orElse(safeFilter);
        return "observation:scan_area:filter=" + safeFilter + ":count=" + Math.max(0, count) + ":top=" + top;
    }

    static String buildInventoryReportStatus(String summary) {
        Map<String, Integer> items = parseInventorySummary(summary);
        int usedSlots = items.size();
        int tools = 0;
        int resources = 0;
        int food = 0;
        String top = "none";
        int topCount = -1;
        for (Map.Entry<String, Integer> entry : items.entrySet()) {
            String category = inventoryCategory(entry.getKey());
            switch (category) {
                case "tool" -> tools++;
                case "food" -> food++;
                default -> resources++;
            }
            if (entry.getValue() > topCount) {
                top = sanitizeStatusToken(entry.getKey());
                topCount = entry.getValue();
            }
        }
        return "observation:inventory_report:free="
            + Math.max(0, ESTIMATED_CAPACITY_SLOTS - usedSlots)
            + ":tools="
            + tools
            + ":resources="
            + resources
            + ":food="
            + food
            + ":top="
            + top;
    }

    static String buildTimeWeatherStatus(long timeOfDay, boolean raining, boolean thundering) {
        return "observation:time_weather:phase="
            + dayPhase(timeOfDay)
            + ":weather="
            + weatherPhase(raining, thundering);
    }

    static String buildInspectTargetEntityStatus(String entityId, float health, float maxHealth) {
        String safeEntity = sanitizeStatusToken(normalizeEntityId(entityId));
        if (maxHealth > 0.0F) {
            return "observation:inspect_target:type=entity:id="
                + safeEntity
                + ":health="
                + String.format(java.util.Locale.ROOT, "%.1f", (double) health)
                + ":max_health="
                + String.format(java.util.Locale.ROOT, "%.1f", (double) maxHealth);
        }
        return "observation:inspect_target:type=entity:id=" + safeEntity;
    }

    static String buildInspectTargetBlockStatus(String blockId) {
        return "observation:inspect_target:type=block:id=" + sanitizeStatusToken(blockId);
    }

    static String buildInspectTargetNoneStatus() {
        return "observation:inspect_target:type=none";
    }

    static String formatInventoryReport(String summary) {
        Map<String, Integer> items = parseInventorySummary(summary);
        if (items.isEmpty()) {
            return "도구: 없음 / 자원: 없음 / 음식: 없음 / 빈 슬롯 " + ESTIMATED_CAPACITY_SLOTS;
        }
        int usedSlots = items.values().stream().mapToInt(count -> 1).sum();
        return formatCategorizedInventoryReport(items) + " / 빈 슬롯 " + Math.max(0, ESTIMATED_CAPACITY_SLOTS - usedSlots);
    }

    static Map<String, Integer> parseInventorySummary(String summary) {
        Map<String, Integer> parsed = new LinkedHashMap<>();
        if (summary == null || summary.isBlank() || "empty".equalsIgnoreCase(summary.trim())) {
            return parsed;
        }
        Matcher matcher = SUMMARY_ENTRY_PATTERN.matcher(summary);
        while (matcher.find()) {
            int count = Integer.parseInt(matcher.group(1));
            String id = matcher.group(2).trim();
            parsed.merge(humanizeItemId(id), count, Integer::sum);
        }
        return parsed;
    }

    static String describeTimeWeather(long timeOfDay, boolean raining, boolean thundering) {
        long normalized = Math.floorMod(timeOfDay, 24000L);
        String timeText;
        if (normalized < 1000L) {
            timeText = "새벽";
        } else if (normalized < 12000L) {
            timeText = "낮";
        } else if (normalized < 13000L) {
            timeText = "황혼";
        } else {
            timeText = "밤";
        }
        String weatherText = thundering ? "천둥이 치고 있어요" : (raining ? "비가 와요" : "날씨는 맑아요");
        return "지금은 " + timeText + "이고 " + weatherText;
    }

    static String resolveEntityFilter(String filter) {
        if (filter == null || filter.isBlank()) {
            return "";
        }
        String resolved = RegistryLexicon.resolveEntity(filter);
        return resolved.isBlank() ? filter.trim().toLowerCase(Locale.ROOT) : resolved;
    }

    static int countMatchingEntityIds(List<String> entityIds, String resolvedFilter) {
        if (entityIds == null || entityIds.isEmpty()) {
            return 0;
        }
        String normalizedFilter = resolvedFilter == null ? "" : resolvedFilter.trim().toLowerCase(Locale.ROOT);
        if (normalizedFilter.isBlank()) {
            return entityIds.size();
        }
        int count = 0;
        for (String entityId : entityIds) {
            String normalizedEntityId = normalizeEntityId(entityId);
            if (normalizedEntityId.isBlank()) {
                continue;
            }
            if ("hostile".equals(normalizedFilter)) {
                if (RegistryLexicon.isHostile(normalizedEntityId)) {
                    count++;
                }
                continue;
            }
            if (normalizedEntityId.equals(normalizedFilter)) {
                count++;
            }
        }
        return count;
    }

    static String formatEntityCountReport(List<String> entityIds, String resolvedFilter) {
        String normalizedFilter = resolvedFilter == null ? "" : resolvedFilter.trim().toLowerCase(Locale.ROOT);
        if (entityIds == null || entityIds.isEmpty()) {
            return normalizedFilter.isBlank() ? "주변에 보이는 엔티티가 없어요" : "주변에 " + displayEntityName(normalizedFilter) + "은 안 보여요";
        }
        if (normalizedFilter.isBlank()) {
            return formatEntityBreakdown(entityIds);
        }
        Map<String, Integer> counts = entityTypeCounts(entityIds, normalizedFilter);
        if (counts.isEmpty()) {
            return normalizedFilter.equals("hostile") ? "주변에 적은 안 보여요" : "주변에 " + displayEntityName(normalizedFilter) + "은 안 보여요";
        }
        if (normalizedFilter.equals("hostile")) {
            int hostileCount = counts.values().stream().mapToInt(Integer::intValue).sum();
            return formatThreatLevelTag(hostileCount)
                + "적: "
                + counts.entrySet().stream()
                    .map(entry -> displayEntityName(entry.getKey()) + " " + entry.getValue() + "마리")
                    .reduce((left, right) -> left + ", " + right)
                    .orElse("없음");
        }
        if (!normalizedFilter.isBlank() && !normalizedFilter.equals("hostile")) {
            return "주변에 " + displayEntityName(normalizedFilter) + " " + counts.values().stream().mapToInt(Integer::intValue).sum() + "마리 있어요";
        }
        return "주변에 " + joinCountEntries(counts, ObservationReportHandler::displayEntityName) + " 있어요";
    }

    static Map<String, Integer> entityTypeCounts(List<String> entityIds, String resolvedFilter) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        if (entityIds == null) {
            return counts;
        }
        String normalizedFilter = resolvedFilter == null ? "" : resolvedFilter.trim().toLowerCase(Locale.ROOT);
        entityIds.stream()
            .map(ObservationReportHandler::normalizeEntityId)
            .filter(id -> !id.isBlank())
            .filter(id -> normalizedFilter.isBlank()
                || ("hostile".equals(normalizedFilter) && RegistryLexicon.isHostile(id))
                || id.equals(normalizedFilter))
            .sorted()
            .forEach(id -> counts.merge(id, 1, Integer::sum));
        return counts.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
            .collect(LinkedHashMap::new, (map, entry) -> map.put(entry.getKey(), entry.getValue()), LinkedHashMap::putAll);
    }

    static String humanizeItemId(String id) {
        return id == null ? "" : id.trim().replace('_', ' ');
    }

    static String classifyEnvironment(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return "surface";
        }
        String worldKey = companion.getWorld().getRegistryKey().getValue().getPath();
        if (worldKey.contains("nether")) {
            return "nether";
        }
        return companion.getBlockY() < 50 ? "cave" : "surface";
    }

    public String autonomousHostileReport(CompanionEntity companion) {
        return generateThreatReport(companion.getPerceptionSnapshot(), nearestHostileDistance(companion));
    }

    public String reportNearbyContainers(CompanionEntity companion) {
        List<BlockPos> positions = new ArrayList<>();
        for (BlockPos pos : BlockPos.iterate(companion.getBlockPos().add(-8, -2, -8), companion.getBlockPos().add(8, 2, 8))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (state.isOf(Blocks.CHEST) || state.isOf(Blocks.BARREL) || state.isOf(Blocks.TRAPPED_CHEST)) {
                positions.add(pos.toImmutable());
            }
        }
        return formatNearbyContainersReport(positions);
    }

    public String reportHazards(CompanionEntity companion) {
        String threatReport = generateThreatReport(companion.getPerceptionSnapshot(), nearestHostileDistance(companion));
        if (!threatReport.isBlank() && !threatReport.equals("주변에 적은 안 보여요")) {
            return threatReport;
        }
        return formatHazardReport(companion.getPerceptionSnapshot().nearbyHazardBlocks(), companion.getPerceptionSnapshot().nearbyHostileCount());
    }

    public String reportEquipmentDurability(CompanionEntity companion) {
        return lowDurabilityItemCount(companion) > 0 ? formatLowDurabilityAlert() : "";
    }

    public String captureEnvironmentRisk(CompanionEntity companion, EnvironmentRiskTracker riskTracker) {
        if (companion == null || riskTracker == null) {
            return "";
        }
        String environment = classifyEnvironment(companion);
        if (companion.getPerceptionSnapshot().nearbyHostileCount() > 0) {
            riskTracker.recordDanger(environment, "hostile");
        }
        if (companion.getPerceptionSnapshot().nearbyHazardBlocks() > 0) {
            riskTracker.recordDanger(environment, "hazard");
        }
        return "observation:risk:" + environment + ":" + riskTracker.getRiskLevel(environment);
    }

    public String tickAutonomousObservation(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        this.ticksSinceLastReport++;
        String situation = observationSituation(companion);
        String worldSignal = tickStructuredObservationSignals(companion);
        if (!worldSignal.isBlank()) {
            return emitManagedReport(companion, situation, worldSignal, shouldBypassReportControl(worldSignal));
        }
        String autonomyStatus = tickAutonomySignals(companion);
        if (!autonomyStatus.isBlank()) {
            return emitManagedReport(companion, situation, autonomyStatus, shouldBypassReportControl(autonomyStatus));
        }
        String threatAlert = checkThreatAlert(companion.getPerceptionSnapshot().nearbyHostileCount());
        if (!threatAlert.isBlank()) {
            clearPendingIdleHelp();
            this.ticksSinceLastReport = 0;
            return emitManagedReport(companion, situation, threatAlert, true);
        }
        if (shouldReportLowHealth(companion.getHealth(), companion.getMaxHealth())) {
            return emitManagedReport(companion, situation, formatLowHealthAlert(), true);
        }
        if (isInventoryNearlyFull(usedInventorySlots(companion.getBehaviorSettings().getLastInventorySummary()), ESTIMATED_CAPACITY_SLOTS)) {
            return emitManagedReport(companion, situation, formatInventoryPressureAlert(), false);
        }
        if (lowDurabilityItemCount(companion) > 0) {
            return emitManagedReport(companion, situation, formatLowDurabilityAlert(), false);
        }
        String pendingHelp = tickPendingIdleHelp(companion);
        if (!pendingHelp.isBlank()) {
            return emitManagedReport(companion, situation, pendingHelp, shouldBypassReportControl(pendingHelp));
        }
        if (shouldEmitForecast(companion, this.ticksSinceLastReport, situation)) {
            this.ticksSinceLastReport = 0;
            ForecastContext forecastContext = analyzeForecastContext(companion);
            return emitManagedReport(companion, situation, buildForecastStatus(
                companion.getWorld().getTimeOfDay(),
                companion.getWorld().getLightLevel(companion.getBlockPos()),
                situation,
                hasTorch(companion),
                forecastContext.hostileCount(),
                forecastContext.densityHotspots(),
                forecastContext.regionalDanger(),
                forecastContext.patrolRisk(),
                forecastContext.raidActive(),
                forecastContext.badOmenNearby(),
                forecastContext.wardenSeverity(),
                forecastContext.spawnerThreat(),
                forecastContext.phantomRisk(),
                forecastContext.terrainRisk()
            ), false);
        }
        boolean readyForIdleHelp = shouldAttemptIdleHelp(this.ticksSinceLastReport, companion.getPerceptionSnapshot().nearbyHostileCount());
        if (!readyForIdleHelp && this.ticksSinceLastReport < AUTONOMOUS_HOSTILE_REPORT_INTERVAL_TICKS) {
            return "";
        }
        this.ticksSinceLastReport = 0;
        if (companion.getPerceptionSnapshot().nearbyHostileCount() > 0) {
            clearPendingIdleHelp();
            return emitManagedReport(companion, situation, autonomousHostileReport(companion), true);
        }
        String startedHelp = readyForIdleHelp ? startIdleHelp(companion) : "";
        if (!startedHelp.isBlank()) {
            return emitManagedReport(companion, situation, startedHelp, false);
        }
        return emitManagedReport(companion, situation, autonomousHostileReport(companion), false);
    }

    public String tickVisibleObservation(CompanionEntity companion) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return "";
        }
        String creeper = detectVisibleCreeper(companion);
        if (!creeper.isBlank()) {
            return creeper;
        }
        long timeOfDay = Math.floorMod(serverWorld.getTimeOfDay(), 24000L);
        if (timeOfDay >= NIGHT_START_TICK && !this.visibleNightAnnounced) {
            this.visibleNightAnnounced = true;
            return emitVisibleObservationTemplate(companion, "observation.night_start", "speak:night_start");
        }
        if (timeOfDay < 1000L && this.visibleNightAnnounced) {
            this.visibleNightAnnounced = false;
            return emitVisibleObservationTemplate(companion, "observation.morning", "speak:morning");
        }
        String ore = detectVisibleOre(companion);
        if (!ore.isBlank()) {
            return ore;
        }
        if (companion.getHealth() <= Math.max(6.0D, companion.getMaxHealth() * 0.35D)) {
            return emitVisibleObservationTemplate(companion, "observation.low_health", "speak:low_health");
        }
        if (companion.getFoodLevel() <= 6) {
            return emitVisibleObservationTemplate(companion, "observation.hungry", "speak:hungry");
        }
        if (detectVisibleVillager(companion)) {
            return emitVisibleObservationTemplate(companion, "observation.villager_found", "speak:villager");
        }
        if (serverWorld.isRaining() && !this.visibleRainingAnnounced) {
            this.visibleRainingAnnounced = true;
            return emitVisibleObservationTemplate(companion, "observation.rain_start", "speak:rain_start");
        }
        if (!serverWorld.isRaining()) {
            this.visibleRainingAnnounced = false;
        }
        if (detectOwnerLowHealth(companion)) {
            return emitVisibleObservationTemplate(companion, "observation.owner_low_health", "speak:owner_low_health");
        }
        if (detectVisibleDrops(companion)) {
            return emitVisibleObservationTemplate(companion, "observation.drops_found", "speak:drops");
        }
        String biome = detectVisibleBiomeChange(serverWorld, companion);
        if (!biome.isBlank()) {
            return biome;
        }
        if (detectVisibleVillage(companion)) {
            return emitVisibleObservationTemplate(companion, "observation.village_found", "speak:village");
        }
        String portal = detectVisiblePortal(companion);
        if (!portal.isBlank()) {
            return portal;
        }
        return "";
    }

    private String detectVisibleCreeper(CompanionEntity companion) {
        return companion.getWorld().getEntitiesByClass(
            HostileEntity.class,
            companion.getBoundingBox().expand(16.0D),
            hostile -> hostile.isAlive() && companion.canSee(hostile)
        ).stream()
            .filter(hostile -> "creeper".equals(Registries.ENTITY_TYPE.getId(hostile.getType()).getPath()))
            .min(Comparator.comparingDouble(companion::squaredDistanceTo))
            .map(hostile -> emitVisibleObservationTemplate(companion, "observation.creeper_alert", "speak:creeper"))
            .orElse("");
    }

    private String detectVisibleOre(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-6, -3, -6), center.add(6, 3, 6))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            String blockId = Registries.BLOCK.getId(state.getBlock()).getPath();
            if (!blockId.endsWith("_ore") || !this.directPerception.canSeeBlock(companion, pos.toImmutable())) {
                continue;
            }
            String template = ResponseTemplateLoader.get("observation.ore_found", "speak:ore:{ore}");
            return emitVisibleObservationMessage(companion, template.replace("{ore}", displayBlockName(blockId)), "speak:ore:" + sanitizeStatusToken(blockId));
        }
        return "";
    }

    private boolean detectVisibleVillager(CompanionEntity companion) {
        return !companion.getWorld().getEntitiesByClass(
            VillagerEntity.class,
            companion.getBoundingBox().expand(16.0D),
            villager -> villager.isAlive() && companion.canSee(villager)
        ).isEmpty();
    }

    private boolean detectOwnerLowHealth(CompanionEntity companion) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        return owner != null
            && owner.isAlive()
            && owner.getHealth() <= Math.max(6.0D, owner.getMaxHealth() * 0.35D)
            && companion.canSee(owner);
    }

    private boolean detectVisibleDrops(CompanionEntity companion) {
        return !companion.getWorld().getEntitiesByClass(
            ItemEntity.class,
            companion.getBoundingBox().expand(10.0D),
            item -> item.isAlive() && !item.getStack().isEmpty() && this.directPerception.hasLineOfSight(companion, item)
        ).isEmpty();
    }

    private String detectVisibleBiomeChange(ServerWorld world, CompanionEntity companion) {
        String biomeId = this.biomeEntryDetector.getCurrentBiome(world, companion.getBlockPos());
        if (biomeId == null || biomeId.isBlank()) {
            return "";
        }
        if (this.visibleBiomeId.isBlank()) {
            this.visibleBiomeId = biomeId;
            return "";
        }
        if (this.visibleBiomeId.equals(biomeId)) {
            return "";
        }
        this.visibleBiomeId = biomeId;
        String template = ResponseTemplateLoader.get("observation.biome_change", "speak:biome:{biome}");
        return emitVisibleObservationMessage(companion, template.replace("{biome}", displayBlockName(biomeId)), "speak:biome:" + sanitizeStatusToken(biomeId));
    }

    private boolean detectVisibleVillage(CompanionEntity companion) {
        return companion.getWorld().getEntitiesByClass(
            VillagerEntity.class,
            companion.getBoundingBox().expand(VILLAGE_DETECT_RANGE),
            villager -> villager.isAlive() && companion.canSee(villager)
        ).size() >= 3;
    }

    private String detectVisiblePortal(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-6, -4, -6), center.add(6, 4, 6))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (!state.isOf(Blocks.NETHER_PORTAL) || !this.directPerception.canSeeBlock(companion, pos.toImmutable())) {
                continue;
            }
            return emitVisibleObservationTemplate(companion, "observation.portal_found", "speak:portal");
        }
        return "";
    }

    private String emitVisibleObservationTemplate(CompanionEntity companion, String responseKey, String fallback) {
        return emitVisibleObservationMessage(companion, ResponseTemplateLoader.get(responseKey, fallback), fallback);
    }

    private String emitVisibleObservationMessage(CompanionEntity companion, String renderedMessage, String cooldownKey) {
        if (companion == null || renderedMessage == null || renderedMessage.isBlank()) {
            return "";
        }
        long currentTick = companion.getWorld() == null ? 0L : companion.getWorld().getTime();
        String key = cooldownKey == null || cooldownKey.isBlank() ? sanitizeStatusToken(renderedMessage) : sanitizeStatusToken(cooldownKey);
        long lastTick = this.visibleObservationCooldowns.getOrDefault(key, Long.MIN_VALUE);
        if (lastTick != Long.MIN_VALUE && currentTick - lastTick < visibleObservationCooldownTicks(key)) {
            return "";
        }
        this.visibleObservationCooldowns.put(key, currentTick);
        rememberVisibleObservationCode(key);
        companion.getBehaviorSettings().setLastDialogueReply(renderedMessage);
        companion.getBehaviorSettings().setLastWorkCycleSummary("observe:visible:" + key);
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null && !dev.aicompanion.mod.util.StatusCodeBuilder.isStatusCode(renderedMessage)) {
            owner.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> " + renderedMessage), false);
        }
        return renderedMessage;
    }

    private long visibleObservationCooldownTicks(String key) {
        if (key == null || key.isBlank()) {
            return 1200L;
        }
        if (key.contains("creeper") || key.contains("lava") || key.contains("low_health") || key.contains("owner_low_health")) {
            return 300L;
        }
        return 1200L;
    }

    private void rememberVisibleObservationCode(String code) {
        if (code == null || code.isBlank()) {
            return;
        }
        this.recentVisibleObservationCodes.remove(code);
        this.recentVisibleObservationCodes.addFirst(code);
        while (this.recentVisibleObservationCodes.size() > 8) {
            this.recentVisibleObservationCodes.removeLast();
        }
    }

    private String emitManagedReport(CompanionEntity companion, String situation, String reportCode, boolean immediate) {
        if (reportCode == null || reportCode.isBlank()) {
            return "";
        }
        long currentTick = companion == null || companion.getWorld() == null ? 0L : companion.getWorld().getTime();
        return this.reportFrequencyController.routeReport(
            currentTick,
            situation,
            reportCode,
            estimateReportUrgency(reportCode, situation),
            immediate
        );
    }

    private static boolean shouldBypassReportControl(String reportCode) {
        if (reportCode == null || reportCode.isBlank()) {
            return false;
        }
        if (reportCode.startsWith("observation:danger_surface:")
            || reportCode.startsWith("observation:movement_hazard:")
            || reportCode.startsWith("alert:")
            || reportCode.startsWith("warning:")
            || reportCode.startsWith("status:health_recovering:")
            || reportCode.contains("critical")) {
            return true;
        }
        return extractNumericValue(reportCode, "severity=") >= 85.0D
            || extractNumericValue(reportCode, "risk=") >= 85.0D;
    }

    private static double estimateReportUrgency(String reportCode, String situation) {
        if (reportCode == null || reportCode.isBlank()) {
            return 0.0D;
        }
        double urgency = switch (situation == null ? "" : situation.toLowerCase(Locale.ROOT)) {
            case "combat" -> 0.72D;
            case "build" -> 0.42D;
            case "explore" -> 0.48D;
            default -> 0.35D;
        };
        if (reportCode.startsWith("observation:forecast:")) {
            urgency = Math.max(urgency, extractNumericValue(reportCode, "severity=") / 100.0D);
        }
        if (reportCode.startsWith("observation:movement_hazard:")) {
            urgency = Math.max(urgency, extractNumericValue(reportCode, "risk=") / 100.0D);
        }
        if (reportCode.startsWith("observation:danger_surface:")) {
            urgency = Math.max(urgency, extractNumericValue(reportCode, "severity=") / 100.0D);
        }
        if (reportCode.startsWith("alert:") || reportCode.startsWith("warning:")) {
            urgency = Math.max(urgency, 0.86D);
        }
        if (reportCode.startsWith("status:")) {
            urgency = Math.max(urgency, 0.55D);
        }
        if (reportCode.startsWith("discovery:") || reportCode.startsWith("observation:entered_")) {
            urgency = Math.max(urgency, 0.28D);
        }
        if (reportCode.contains(":level=critical") || reportCode.contains("boss") || reportCode.contains("warden")) {
            urgency = Math.max(urgency, 0.96D);
        }
        return Math.max(0.0D, Math.min(1.0D, urgency));
    }

    private static double extractNumericValue(String reportCode, String key) {
        if (reportCode == null || key == null || key.isBlank()) {
            return 0.0D;
        }
        int index = reportCode.indexOf(key);
        if (index < 0) {
            return 0.0D;
        }
        int valueStart = index + key.length();
        int valueEnd = reportCode.indexOf(':', valueStart);
        String raw = valueEnd < 0 ? reportCode.substring(valueStart) : reportCode.substring(valueStart, valueEnd);
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException ignored) {
            return 0.0D;
        }
    }

    private String tickStructuredObservationSignals(CompanionEntity companion) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return "";
        }
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        BlockPos center = companion.getBlockPos();
        Optional<VillagerDetector.VillageReport> village = this.villagerDetector.analyzeVillage(serverWorld, center);
        if (village.isPresent()
            && companion.getMemorySystem().findNearestPointOfInterest("village", village.get().pos(), VillagerDetector.VILLAGE_DUPLICATE_RANGE).isEmpty()) {
            companion.getMemorySystem().rememberPointOfInterest("village", "village", village.get().pos(), serverWorld.getTime());
            return this.villagerDetector.emitVillageCode(village.get().count(), village.get().pos());
        }

        Optional<BlockPos> dungeon = this.structureDiscoveryReporter.detectDungeon(serverWorld, center);
        if (dungeon.isPresent()
            && companion.getMemorySystem().findNearestPointOfInterest("dungeon", dungeon.get(), StructureDiscoveryReporter.DUNGEON_SCAN_RADIUS).isEmpty()) {
            companion.getMemorySystem().rememberPointOfInterest("dungeon", "dungeon", dungeon.get(), serverWorld.getTime());
            return this.structureDiscoveryReporter.emitDungeonCode(dungeon.get());
        }

        Optional<String> deepslate = this.previousObservedY == Integer.MAX_VALUE
            ? Optional.empty()
            : this.deepslateDetector.checkTransition(this.previousObservedY, center.getY());
        this.previousObservedY = center.getY();
        if (deepslate.isPresent()) {
            companion.getMemorySystem().rememberPointOfInterest("deep_area", "deepslate", center, serverWorld.getTime());
            return deepslate.get();
        }

        Optional<String> timeTransition = this.previousObservedTime == Long.MIN_VALUE
            ? Optional.empty()
            : this.dayNightDetector.detectTransition(this.previousObservedTime, serverWorld.getTimeOfDay());
        this.previousObservedTime = serverWorld.getTimeOfDay();
        if (timeTransition.isPresent()) {
            return timeTransition.get();
        }

        String currentWeather = this.weatherChangeDetector.getWeatherState(serverWorld);
        Optional<String> weatherChange = this.previousObservedWeather.isBlank()
            ? Optional.empty()
            : this.weatherChangeDetector.detectChange(this.previousObservedWeather, currentWeather);
        this.previousObservedWeather = currentWeather;
        if (weatherChange.isPresent()) {
            return weatherChange.get();
        }

        if (this.fireCooldown > 0) {
            this.fireCooldown--;
        } else {
            Optional<FireDetector.FireReport> fire = this.fireDetector.detect(serverWorld, center);
            if (fire.isPresent()) {
                this.fireCooldown = FIRE_COOLDOWN_TICKS;
                return this.fireDetector.emitCode(fire.get().count(), fire.get().nearest());
            }
        }

        if (this.lavaCooldown > 0) {
            this.lavaCooldown--;
        } else {
            Optional<LavaAvoidancePlanner.LavaReport> lava = this.lavaAvoidancePlanner.detectNearbyLava(serverWorld, center);
            if (lava.isPresent()) {
                this.lavaCooldown = LAVA_COOLDOWN_TICKS;
                return this.lavaAvoidancePlanner.emitNearbyCode(lava.get().distance(), lava.get().pos());
            }
        }

        Optional<String> effect = this.statusEffectDetector.detect(companion);
        if (effect.isPresent()) {
            return effect.get();
        }

        ServerPlayerEntity ownerForDetection = companion.getOwnerPlayer();
        Optional<String> playerHunger = ownerForDetection == null ? Optional.empty() : this.playerHungerDetector.detect(ownerForDetection);
        if (playerHunger.isPresent()) {
            return playerHunger.get();
        }

        Optional<String> playerHealth = ownerForDetection == null ? Optional.empty() : this.playerHealthDetector.detect(ownerForDetection);
        if (playerHealth.isPresent()) {
            return playerHealth.get();
        }

        Optional<String> playerBehavior = detectPlayerBehavior(companion);
        if (playerBehavior.isPresent()) {
            return playerBehavior.get();
        }

        Optional<String> trader = this.villagerDetector.detectTrader(snapshot.nearbyEntities(), companion.getBlockPos());
        if (trader.isPresent()) {
            return trader.get();
        }

        Optional<String> hostileCluster = detectHostileCluster(companion);
        if (hostileCluster.isPresent()) {
            return hostileCluster.get();
        }

        if (this.threatPredictor.shouldRun(serverWorld.getTime())) {
            ForecastContext forecastContext = analyzeForecastContext(companion);
            Optional<String> specialThreat = detectSpecialThreatSurface(companion, forecastContext);
            if (specialThreat.isPresent()) {
                return specialThreat.get();
            }
            Optional<String> movementHazard = detectMovementHazardSurface(companion, forecastContext);
            if (movementHazard.isPresent()) {
                return movementHazard.get();
            }
        }

        Optional<String> boss = detectBossMob(companion);
        if (boss.isPresent()) {
            return boss.get();
        }

        Optional<String> ore = detectOre(companion);
        if (ore.isPresent()) {
            return ore.get();
        }

        Optional<String> biome = detectBiomeChange(companion);
        if (biome.isPresent()) {
            return biome.get();
        }

        Optional<String> rareMob = detectRareMob(companion);
        if (rareMob.isPresent()) {
            return rareMob.get();
        }

        Optional<String> xpOrbs = detectXpOrbs(companion);
        if (xpOrbs.isPresent()) {
            return xpOrbs.get();
        }

        Optional<String> darkArea = detectDarkArea(companion);
        if (darkArea.isPresent()) {
            return darkArea.get();
        }

        Optional<String> nearbyPlayer = detectNearbyPlayer(companion);
        if (nearbyPlayer.isPresent()) {
            return nearbyPlayer.get();
        }

        String weatherRisk = this.weatherRiskAssessor.assess(currentWeather);
        if (!weatherRisk.endsWith("type=clear")) {
            return weatherRisk;
        }

        if (shouldEmitCompanionStatus(companion.getWorld().getTime())) {
            this.lastCompanionStatusTick = companion.getWorld().getTime();
            return this.companionStatusReport.generateReport(companion);
        }

        return "";
    }

    public Optional<String> detectHostileCluster(CompanionEntity companion) {
        if (companion == null || companion.getPerceptionSnapshot().nearbyHostileCount() < HostileClusterDetector.CLUSTER_MIN_COUNT) {
            return Optional.empty();
        }
        List<BlockPos> hostilePositions = companion.getWorld().getOtherEntities(
            companion,
            companion.getBoundingBox().expand(HostileClusterDetector.CLUSTER_SCAN_RADIUS),
            entity -> entity.isAlive() && RegistryLexicon.isHostile(Registries.ENTITY_TYPE.getId(entity.getType()).getPath())
        ).stream()
            .map(Entity::getBlockPos)
            .map(BlockPos::toImmutable)
            .toList();
        return this.hostileClusterDetector.detect(hostilePositions, companion.getWorld().getTime());
    }

    public Optional<String> detectBossMob(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        return companion.getWorld().getOtherEntities(
            companion,
            companion.getBoundingBox().expand(BossMobDetector.BOSS_DETECT_RADIUS),
            Entity::isAlive
        ).stream()
            .filter(entity -> this.bossMobDetector.detect(Registries.ENTITY_TYPE.getId(entity.getType()).getPath(), companion.distanceTo(entity)).isPresent())
            .findFirst()
            .flatMap(entity -> this.bossMobDetector.detect(Registries.ENTITY_TYPE.getId(entity.getType()).getPath(), companion.distanceTo(entity)));
    }

    public Optional<String> detectOre(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        Map<BlockPos, String> nearbyBlocks = new LinkedHashMap<>();
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(
            center.add(-OreDetector.ORE_SCAN_RADIUS, -2, -OreDetector.ORE_SCAN_RADIUS),
            center.add(OreDetector.ORE_SCAN_RADIUS, 2, OreDetector.ORE_SCAN_RADIUS)
        )) {
            nearbyBlocks.put(pos.toImmutable(), Registries.BLOCK.getId(companion.getWorld().getBlockState(pos).getBlock()).getPath());
        }
        return this.oreDetector.detect(nearbyBlocks);
    }

    public Optional<String> detectDarkArea(CompanionEntity companion) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return Optional.empty();
        }
        Map<BlockPos, Integer> levels = new LinkedHashMap<>();
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(
            center.add(-LightLevelAnalyzer.LIGHT_SCAN_RADIUS, -1, -LightLevelAnalyzer.LIGHT_SCAN_RADIUS),
            center.add(LightLevelAnalyzer.LIGHT_SCAN_RADIUS, 1, LightLevelAnalyzer.LIGHT_SCAN_RADIUS)
        )) {
            levels.put(pos.toImmutable(), serverWorld.getLightLevel(LightType.BLOCK, pos));
        }
        return this.lightLevelAnalyzer.emitDarkAreaCode(levels);
    }

    public Optional<String> detectNearbyPlayer(CompanionEntity companion) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return Optional.empty();
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        return serverWorld.getPlayers().stream()
            .filter(player -> this.nearbyPlayerDetector.isOtherPlayer(owner, player))
            .min(Comparator.comparingDouble(companion::distanceTo))
            .flatMap(player -> this.nearbyPlayerDetector.detect(player.getName().getString(), companion.distanceTo(player)));
    }

    private boolean shouldEmitCompanionStatus(long currentTick) {
        return this.lastCompanionStatusTick == Long.MIN_VALUE
            || currentTick - this.lastCompanionStatusTick >= CompanionStatusReport.STATUS_REPORT_INTERVAL;
    }

    public Optional<String> detectPlayerBehavior(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        var owner = companion.getOwnerPlayer();
        if (owner == null) {
            return Optional.empty();
        }
        String heldItem = owner.getMainHandStack().isEmpty()
            ? ""
            : Registries.ITEM.getId(owner.getMainHandStack().getItem()).getPath();
        boolean moving = owner.getVelocity().horizontalLengthSquared() > 0.01D;
        String behavior = this.playerBehaviorAnalyzer.analyze(
            heldItem,
            moving,
            owner.isSneaking(),
            owner.isSprinting(),
            owner.getAttacking() != null,
            heldItem.contains("hoe")
        );
        return this.playerBehaviorAnalyzer.observe(behavior, companion.getWorld().getTime());
    }

    private String tickAutonomySignals(CompanionEntity companion) {
        if (companion == null) {
            return "";
        }
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        double healthRatio = companion.getMaxHealth() <= 0.0F ? 1.0D : companion.getHealth() / companion.getMaxHealth();
        String decision = this.threatRetreatDecider.decide(snapshot.nearbyHostileCount(), healthRatio, 1.0D - Math.min(1.0D, snapshot.dangerLevel() / 10.0D));
        if ("retreat".equals(decision) && snapshot.nearbyHostileCount() > 0) {
            return this.threatRetreatDecider.emitCode(decision, snapshot.nearbyHostileCount());
        }
        Optional<String> lavaDetour = this.lavaAvoidancePlanner.planDetour(snapshot.nearbyInteractableBlocks());
        if (lavaDetour.isPresent()) {
            return lavaDetour.get();
        }
        if (snapshot.nearbyEntities().stream().anyMatch(entity -> entity != null && entity.toLowerCase(Locale.ROOT).contains("creeper"))) {
            Optional<String> creeperDistance = this.creeperDistanceKeeper.evaluate("creeper", nearestHostileDistance(companion));
            if (creeperDistance.isPresent()) {
                return creeperDistance.get();
            }
        }
        if (snapshot.nearestHazardPos().isPresent() && this.fallPreventionChecker.checkFallDanger(Math.max(0, companion.getBlockY() - snapshot.nearestHazardPos().get().getY()))) {
            return this.fallPreventionChecker.emitCode(Math.max(0, companion.getBlockY() - snapshot.nearestHazardPos().get().getY()));
        }
        if (this.waterEscapePlanner.isSubmerged(companion.isTouchingWater(), companion.isSubmergedInWater())) {
            return this.waterEscapePlanner.emitCode();
        }
        Optional<String> harvestSuggestion = this.harvestDetector.detectMatureCrops(snapshot.nearbyInteractableBlocks());
        if (harvestSuggestion.isPresent()) {
            return harvestSuggestion.get();
        }
        Optional<String> villagerSuggestion = this.villagerDetector.detectVillager(snapshot.nearbyEntities());
        if (villagerSuggestion.isPresent()) {
            return villagerSuggestion.get();
        }
        Optional<String> dangerSuggestion = this.dangerWarningProposer.evaluateDanger(snapshot.isNight(), snapshot.weather(), snapshot.nearbyHostileCount());
        if (dangerSuggestion.isPresent()) {
            return dangerSuggestion.get();
        }
        Optional<String> compoundDanger = this.dangerWarningProposer.evaluateCompoundDanger(
            snapshot.isNight(),
            companion.getWorld().getLightLevel(companion.getBlockPos()) < ThreatPredictor.LOW_LIGHT_THRESHOLD,
            snapshot.nearbyHostileCount()
        );
        if (compoundDanger.isPresent()) {
            return compoundDanger.get();
        }
        Optional<String> itemSuggestion = this.itemDiscoveryReporter.detectValuableItems(snapshot.nearbyEntities());
        if (itemSuggestion.isPresent()) {
            return itemSuggestion.get();
        }
        Optional<String> weatherSuggestion = this.weatherPreparationSuggester.suggest(snapshot.weather(), hasNearbyRoof(companion));
        if (weatherSuggestion.isPresent()) {
            return weatherSuggestion.get();
        }
        Optional<String> structureReport = this.structureDiscoveryReporter.detectStructure(snapshot.nearbyInteractableBlocks());
        if (structureReport.isPresent()) {
            return structureReport.get();
        }
        Map<String, Integer> animalCounts = new LinkedHashMap<>();
        snapshot.nearbyEntities().stream()
            .map(ObservationReportHandler::normalizeEntityId)
            .filter(id -> id.equals("cow") || id.equals("pig") || id.equals("sheep") || id.equals("chicken"))
            .forEach(id -> animalCounts.merge(id, 1, Integer::sum));
        Optional<String> crowded = this.animalOvercrowdingDetector.detect(animalCounts);
        if (crowded.isPresent()) {
            return crowded.get();
        }
        int emptySlots = Math.max(0, ESTIMATED_CAPACITY_SLOTS - usedInventorySlots(companion.getBehaviorSettings().getLastInventorySummary()));
        Optional<String> inventoryWarning = this.inventoryFullDetector.check(emptySlots);
        if (inventoryWarning.isPresent()) {
            return inventoryWarning.get();
        }
        String mainHandItem = companion.getMainHandStack().isEmpty()
            ? "tool"
            : Registries.ITEM.getId(companion.getMainHandStack().getItem()).getPath();
        Optional<String> durabilityWarning = this.toolDurabilityWarner.check(
            mainHandItem,
            remainingDurability(companion.getMainHandStack()),
            maxDurability(companion.getMainHandStack())
        );
        if (durabilityWarning.isPresent()) {
            return durabilityWarning.get();
        }
        return this.lowHealthWarner.check(healthRatio).orElse("");
    }

    private int maxDurability(ItemStack stack) {
        return stack == null || stack.isEmpty() || !stack.isDamageable() ? 0 : stack.getMaxDamage();
    }

    private int remainingDurability(ItemStack stack) {
        return stack == null || stack.isEmpty() || !stack.isDamageable() ? 0 : Math.max(0, stack.getMaxDamage() - stack.getDamage());
    }

    private boolean hasNearbyRoof(CompanionEntity companion) {
        BlockPos above = companion.getBlockPos().up(2);
        return !companion.getWorld().getBlockState(above).isAir();
    }

    public String buildEnvironmentStatus(ServerWorld world, String biomeId) {
        if (world == null) {
            return "";
        }
        String weather = world.isThundering() ? "storm" : (world.isRaining() ? "rain" : "clear");
        return this.environmentReporter.report(weather, world.getTimeOfDay(), biomeId);
    }

    public List<String> prioritizeObservationTypes(List<String> observationTypes) {
        return this.observationPrioritizer.prioritize(observationTypes);
    }

    public void resetAutonomousReportTimer() {
        this.ticksSinceLastReport = 0;
    }

    public Optional<String> detectVillage(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return Optional.empty();
        }
        return this.villagerDetector.analyzeVillage(serverWorld, companion.getBlockPos())
            .filter(report -> companion.getMemorySystem().findNearestPointOfInterest("village", report.pos(), VillagerDetector.VILLAGE_DUPLICATE_RANGE).isEmpty())
            .map(report -> {
                companion.getMemorySystem().rememberPointOfInterest("village", "village", report.pos(), companion.getWorld().getTime());
                return this.villagerDetector.emitVillageCode(report.count(), report.pos());
            });
    }

    public Optional<String> detectDungeon(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return Optional.empty();
        }
        return this.structureDiscoveryReporter.detectDungeon(serverWorld, companion.getBlockPos())
            .filter(pos -> companion.getMemorySystem().findNearestPointOfInterest("dungeon", pos, StructureDiscoveryReporter.DUNGEON_SCAN_RADIUS).isEmpty())
            .map(pos -> {
                companion.getMemorySystem().rememberPointOfInterest("dungeon", "dungeon", pos, companion.getWorld().getTime());
                return this.structureDiscoveryReporter.emitDungeonCode(pos);
            });
    }

    public Optional<String> detectDeepArea(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        Optional<String> signal = this.previousObservedY == Integer.MAX_VALUE
            ? Optional.empty()
            : this.deepslateDetector.checkTransition(this.previousObservedY, companion.getBlockY());
        this.previousObservedY = companion.getBlockY();
        if (signal.isPresent()) {
            companion.getMemorySystem().rememberPointOfInterest("deep_area", "deepslate", companion.getBlockPos(), companion.getWorld().getTime());
        }
        return signal;
    }

    public Optional<String> detectDayNightTransition(long timeOfDay) {
        Optional<String> signal = this.previousObservedTime == Long.MIN_VALUE
            ? Optional.empty()
            : this.dayNightDetector.detectTransition(this.previousObservedTime, timeOfDay);
        this.previousObservedTime = timeOfDay;
        return signal;
    }

    public Optional<String> detectWeatherChange(boolean isRaining) {
        String currentWeather = isRaining ? "rain" : "clear";
        Optional<String> signal = this.previousObservedWeather.isBlank()
            ? Optional.empty()
            : this.weatherChangeDetector.detectChange(this.previousObservedWeather, currentWeather);
        this.previousObservedWeather = currentWeather;
        return signal;
    }

    public Optional<String> detectAnimalCrowding(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        companion.getWorld().getEntitiesByClass(AnimalEntity.class, companion.getBoundingBox().expand(ANIMAL_CROWD_RANGE), Entity::isAlive)
            .forEach(animal -> counts.merge(Registries.ENTITY_TYPE.getId(animal.getType()).getPath(), 1, Integer::sum));
        return this.animalOvercrowdingDetector.detect(counts);
    }

    public Optional<String> detectExplosion(CompanionEntity companion, BlockPos explosionPos) {
        if (companion == null || explosionPos == null) {
            return Optional.empty();
        }
        if (this.explosionCooldown > 0) {
            this.explosionCooldown--;
            return Optional.empty();
        }
        if (!companion.getBlockPos().isWithinDistance(explosionPos, EXPLOSION_DETECT_RANGE)) {
            return Optional.empty();
        }
        this.explosionCooldown = EXPLOSION_COOLDOWN_TICKS;
        return this.explosionDetector.detect(companion.getBlockPos(), explosionPos, "unknown");
    }

    public Optional<String> detectFire(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        if (this.fireCooldown > 0) {
            this.fireCooldown--;
            return Optional.empty();
        }
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return Optional.empty();
        }
        Optional<FireDetector.FireReport> fire = this.fireDetector.detect(serverWorld, companion.getBlockPos());
        if (fire.isEmpty()) {
            return Optional.empty();
        }
        this.fireCooldown = FIRE_COOLDOWN_TICKS;
        return Optional.of(this.fireDetector.emitCode(fire.get().count(), fire.get().nearest()));
    }

    public Optional<String> detectLavaSpreading(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        if (this.lavaCooldown > 0) {
            this.lavaCooldown--;
            return Optional.empty();
        }
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return Optional.empty();
        }
        Optional<LavaAvoidancePlanner.LavaReport> lava = this.lavaAvoidancePlanner.detectNearbyLava(serverWorld, companion.getBlockPos());
        if (lava.isEmpty()) {
            return Optional.empty();
        }
        this.lavaCooldown = LAVA_COOLDOWN_TICKS;
        return Optional.of(this.lavaAvoidancePlanner.emitNearbyCode(lava.get().distance(), lava.get().pos()));
    }

    public Optional<String> detectStatusEffects(CompanionEntity companion) {
        return companion == null ? Optional.empty() : this.statusEffectDetector.detect(companion);
    }

    public Optional<String> detectPlayerHunger(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        ServerPlayerEntity hungerOwner = companion.getOwnerPlayer();
        if (hungerOwner == null) {
            return Optional.empty();
        }
        if (this.hungerCooldown > 0) {
            this.hungerCooldown--;
            return Optional.empty();
        }
        Optional<String> signal = this.playerHungerDetector.detect(hungerOwner);
        if (signal.isEmpty()) {
            return Optional.empty();
        }
        this.hungerCooldown = HUNGER_COOLDOWN_TICKS;
        return signal;
    }

    public Optional<String> detectInventoryFull(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        if (this.inventoryFullCooldown > 0) {
            this.inventoryFullCooldown--;
            return Optional.empty();
        }
        int emptySlots = Math.max(0, ESTIMATED_CAPACITY_SLOTS - usedInventorySlots(companion.getBehaviorSettings().getLastInventorySummary()));
        if (emptySlots > INVENTORY_FULL_THRESHOLD) {
            return Optional.empty();
        }
        this.inventoryFullCooldown = INVENTORY_FULL_COOLDOWN_TICKS;
        return Optional.of("observation:inventory_nearly_full:" + emptySlots);
    }

    public Optional<String> detectBiomeChange(CompanionEntity companion) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return Optional.empty();
        }
        String biomeId = this.biomeEntryDetector.getCurrentBiome(serverWorld, companion.getBlockPos());
        if (biomeId.isBlank()) {
            return Optional.empty();
        }
        if (this.lastBiomeId.isBlank()) {
            this.lastBiomeId = biomeId;
            return Optional.empty();
        }
        Optional<String> signal = this.biomeEntryDetector.detectBiomeChange(this.lastBiomeId, biomeId);
        this.lastBiomeId = biomeId;
        return signal;
    }

    public Optional<String> detectRareMob(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        this.rareMobCooldowns.replaceAll((key, value) -> Math.max(0, value - 1));
        return companion.getWorld().getOtherEntities(companion, companion.getBoundingBox().expand(RareMobDetector.RARE_MOB_SCAN_RADIUS), Entity::isAlive).stream()
            .filter(entity -> this.rareMobDetector.isRareMob(Registries.ENTITY_TYPE.getId(entity.getType()).getPath()))
            .filter(entity -> this.rareMobCooldowns.getOrDefault(Registries.ENTITY_TYPE.getId(entity.getType()).getPath(), 0) <= 0)
            .findFirst()
            .flatMap(entity -> {
                String entityId = Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
                this.rareMobCooldowns.put(entityId, RARE_MOB_COOLDOWN_TICKS);
                return this.rareMobDetector.detect(entityId, companion.distanceTo(entity), entity.getBlockPos());
            });
    }

    public Optional<String> detectXpOrbs(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        if (this.xpOrbCooldown > 0) {
            this.xpOrbCooldown--;
            return Optional.empty();
        }
        List<ExperienceOrbEntity> orbs = companion.getWorld().getEntitiesByClass(
            ExperienceOrbEntity.class,
            companion.getBoundingBox().expand(ExperienceOrbDetector.XP_SCAN_RADIUS),
            Entity::isAlive
        );
        if (orbs.size() < ExperienceOrbDetector.XP_MIN_COUNT) {
            return Optional.empty();
        }
        BlockPos nearest = orbs.stream()
            .min(Comparator.comparingDouble(companion::distanceTo))
            .map(Entity::getBlockPos)
            .map(BlockPos::toImmutable)
            .orElse(null);
        this.xpOrbCooldown = XP_ORB_COOLDOWN_TICKS;
        return this.experienceOrbDetector.detect(orbs.size(), nearest);
    }

    public static boolean shouldResetAutonomousReportTimer(CompanionDirective previousDirective, CompanionDirective currentDirective) {
        return previousDirective == CompanionDirective.COMBAT_SUPPORT && currentDirective == CompanionDirective.OBSERVE_WORLD;
    }

    public int ticksSinceLastReportForTest() {
        return this.ticksSinceLastReport;
    }

    public static boolean shouldSendAutonomousHostileReport(long ticksSinceLastReport, int hostileCount) {
        return hostileCount > 0 && ticksSinceLastReport >= AUTONOMOUS_HOSTILE_REPORT_INTERVAL_TICKS;
    }

    static boolean shouldAttemptIdleHelp(long ticksSinceLastReport, int hostileCount) {
        return hostileCount <= 0 && ticksSinceLastReport >= AUTONOMOUS_HOSTILE_REPORT_INTERVAL_TICKS;
    }

    static boolean shouldCompleteIdleItemPickup(double distanceSq) {
        return distanceSq <= 4.0D;
    }

    static String buildForecastStatus(long timeOfDay, int lightLevel, String situation, boolean hasTorch) {
        return buildForecastStatus(timeOfDay, lightLevel, situation, hasTorch, 0, 0, 0, 0, false, false, 0, 0, 0, 0);
    }

    static String buildForecastStatus(
        long timeOfDay,
        int lightLevel,
        String situation,
        boolean hasTorch,
        int hostileCount,
        int densityHotspots,
        int regionalDanger,
        int patrolRisk,
        boolean raidActive,
        boolean badOmenNearby
    ) {
        return buildForecastStatus(
            timeOfDay,
            lightLevel,
            situation,
            hasTorch,
            hostileCount,
            densityHotspots,
            regionalDanger,
            patrolRisk,
            raidActive,
            badOmenNearby,
            0,
            0,
            0,
            0
        );
    }

    static String buildForecastStatus(
        long timeOfDay,
        int lightLevel,
        String situation,
        boolean hasTorch,
        int hostileCount,
        int densityHotspots,
        int regionalDanger,
        int patrolRisk,
        boolean raidActive,
        boolean badOmenNearby,
        int wardenSeverity,
        int spawnerThreat,
        int phantomRisk,
        int terrainRisk
    ) {
        ThreatPredictor predictor = new ThreatPredictor();
        DynamicScanRadius radiusController = new DynamicScanRadius();
        NightVisionLimiter limiter = new NightVisionLimiter();
        ThreatPredictor.ThreatAssessment assessment = predictor.predictThreatDetailed(
            timeOfDay,
            lightLevel,
            hostileCount,
            densityHotspots,
            regionalDanger,
            patrolRisk,
            raidActive,
            badOmenNearby,
            hasTorch,
            wardenSeverity,
            spawnerThreat,
            phantomRisk,
            terrainRisk
        );
        int effectiveRadius = limiter.getEffectiveRadius(radiusController.getRadius(situation), timeOfDay, hasTorch);
        return "observation:forecast:"
            + assessment.forecast().name().toLowerCase(Locale.ROOT)
            + ":radius="
            + effectiveRadius
            + ":reason="
            + assessment.reason()
            + ":severity="
            + assessment.severity();
    }

    static boolean shouldEmitForecast(long timeOfDay, int lightLevel, long elapsedTicks, String situation) {
        return shouldEmitForecast(timeOfDay, lightLevel, elapsedTicks, situation, 0, 0, 0, 0, false, false, false, 0, 0, 0, 0);
    }

    static boolean shouldEmitForecast(
        long timeOfDay,
        int lightLevel,
        long elapsedTicks,
        String situation,
        int hostileCount,
        int densityHotspots,
        int regionalDanger,
        int patrolRisk,
        boolean raidActive,
        boolean badOmenNearby,
        boolean hasTorch
    ) {
        return shouldEmitForecast(
            timeOfDay,
            lightLevel,
            elapsedTicks,
            situation,
            hostileCount,
            densityHotspots,
            regionalDanger,
            patrolRisk,
            raidActive,
            badOmenNearby,
            hasTorch,
            0,
            0,
            0,
            0
        );
    }

    static boolean shouldEmitForecast(
        long timeOfDay,
        int lightLevel,
        long elapsedTicks,
        String situation,
        int hostileCount,
        int densityHotspots,
        int regionalDanger,
        int patrolRisk,
        boolean raidActive,
        boolean badOmenNearby,
        boolean hasTorch,
        int wardenSeverity,
        int spawnerThreat,
        int phantomRisk,
        int terrainRisk
    ) {
        ReportFrequencyController frequencyController = new ReportFrequencyController();
        ThreatPredictor predictor = new ThreatPredictor();
        return predictor.predictThreatDetailed(
            timeOfDay,
            lightLevel,
            hostileCount,
            densityHotspots,
            regionalDanger,
            patrolRisk,
            raidActive,
            badOmenNearby,
            hasTorch,
            wardenSeverity,
            spawnerThreat,
            phantomRisk,
            terrainRisk
        ).forecast() != ThreatPredictor.ThreatForecast.SAFE
            && frequencyController.shouldReport(0L, elapsedTicks, situation);
    }

    static List<String> prioritizeObservationTypesForTest(List<String> observationTypes) {
        return new ObservationPrioritizer().prioritize(observationTypes);
    }

    private record LogWindow(long windowStartTick, int count) {
        private LogWindow {
            windowStartTick = Math.max(0L, windowStartTick);
            count = Math.max(0, count);
        }
    }

    private boolean shouldEmitForecast(CompanionEntity companion, long elapsedTicks, String situation) {
        ForecastContext forecastContext = analyzeForecastContext(companion);
        return shouldEmitForecast(
            companion.getWorld().getTimeOfDay(),
            companion.getWorld().getLightLevel(companion.getBlockPos()),
            elapsedTicks,
            situation,
            forecastContext.hostileCount(),
            forecastContext.densityHotspots(),
            forecastContext.regionalDanger(),
            forecastContext.patrolRisk(),
            forecastContext.raidActive(),
            forecastContext.badOmenNearby(),
            hasTorch(companion),
            forecastContext.wardenSeverity(),
            forecastContext.spawnerThreat(),
            forecastContext.phantomRisk(),
            forecastContext.terrainRisk()
        );
    }

    private ForecastContext analyzeForecastContext(CompanionEntity companion) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return new ForecastContext(0, 0, 0, 0, false, false, 0, 0, 0, 0);
        }
        BlockPos center = companion.getBlockPos();
        this.environmentRiskMap.update(serverWorld, center, serverWorld.getTime());
        List<HostileEntity> hostiles = serverWorld.getEntitiesByClass(
            HostileEntity.class,
            companion.getBoundingBox().expand(Math.max(16.0D, currentForecastBlockRadius(observationSituation(companion)))),
            hostile -> hostile != null && hostile.isAlive()
        );
        Map<ChunkPos, Integer> density = this.mobSpawnDensityTracker.trackDensity(serverWorld, center, 1);
        List<HostilePatrolAnalyzer.PatrolRoute> patrols = this.hostilePatrolAnalyzer.analyzePatrols(hostiles, HostilePatrolAnalyzer.PATROL_OBSERVATION_TICKS);
        int patrolRisk = this.hostilePatrolAnalyzer.patrolRiskScore(patrols, center);
        Optional<RaidWarningSystem.RaidAlert> raidAlert = this.raidWarningSystem.checkRaidStatus(serverWorld, center);
        int raidSeverity = raidAlert.map(this.raidWarningSystem::severityScore).orElse(0);
        int currentChunkDanger = this.chunkDangerRater.rateChunkDanger(serverWorld, new ChunkPos(center));
        int regionalDanger = this.chunkDangerRater.rateRegionalDanger(density, currentChunkDanger, patrolRisk, raidSeverity);
        int wardenSeverity = this.wardenProximityAlert.checkWardenProximity(serverWorld, center, WardenProximityAlert.WARDEN_DANGER_RADIUS)
            .map(this.wardenProximityAlert::severityScore)
            .orElse(0);
        int forecastRadius = Math.max(8, currentForecastBlockRadius(observationSituation(companion)));
        SpawnerTracker.NearbySpawnerThreat spawnerThreat = analyzeSpawnerThreat(serverWorld, center, forecastRadius / 2, hasTorch(companion));
        ServerPlayerEntity phantomOwner = companion.getOwnerPlayer();
        int phantomRisk = phantomOwner == null
            ? 0
            : this.phantomSpawnRiskCalculator.assessThreat(phantomOwner, serverWorld).severity();
        EnvironmentRiskMap.RiskSummary riskSummary = this.environmentRiskMap.summarizeAround(center, forecastRadius);
        int terrainRisk = Math.max(
            riskSummary.highestRisk(),
            Math.max(0, Math.min(100, (int) Math.round(riskSummary.averageRisk()) + riskSummary.highRiskCount() * 12))
        );
        return new ForecastContext(
            hostiles.size(),
            this.mobSpawnDensityTracker.hotspotCount(density),
            regionalDanger,
            patrolRisk,
            raidAlert.isPresent(),
            raidAlert.map(RaidWarningSystem.RaidAlert::badOmenCarrierNearby).orElse(false),
            wardenSeverity,
            spawnerThreat.severity(),
            phantomRisk,
            terrainRisk
        );
    }

    private int currentForecastBlockRadius(String situation) {
        return this.dynamicScanRadius.getRadius(situation);
    }

    private SpawnerTracker.NearbySpawnerThreat analyzeSpawnerThreat(ServerWorld world, BlockPos center, int radius, boolean hasTorch) {
        if (world == null || center == null) {
            return new SpawnerTracker.NearbySpawnerThreat(0, 0, 0, "unknown", BlockPos.ORIGIN, false);
        }
        int horizontalRadius = Math.max(2, Math.min(12, radius));
        int verticalRadius = Math.max(3, horizontalRadius / 2);
        for (BlockPos pos : BlockPos.iterate(
            center.add(-horizontalRadius, -verticalRadius, -horizontalRadius),
            center.add(horizontalRadius, verticalRadius, horizontalRadius)
        )) {
            if (!world.getBlockState(pos).isOf(Blocks.SPAWNER)) {
                continue;
            }
            this.spawnerTracker.trackSpawner(pos.toImmutable(), inferSpawnerMobType(world, pos.toImmutable()));
        }
        return this.spawnerTracker.assessNearbyThreat(center, horizontalRadius + 2, hasTorch);
    }

    private String inferSpawnerMobType(ServerWorld world, BlockPos spawnerPos) {
        if (world == null || spawnerPos == null) {
            return "unknown";
        }
        return world.getEntitiesByClass(
            HostileEntity.class,
            new Box(spawnerPos).expand(8.0D),
            hostile -> hostile != null && hostile.isAlive()
        ).stream()
            .min(Comparator.comparingDouble(hostile -> hostile.getBlockPos().getSquaredDistance(spawnerPos)))
            .map(hostile -> Registries.ENTITY_TYPE.getId(hostile.getType()).getPath())
            .orElse("unknown");
    }

    private Optional<String> detectSpecialThreatSurface(CompanionEntity companion, ForecastContext forecastContext) {
        if (companion == null || forecastContext == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return Optional.empty();
        }
        BlockPos center = companion.getBlockPos();
        ThreatMitigationPlan mitigation = buildThreatMitigationPlan(serverWorld, center);
        if (forecastContext.wardenSeverity() >= 55) {
            WardenProximityAlert.WardenAlert alert = this.wardenProximityAlert.checkWardenProximity(serverWorld, center, WardenProximityAlert.WARDEN_DANGER_RADIUS)
                .orElse(new WardenProximityAlert.WardenAlert(center, 0, 0, true, -1));
            return Optional.of(appendMitigationContext(
                this.wardenProximityAlert.emitAlertCode(
                    alert,
                    mitigation.retreatPos(),
                    mitigation.pathLength(),
                    mitigation.pathScore()
                ),
                mitigation.zoneType(),
                mitigation.corridorState(),
                mitigation.corridorLength(),
                mitigation.zoneCount(),
                mitigation.zoneScore()
            ));
        }
        if (forecastContext.spawnerThreat() >= 45) {
            SpawnerTracker.NearbySpawnerThreat threat = analyzeSpawnerThreat(serverWorld, center, Math.max(4, currentForecastBlockRadius(observationSituation(companion)) / 2), hasTorch(companion));
            return Optional.of(appendMitigationContext(
                this.spawnerTracker.emitThreatCode(
                    threat,
                    mitigation.retreatPos(),
                    mitigation.pathLength(),
                    mitigation.pathScore()
                ),
                mitigation.zoneType(),
                mitigation.corridorState(),
                mitigation.corridorLength(),
                mitigation.zoneCount(),
                mitigation.zoneScore()
            ));
        }
        if (forecastContext.phantomRisk() >= 50) {
            ServerPlayerEntity phantomOwner2 = companion.getOwnerPlayer();
            PhantomSpawnRiskCalculator.PhantomRiskAssessment assessment = phantomOwner2 == null
                ? this.phantomSpawnRiskCalculator.assessThreat(0L, false, 0, false)
                : this.phantomSpawnRiskCalculator.assessThreat(phantomOwner2, serverWorld);
            return Optional.of(appendMitigationContext(
                this.phantomSpawnRiskCalculator.emitRiskCode(
                    assessment,
                    mitigation.retreatPos(),
                    mitigation.pathLength(),
                    mitigation.pathScore()
                ),
                mitigation.zoneType(),
                mitigation.corridorState(),
                mitigation.corridorLength(),
                mitigation.zoneCount(),
                mitigation.zoneScore()
            ));
        }
        if (forecastContext.terrainRisk() >= EnvironmentRiskMap.HIGH_RISK_THRESHOLD) {
            return Optional.of(buildDangerSurfaceStatus(
                "environment_hazard",
                forecastContext.terrainRisk(),
                center,
                mitigation.retreatPos(),
                mitigation.pathLength(),
                mitigation.pathScore(),
                mitigation.zoneType(),
                mitigation.corridorState(),
                mitigation.corridorLength(),
                mitigation.zoneCount(),
                mitigation.zoneScore()
            ));
        }
        return Optional.empty();
    }

    private Optional<String> detectMovementHazardSurface(CompanionEntity companion, ForecastContext forecastContext) {
        if (companion == null || forecastContext == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return Optional.empty();
        }
        ThreatMitigationPlan mitigation = buildThreatMitigationPlan(serverWorld, companion.getBlockPos());
        boolean corridorConcern = !"clear".equals(mitigation.corridorState());
        boolean lowCoverage = mitigation.zoneCount() <= 1 || mitigation.zoneScore() < 0.55D;
        if (forecastContext.terrainRisk() < ThreatPredictor.CAUTION_SCORE_THRESHOLD && !corridorConcern && !lowCoverage) {
            return Optional.empty();
        }
        return Optional.of(buildMovementHazardStatus(
            companion.getBlockPos(),
            forecastContext.terrainRisk(),
            mitigation.retreatPos(),
            mitigation.pathLength(),
            mitigation.pathScore(),
            mitigation.zoneType(),
            mitigation.corridorState(),
            mitigation.corridorLength(),
            mitigation.zoneCount(),
            mitigation.zoneScore()
        ));
    }

    private String buildDangerSurfaceStatus(String reason, int severity, BlockPos pos) {
        return buildDangerSurfaceStatus(reason, severity, pos, null, 0, 0.0D);
    }

    static String appendMitigationContext(String status, String zoneType, String corridorState, int corridorLength) {
        return appendMitigationContext(status, zoneType, corridorState, corridorLength, 0, 0.0D);
    }

    static String appendMitigationContext(
        String status,
        String zoneType,
        String corridorState,
        int corridorLength,
        int zoneCount,
        double zoneScore
    ) {
        String base = status == null ? "" : status;
        return base
            + ":zone_type=" + (zoneType == null || zoneType.isBlank() ? "none" : zoneType)
            + ":corridor=" + (corridorState == null || corridorState.isBlank() ? "clear" : corridorState)
            + ":corridor_len=" + Math.max(0, corridorLength)
            + ":zone_count=" + Math.max(0, zoneCount)
            + ":zone_score=" + String.format(Locale.ROOT, "%.2f", Math.max(0.0D, Math.min(1.0D, zoneScore)));
    }

    static String buildMovementHazardStatus(
        BlockPos pos,
        int terrainRisk,
        BlockPos retreatPos,
        int pathLength,
        double pathScore,
        String zoneType,
        String corridorState,
        int corridorLength,
        int zoneCount,
        double zoneScore
    ) {
        BlockPos safePos = pos == null ? BlockPos.ORIGIN : pos;
        String level = terrainRisk >= ThreatPredictor.DANGER_SCORE_THRESHOLD || "blocked".equals(corridorState)
            ? "danger"
            : terrainRisk >= ThreatPredictor.CAUTION_SCORE_THRESHOLD || "detour".equals(corridorState)
                ? "caution"
                : "stable";
        String retreat = retreatPos == null ? "none" : retreatPos.getX() + "," + retreatPos.getY() + "," + retreatPos.getZ();
        String base = "observation:movement_hazard:level=" + level
            + ":risk=" + Math.max(0, Math.min(100, terrainRisk))
            + ":pos=" + safePos.getX() + "," + safePos.getY() + "," + safePos.getZ()
            + ":retreat=" + retreat
            + ":path_len=" + Math.max(0, pathLength)
            + ":path_score=" + String.format(Locale.ROOT, "%.1f", Math.max(0.0D, pathScore));
        return appendMitigationContext(base, zoneType, corridorState, corridorLength, zoneCount, zoneScore);
    }

    private String buildDangerSurfaceStatus(String reason, int severity, BlockPos pos, BlockPos retreatPos, int pathLength, double pathScore) {
        return buildDangerSurfaceStatus(reason, severity, pos, retreatPos, pathLength, pathScore, "none", "clear", 0, 0, 0.0D);
    }

    private String buildDangerSurfaceStatus(
        String reason,
        int severity,
        BlockPos pos,
        BlockPos retreatPos,
        int pathLength,
        double pathScore,
        String zoneType,
        String corridorState,
        int corridorLength,
        int zoneCount,
        double zoneScore
    ) {
        String level = severity >= 80 ? "critical" : severity >= 55 ? "danger" : "caution";
        BlockPos safePos = pos == null ? BlockPos.ORIGIN : pos;
        String retreat = retreatPos == null ? "none" : retreatPos.getX() + "," + retreatPos.getY() + "," + retreatPos.getZ();
        String base = "observation:danger_surface:level=" + level
            + ":reason=" + reason
            + ":severity=" + Math.max(0, Math.min(100, severity))
            + ":pos=" + safePos.getX() + "," + safePos.getY() + "," + safePos.getZ()
            + ":retreat=" + retreat
            + ":path_len=" + Math.max(0, pathLength)
            + ":path_score=" + String.format(Locale.ROOT, "%.1f", Math.max(0.0D, pathScore));
        return appendMitigationContext(base, zoneType, corridorState, corridorLength, zoneCount, zoneScore);
    }

    private ThreatMitigationPlan buildThreatMitigationPlan(ServerWorld world, BlockPos center) {
        if (world == null || center == null) {
            return new ThreatMitigationPlan(BlockPos.ORIGIN, 0, 0.0D, "none", "clear", 0, 0, 0.0D, "observation:safe_zones:count=0:best=none", "observation:safe_path:length=0:score=0.0");
        }
        List<SafeZoneIdentifier.SafeZone> zones = this.safeZoneIdentifier.identifySafeZones(world, center, SafeZoneDetector.SAFE_ZONE_SCAN_RADIUS);
        SafeZoneIdentifier.SafeZone bestZone = this.safeZoneIdentifier.getBestZone(zones);
        List<BlockPos> safeZones = this.safeZoneDetector.findSafeZones(world, center);
        DangerCorridorMapper.CorridorAssessment corridorAssessment = this.dangerCorridorMapper.assess(world, center, this.environmentRiskMap);
        String corridorState = corridorAssessment.dangerous()
            ? corridorAssessment.detourAvailable() ? "detour" : "blocked"
            : "clear";
        int corridorLength = corridorAssessment.path().size();
        String zoneSummary = this.safeZoneIdentifier.summarize(zones);
        if (safeZones.isEmpty() && bestZone == null) {
            return new ThreatMitigationPlan(
                BlockPos.ORIGIN,
                0,
                0.0D,
                "none",
                corridorState,
                corridorLength,
                zones.size(),
                0.0D,
                zoneSummary,
                "observation:safe_path:length=0:score=0.0"
            );
        }
        BlockPos retreat = bestZone != null
            ? bestZone.pos()
            : this.safeZoneDetector.findNearestSafe(center, safeZones);
        if (retreat == null || retreat.equals(center)) {
            return new ThreatMitigationPlan(
                center,
                0,
                100.0D,
                bestZone == null ? "none" : bestZone.classification(),
                corridorState,
                corridorLength,
                zones.size(),
                bestZone == null ? 0.0D : bestZone.safetyScore(),
                zoneSummary,
                "observation:safe_path:length=0:score=100.0"
            );
        }
        List<BlockPos> path = this.safePathFinder.findSafePath(center, retreat, this.environmentRiskMap);
        String pathSummary = this.safePathFinder.summarize(path, this.environmentRiskMap, retreat);
        return new ThreatMitigationPlan(
            retreat.toImmutable(),
            path.size(),
            this.safePathFinder.scorePath(path, this.environmentRiskMap, retreat),
            bestZone == null ? "none" : bestZone.classification(),
            corridorState,
            corridorLength,
            zones.size(),
            bestZone == null ? 0.0D : bestZone.safetyScore(),
            zoneSummary,
            pathSummary
        );
    }

    private record ForecastContext(
        int hostileCount,
        int densityHotspots,
        int regionalDanger,
        int patrolRisk,
        boolean raidActive,
        boolean badOmenNearby,
        int wardenSeverity,
        int spawnerThreat,
        int phantomRisk,
        int terrainRisk
    ) {
        ForecastContext(int hostileCount, int densityHotspots, int regionalDanger, int patrolRisk, boolean raidActive, boolean badOmenNearby) {
            this(hostileCount, densityHotspots, regionalDanger, patrolRisk, raidActive, badOmenNearby, 0, 0, 0, 0);
        }
    }

    private record ThreatMitigationPlan(
        BlockPos retreatPos,
        int pathLength,
        double pathScore,
        String zoneType,
        String corridorState,
        int corridorLength,
        int zoneCount,
        double zoneScore,
        String zoneSummary,
        String pathSummary
    ) {
        private ThreatMitigationPlan {
            retreatPos = retreatPos == null ? BlockPos.ORIGIN : retreatPos.toImmutable();
            pathLength = Math.max(0, pathLength);
            pathScore = Math.max(0.0D, Math.min(100.0D, pathScore));
            zoneType = zoneType == null || zoneType.isBlank() ? "none" : zoneType;
            corridorState = corridorState == null || corridorState.isBlank() ? "clear" : corridorState;
            corridorLength = Math.max(0, corridorLength);
            zoneCount = Math.max(0, zoneCount);
            zoneScore = Math.max(0.0D, Math.min(1.0D, zoneScore));
            zoneSummary = zoneSummary == null || zoneSummary.isBlank() ? "observation:safe_zones:count=0:best=none" : zoneSummary;
            pathSummary = pathSummary == null || pathSummary.isBlank() ? "observation:safe_path:length=0:score=0.0" : pathSummary;
        }
    }

    private String observationSituation(CompanionEntity companion) {
        if (companion.getPerceptionSnapshot().nearbyHostileCount() > 0) {
            return "combat";
        }
        if (companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.BUILD_STRUCTURE) {
            return "build";
        }
        return "explore";
    }

    private boolean hasTorch(CompanionEntity companion) {
        String summary = companion.getBehaviorSettings().getLastInventorySummary();
        return summary != null && summary.toLowerCase(Locale.ROOT).contains("torch");
    }

    static boolean shouldCompleteIdleCropHarvest(double distanceSq) {
        return distanceSq <= 6.25D;
    }

    static String formatAutonomousHostileReport(int hostileCount) {
        return "근처에 적대적인 몹이 " + hostileCount + "마리 보여요";
    }

    static BlockPos averageEntityPosition(List<? extends Entity> entities) {
        if (entities == null || entities.isEmpty()) {
            return BlockPos.ORIGIN;
        }
        double avgX = entities.stream().mapToDouble(Entity::getX).average().orElse(0.0D);
        double avgY = entities.stream().mapToDouble(Entity::getY).average().orElse(0.0D);
        double avgZ = entities.stream().mapToDouble(Entity::getZ).average().orElse(0.0D);
        return BlockPos.ofFloored(avgX, avgY, avgZ);
    }

    private static int countBlocks(CompanionEntity companion, net.minecraft.block.Block block, double range) {
        BlockPos center = companion.getBlockPos();
        int radius = (int) Math.ceil(range);
        int count = 0;
        for (BlockPos pos : BlockPos.iterate(center.add(-radius, -2, -radius), center.add(radius, 2, radius))) {
            if (companion.getWorld().getBlockState(pos).isOf(block) && center.isWithinDistance(pos, range)) {
                count++;
            }
        }
        return count;
    }

    static String checkThreatAlert(int hostileCount) {
        return hostileCount >= 5 ? "observe:threat_alert:" + hostileCount : "";
    }

    static String classifyThreatLevel(int hostileCount) {
        if (hostileCount <= 0) {
            return THREAT_NORMAL;
        }
        if (hostileCount <= 2) {
            return THREAT_CAUTION;
        }
        if (hostileCount <= 5) {
            return THREAT_DANGER;
        }
        return THREAT_CRITICAL;
    }

    public static String formatThreatLevelTag(int hostileCount) {
        if (hostileCount >= 5) {
            return TAG_DANGER;
        }
        if (hostileCount >= 3) {
            return TAG_CAUTION;
        }
        return "";
    }

    static String categorizeEntityType(String entityId) {
        String normalized = normalizeEntityId(entityId);
        if (normalized.isBlank()) {
            return "passive";
        }
        if ("ender_dragon".equals(normalized) || "wither".equals(normalized) || "elder_guardian".equals(normalized)) {
            return "boss";
        }
        if ("wolf".equals(normalized)
            || "bee".equals(normalized)
            || "polar_bear".equals(normalized)
            || "llama".equals(normalized)
            || "trader_llama".equals(normalized)
            || "iron_golem".equals(normalized)
            || "piglin".equals(normalized)
            || "zombified_piglin".equals(normalized)
            || "enderman".equals(normalized)) {
            return "neutral";
        }
        if (RegistryLexicon.isHostile(normalized)) {
            return "hostile";
        }
        return "passive";
    }

    static String formatEntityBreakdown(List<String> entityIds) {
        if (entityIds == null || entityIds.isEmpty()) {
            return "nearby:none";
        }
        Map<String, Map<String, Integer>> byCategory = new LinkedHashMap<>();
        for (String category : List.of("boss", "hostile", "neutral", "passive")) {
            byCategory.put(category, new LinkedHashMap<>());
        }
        for (String entityId : entityIds) {
            String normalizedId = normalizeEntityId(entityId);
            if (normalizedId.isBlank()) {
                continue;
            }
            byCategory.get(categorizeEntityType(normalizedId)).merge(normalizedId, 1, Integer::sum);
        }
        StringBuilder breakdown = new StringBuilder();
        for (String category : List.of("boss", "hostile", "neutral", "passive")) {
            Map<String, Integer> counts = byCategory.get(category);
            if (counts == null || counts.isEmpty()) {
                continue;
            }
            if (breakdown.length() > 0) {
                breakdown.append(' ');
            }
            breakdown.append(category)
                .append(':')
                .append(counts.values().stream().mapToInt(Integer::intValue).sum())
                .append('(')
                .append(counts.entrySet().stream()
                    .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
                    .map(entry -> displayEntityName(entry.getKey()) + "x" + entry.getValue())
                    .reduce((left, right) -> left + "," + right)
                    .orElse(""))
                .append(')');
        }
        return breakdown.length() == 0 ? "nearby:none" : breakdown.toString();
    }

    static String generateThreatReport(CompanionPerceptionSnapshot snapshot) {
        return generateThreatReport(snapshot, Double.POSITIVE_INFINITY);
    }

    static String generateThreatReport(CompanionPerceptionSnapshot snapshot, double nearestThreatDistance) {
        if (snapshot == null || snapshot.nearbyHostileCount() <= 0) {
            return "주변에 적은 안 보여요";
        }
        List<String> hostileIds = snapshot.nearbyEntities().stream()
            .map(ObservationReportHandler::normalizeEntityId)
            .filter(RegistryLexicon::isHostile)
            .toList();
        int hostileCount = hostileIds.isEmpty() ? snapshot.nearbyHostileCount() : hostileIds.size();
        boolean containsCreeper = hostileIds.stream().anyMatch("creeper"::equals);
        String breakdown = hostileIds.isEmpty()
            ? "적대적인 몹 " + hostileCount + "마리"
            : localizedEntityBreakdown(hostileIds);
        StringBuilder report = new StringBuilder();
        String threatLevel = classifyThreatLevel(hostileCount);
        if (containsCreeper && THREAT_CAUTION.equals(threatLevel)) {
            threatLevel = THREAT_DANGER;
        }
        boolean urgentByDistance = nearestThreatDistance < 5.0D;
        if (urgentByDistance) {
            report.append(TAG_CRITICAL);
        }
        if (!THREAT_NORMAL.equals(threatLevel) && (!urgentByDistance || !THREAT_CRITICAL.equals(threatLevel))) {
            report.append(threatLevel).append(' ');
        }
        report.append("주변에 ").append(breakdown).append(" 있어요");
        if (containsCreeper) {
            report.append(" 크리퍼도 보여요!");
        }
        return report.toString();
    }

    static boolean shouldReportLowHealth(double currentHealth, double maxHealth) {
        return maxHealth > 0.0D && (currentHealth / maxHealth) < 0.30D;
    }

    static boolean isInventoryNearlyFull(int usedSlots, int capacitySlots) {
        return capacitySlots > 0 && usedSlots >= Math.ceil(capacitySlots * 0.9D);
    }

    static String formatLowHealthAlert() {
        return "체력이 낮아요";
    }

    static String formatInventoryPressureAlert() {
        return "인벤토리가 거의 찼어요";
    }

    static String formatLowDurabilityAlert() {
        return "장비 수리가 필요해요";
    }

    static String formatNearbyContainersReport(List<BlockPos> positions) {
        if (positions == null || positions.isEmpty()) {
            return "근처에 보관함은 안 보여요";
        }
        return "근처 보관함 " + positions.size() + "개가 보여요";
    }

    static String formatHazardReport(int hazardBlocks, int hostileCount) {
        if (hazardBlocks <= 0 && hostileCount <= 0) {
            return "주변 위험은 크지 않아요";
        }
        return "주변 위험: 용암/화재 " + hazardBlocks + ", 적대 몹 " + hostileCount;
    }

    static int usedInventorySlots(String summary) {
        return parseInventorySummary(summary).size();
    }

    static String formatCategorizedInventoryReport(Map<String, Integer> items) {
        Map<String, Integer> tools = new LinkedHashMap<>();
        Map<String, Integer> resources = new LinkedHashMap<>();
        Map<String, Integer> food = new LinkedHashMap<>();
        items.forEach((name, count) -> {
            String category = inventoryCategory(name);
            switch (category) {
                case "tool" -> tools.put(name, count);
                case "food" -> food.put(name, count);
                default -> resources.put(name, count);
            }
        });
        return "도구: " + joinCountEntries(new java.util.TreeMap<>(tools), value -> value)
            + " / 자원: " + joinCountEntries(new java.util.TreeMap<>(resources), value -> value)
            + " / 음식: " + joinCountEntries(new java.util.TreeMap<>(food), value -> value);
    }

    private static String inventoryCategory(String itemName) {
        String normalized = itemName == null ? "" : itemName.toLowerCase(Locale.ROOT);
        if (normalized.contains("pickaxe")
            || normalized.contains("sword")
            || normalized.contains("axe")
            || normalized.contains("shovel")
            || normalized.contains("hoe")
            || normalized.contains("bow")
            || normalized.contains("crossbow")
            || normalized.contains("shield")
            || normalized.contains("helmet")
            || normalized.contains("chestplate")
            || normalized.contains("leggings")
            || normalized.contains("boots")) {
            return "tool";
        }
        if (normalized.contains("bread")
            || normalized.contains("beef")
            || normalized.contains("pork")
            || normalized.contains("chicken")
            || normalized.contains("mutton")
            || normalized.contains("rabbit")
            || normalized.contains("potato")
            || normalized.contains("carrot")
            || normalized.contains("apple")
            || normalized.contains("salmon")
            || normalized.contains("cod")) {
            return "food";
        }
        return "resource";
    }

    private static String dayPhase(long timeOfDay) {
        long normalized = Math.floorMod(timeOfDay, 24000L);
        if (normalized < 1000L) {
            return "dawn";
        }
        if (normalized < 12000L) {
            return "day";
        }
        if (normalized < 13000L) {
            return "dusk";
        }
        return "night";
    }

    private static String weatherPhase(boolean raining, boolean thundering) {
        if (thundering) {
            return "thunder";
        }
        return raining ? "rain" : "clear";
    }

    private static String sanitizeStatusToken(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        return value.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    private static String joinCountEntries(Map<String, Integer> counts, java.util.function.Function<String, String> formatter) {
        if (counts == null || counts.isEmpty()) {
            return "없음";
        }
        return counts.entrySet().stream()
            .map(entry -> formatter.apply(entry.getKey()) + " " + entry.getValue())
            .reduce((left, right) -> left + ", " + right)
            .orElse("없음");
    }

    static String displayEntityName(String entityId) {
        return switch (normalizeEntityId(entityId)) {
            case "zombie" -> "좀비";
            case "skeleton" -> "스켈레톤";
            case "creeper" -> "크리퍼";
            case "spider" -> "거미";
            case "enderman" -> "엔더맨";
            case "pig" -> "돼지";
            case "cow" -> "소";
            case "sheep" -> "양";
            case "chicken" -> "닭";
            case "hostile" -> "적";
            default -> {
                String normalized = normalizeEntityId(entityId);
                yield normalized.isBlank() ? "" : normalized.replace('_', ' ');
            }
        };
    }

    static String displayBlockName(String blockId) {
        return switch (blockId) {
            case "coal_ore" -> "석탄 광석";
            case "iron_ore" -> "철광석";
            case "cobblestone" -> "조약돌";
            case "stone" -> "돌";
            case "torch" -> "횃불";
            default -> blockId == null ? "" : blockId.replace('_', ' ');
        };
    }

    private static String formatHealthValue(double health) {
        return Math.abs(health - Math.rint(health)) < 0.05D
            ? Integer.toString((int) Math.rint(health))
            : String.format(Locale.ROOT, "%.1f", health);
    }

    private static String normalizeEntityId(String entityId) {
        if (entityId == null || entityId.isBlank()) {
            return "";
        }
        String normalized = entityId.trim().toLowerCase(Locale.ROOT);
        if (normalized.startsWith("entity.minecraft.")) {
            return normalized.substring("entity.minecraft.".length());
        }
        if (normalized.contains(":")) {
            return normalized.substring(normalized.indexOf(':') + 1);
        }
        return normalized;
    }

    private static String localizedEntityBreakdown(List<String> entityIds) {
        Map<String, Integer> counts = entityTypeCounts(entityIds, "");
        return counts.entrySet().stream()
            .map(entry -> displayEntityName(entry.getKey()) + " " + entry.getValue() + "마리")
            .reduce((left, right) -> left + ", " + right)
            .orElse("적대적인 몹");
    }

    private double nearestHostileDistance(CompanionEntity companion) {
        return companion.getWorld().getOtherEntities(
            companion,
            new Box(companion.getBlockPos()).expand(COUNT_RANGE),
            entity -> entity.isAlive() && !entity.isSpectator()
        ).stream()
            .filter(entity -> RegistryLexicon.isHostile(Registries.ENTITY_TYPE.getId(entity.getType()).getPath()))
            .mapToDouble(companion::distanceTo)
            .min()
            .orElse(Double.POSITIVE_INFINITY);
    }

    private int lowDurabilityItemCount(CompanionEntity companion) {
        int count = 0;
        for (net.minecraft.item.ItemStack stack : companion.getArmorItems()) {
            if (isLowDurability(stack)) {
                count++;
            }
        }
        if (isLowDurability(companion.getMainHandStack())) {
            count++;
        }
        if (isLowDurability(companion.getOffHandStack())) {
            count++;
        }
        return count;
    }

    private boolean isLowDurability(net.minecraft.item.ItemStack stack) {
        return stack != null
            && !stack.isEmpty()
            && stack.isDamageable()
            && stack.getMaxDamage() > 0
            && (double) (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage() < 0.10D;
    }

    private Entity findFocusedEntity(CompanionEntity companion) {
        Vec3d eyePos = companion.getEyePos();
        Vec3d look = companion.getRotationVec(1.0F).normalize();
        List<Entity> nearby = companion.getWorld().getOtherEntities(
            companion,
            companion.getBoundingBox().expand(INSPECT_RANGE),
            entity -> entity.isAlive() && !entity.isSpectator()
        );
        Entity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Entity entity : nearby) {
            Vec3d offset = entity.getBoundingBox().getCenter().subtract(eyePos);
            double distance = offset.length();
            if (distance > INSPECT_RANGE || distance <= 0.01D) {
                continue;
            }
            double alignment = look.dotProduct(offset.normalize());
            if (alignment < 0.94D) {
                continue;
            }
            if (distance < bestDistance) {
                best = entity;
                bestDistance = distance;
            }
        }
        return best;
    }

    private String tickPendingIdleHelp(CompanionEntity companion) {
        if (companion.getPerceptionSnapshot().nearbyHostileCount() > 0) {
            clearPendingIdleHelp();
            return "";
        }
        Optional<ItemEntity> pendingItem = pendingIdleItem(companion);
        if (pendingItem.isPresent()) {
            return continueIdleItemPickup(companion, pendingItem.get());
        }
        Optional<BlockPos> pendingCrop = pendingIdleCrop(companion);
        if (pendingCrop.isPresent()) {
            return continueIdleCropHarvest(companion, pendingCrop.get());
        }
        clearPendingIdleHelp();
        return "";
    }

    private String startIdleHelp(CompanionEntity companion) {
        Optional<ItemEntity> nearbyItem = findNearbyOwnerItem(companion);
        if (nearbyItem.isPresent()) {
            this.pendingIdleItemId = nearbyItem.get().getUuid();
            this.pendingIdleCropPos = null;
            return continueIdleItemPickup(companion, nearbyItem.get());
        }
        Optional<BlockPos> nearbyCrop = findNearbyOwnerCrop(companion);
        if (nearbyCrop.isPresent()) {
            this.pendingIdleCropPos = nearbyCrop.get().toImmutable();
            this.pendingIdleItemId = null;
            return continueIdleCropHarvest(companion, nearbyCrop.get());
        }
        return "";
    }

    private Optional<ItemEntity> findNearbyOwnerItem(CompanionEntity companion) {
        ServerPlayerEntity ownerItem = companion.getOwnerPlayer();
        if (ownerItem == null) {
            return Optional.empty();
        }
        return companion.getWorld()
            .getEntitiesByClass(
                ItemEntity.class,
                ownerItem.getBoundingBox().expand(8.0D),
                item -> item.isAlive() && !item.getStack().isEmpty()
            )
            .stream()
            .min(Comparator.comparingDouble(companion::squaredDistanceTo));
    }

    private Optional<BlockPos> findNearbyOwnerCrop(CompanionEntity companion) {
        ServerPlayerEntity ownerCrop = companion.getOwnerPlayer();
        if (ownerCrop == null) {
            return Optional.empty();
        }
        BlockPos center = ownerCrop.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-8, -2, -8), center.add(8, 2, 8))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (state.getBlock() instanceof CropBlock crop && crop.isMature(state)) {
                return Optional.of(pos.toImmutable());
            }
        }
        return Optional.empty();
    }

    private Optional<ItemEntity> pendingIdleItem(CompanionEntity companion) {
        if (this.pendingIdleItemId == null) {
            return Optional.empty();
        }
        return companion.getWorld()
            .getEntitiesByClass(ItemEntity.class, companion.getBoundingBox().expand(24.0D), item -> item.isAlive() && this.pendingIdleItemId.equals(item.getUuid()))
            .stream()
            .findFirst();
    }

    private Optional<BlockPos> pendingIdleCrop(CompanionEntity companion) {
        if (this.pendingIdleCropPos == null) {
            return Optional.empty();
        }
        BlockState state = companion.getWorld().getBlockState(this.pendingIdleCropPos);
        if (state.getBlock() instanceof CropBlock crop && crop.isMature(state)) {
            return Optional.of(this.pendingIdleCropPos.toImmutable());
        }
        return Optional.empty();
    }

    private String continueIdleItemPickup(CompanionEntity companion, ItemEntity target) {
        if (!target.isAlive() || target.getStack().isEmpty()) {
            clearPendingIdleHelp();
            return "";
        }
        if (!shouldCompleteIdleItemPickup(companion.squaredDistanceTo(target))) {
            companion.getNavigation().startMovingTo(target, 1.05D);
            return "";
        }
        ItemStack recovered = target.getStack().copy();
        companion.getInventoryController().add(recovered);
        target.discard();
        companion.getBehaviorSettings().setLastWorkCycleSummary("observe:idle-pickup");
        clearPendingIdleHelp();
        return "바닥 아이템 주웠어요";
    }

    private String continueIdleCropHarvest(CompanionEntity companion, BlockPos cropPos) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            clearPendingIdleHelp();
            return "";
        }
        BlockState state = serverWorld.getBlockState(cropPos);
        if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMature(state)) {
            clearPendingIdleHelp();
            return "";
        }
        if (!shouldCompleteIdleCropHarvest(companion.squaredDistanceTo(cropPos.getX() + 0.5D, cropPos.getY(), cropPos.getZ() + 0.5D))) {
            companion.getNavigation().startMovingTo(cropPos.getX() + 0.5D, cropPos.getY(), cropPos.getZ() + 0.5D, 1.0D);
            return "";
        }
        List<ItemStack> drops = net.minecraft.block.Block.getDroppedStacks(state, serverWorld, cropPos, null, companion, ItemStack.EMPTY);
        serverWorld.breakBlock(cropPos, false, companion);
        for (ItemStack drop : drops) {
            companion.getInventoryController().add(drop);
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary("observe:idle-harvest");
        clearPendingIdleHelp();
        return "작물 수확했어요";
    }

    private void clearPendingIdleHelp() {
        this.pendingIdleItemId = null;
        this.pendingIdleCropPos = null;
    }
}
