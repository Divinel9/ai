package dev.aicompanion.mod.observation.curiosity;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.PersonalityType;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.observation.scanner.BiomeEntryDetector;
import dev.aicompanion.mod.observation.scanner.OreDetector;
import dev.aicompanion.mod.observation.scanner.RareMobDetector;
import dev.aicompanion.mod.observation.scanner.StructureDetector;
import dev.aicompanion.mod.task.event.TaskEventBus;
import dev.aicompanion.mod.task.learning.LearningEngine;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class CuriosityDriver {
    public static final double CURIOSITY_NEW_BONUS = 0.5D;
    public static final double CURIOSITY_DECAY = 0.02D;
    public static final int MAX_CURIOSITY_LEVEL = 10;
    public static final int SCAN_INTERVAL_TICKS = 100;
    public static final int INITIAL_CURIOSITY = 3;
    public static final int MAX_DISCOVERY_RECORDS = 200;
    public static final double DUPLICATE_RANGE = 16.0D;
    public static final double CURIOSITY_EXPLORE_BONUS_PER_LEVEL = 0.03D;
    public static final double BASE_SCAN_RADIUS = 16.0D;
    public static final double RADIUS_PER_LEVEL = 3.2D;
    public static final double MAX_SCAN_RADIUS = 32.0D;
    public static final double RARITY_DIAMOND = 1.0D;
    public static final double RARITY_EMERALD = 0.9D;
    public static final double RARITY_STRONGHOLD = 0.95D;
    public static final double RARITY_VILLAGE = 0.5D;
    public static final double MIN_CURIOSITY = 1.0D;
    public static final int DISCOVERIES_PER_LEVEL = 5;
    public static final double LEVEL_SCALING = 1.5D;
    public static final long CURIOSITY_DECAY_INTERVAL = 24000L;
    public static final double DECAY_AMOUNT = 0.5D;
    public static final long SUGGEST_INTERVAL = 12000L;
    public static final int MOB_CLUSTER_THRESHOLD = 5;
    public static final int MAP_MAX_MARKERS = 100;
    public static final int SUMMARY_INTERVAL_DAYS = 7;
    public static final String NBT_KEY_CURIOSITY = "curiosity_data";
    public static final String NBT_KEY_DISCOVERIES = "discoveries";
    public static final double SHARE_MIN_TRUST = 0.3D;
    public static final double HIGH_TRUST_ENTHUSIASM_BONUS = 0.2D;
    public static final int ACTION_CHAIN_MAX_LENGTH = 3;
    public static final double DANGER_WARNING_DISTANCE = 32.0D;
    public static final int TOTAL_OVERWORLD_BIOMES = 50;
    public static final int TOTAL_NETHER_BIOMES = 5;
    public static final int TOTAL_END_BIOMES = 5;
    public static final int TOTAL_STRUCTURE_TYPES = 15;
    public static final int TOTAL_MOB_TYPES = 70;
    public static final int TOTAL_ORE_TYPES = 10;
    public static final double HALF_COMPLETE_BONUS = 1.0D;
    public static final double THREE_QUARTER_BONUS = 2.0D;
    public static final double FULL_COMPLETE_BONUS = 5.0D;
    public static final int EFFICIENCY_WINDOW_BLOCKS = 500;
    public static final double MIN_EFFICIENCY = 0.001D;
    public static final double DANGER_AVOIDANCE_RADIUS = 16.0D;
    public static final double REVISIT_INTEREST_DECAY = 0.5D;
    public static final int MAX_REVISITS_BEFORE_ZERO = 3;
    public static final double EXPERIENCE_CURIOSITY_WEIGHT = 0.15D;
    public static final long DEBUG_LOG_INTERVAL = 400L;
    private static final int BIOME_CHECK_INTERVAL = 200;
    private static final int RUN_INTERVAL = 30;
    private static final int CACHE_VALID_TICKS = 30;
    private static final boolean COMBAT_DISABLE = true;
    private static final int CURIOSITY_TICK_STAGGER = 5;
    private static final String REPORT_KEY_PREFIX = "discovery_report";
    private static final String EVENT_KEY_PREFIX = "curiosity_event_";
    private static final double BIOME_DISCOVERY_EXCITEMENT = 0.8D;
    private static final double STRUCTURE_INTEREST_DEFAULT = 0.75D;
    private static final double ORE_INTEREST_DEFAULT = 0.85D;
    private static final double MOB_INTEREST_DEFAULT = 0.65D;
    private static final double ANOMALY_INTEREST_DEFAULT = 0.7D;
    private static final int RECENT_DISCOVERY_LIMIT = 5;
    private static final int SUGGEST_MAX = 2;
    private static final String CONTEXT_SEPARATOR = "|";

    private final Map<String, Double> curiosityScores = new LinkedHashMap<>();
    private final Map<DiscoveryCategory, Set<String>> discoveredTargets = new EnumMap<>(DiscoveryCategory.class);
    private final Map<String, BlockPos> mapMarkers = new LinkedHashMap<>();
    private final Map<String, Integer> directionVisits = new LinkedHashMap<>();
    private final ArrayDeque<DiscoveryRecord> discoveryRecords = new ArrayDeque<>();
    private final Set<String> catalogMilestones = new LinkedHashSet<>();
    private final TaskEventBus eventBus = new TaskEventBus();
    private final BiomeEntryDetector biomeEntryDetector = new BiomeEntryDetector();
    private final StructureDetector structureDetector = new StructureDetector();
    private final OreDetector oreDetector = new OreDetector();
    private final RareMobDetector rareMobDetector = new RareMobDetector();

    private double curiosityLevel = INITIAL_CURIOSITY;
    private long lastScanTick = Long.MIN_VALUE / 4L;
    private long lastBiomeCheckTick = Long.MIN_VALUE / 4L;
    private long lastDecayTick = Long.MIN_VALUE / 4L;
    private long lastSuggestionTick = Long.MIN_VALUE / 4L;
    private long lastDiscoveryTick = Long.MIN_VALUE / 4L;
    private long lastDebugTick = Long.MIN_VALUE / 4L;
    private int totalDiscoveries;
    private double explorationWindowBlocks;
    private int explorationWindowDiscoveries;
    private String lastBiome = "";
    private String lastReportCode = "";
    private String pendingExploreTarget = "";
    private String lastLearningTarget = "";
    private BlockPos lastExplorationPos = BlockPos.ORIGIN;

    public CuriosityDriver() {
        for (DiscoveryCategory category : DiscoveryCategory.values()) {
            this.discoveredTargets.put(category, new LinkedHashSet<>());
        }
        this.directionVisits.put("north", 0);
        this.directionVisits.put("south", 0);
        this.directionVisits.put("east", 0);
        this.directionVisits.put("west", 0);
    }

    public enum DiscoveryCategory {
        BIOME,
        STRUCTURE,
        MOB,
        ORE,
        ANOMALY
    }

    public record DiscoveryRecord(
        DiscoveryCategory category,
        String target,
        BlockPos pos,
        long gameTick,
        double interest,
        double rarity,
        double danger,
        int revisits
    ) {
        public DiscoveryRecord {
            category = category == null ? DiscoveryCategory.ANOMALY : category;
            target = sanitize(target);
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
            gameTick = Math.max(0L, gameTick);
            interest = clamp01(interest);
            rarity = clamp01(rarity);
            danger = clamp01(danger);
            revisits = Math.max(0, revisits);
        }

        NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putString("Category", this.category.name());
            nbt.putString("Target", this.target);
            nbt.putInt("X", this.pos.getX());
            nbt.putInt("Y", this.pos.getY());
            nbt.putInt("Z", this.pos.getZ());
            nbt.putLong("GameTick", this.gameTick);
            nbt.putDouble("Interest", this.interest);
            nbt.putDouble("Rarity", this.rarity);
            nbt.putDouble("Danger", this.danger);
            nbt.putInt("Revisits", this.revisits);
            return nbt;
        }

        static DiscoveryRecord fromNbt(NbtCompound nbt) {
            return new DiscoveryRecord(
                parseCategory(nbt.getString("Category")),
                nbt.getString("Target"),
                new BlockPos(nbt.getInt("X"), nbt.getInt("Y"), nbt.getInt("Z")),
                nbt.getLong("GameTick"),
                nbt.getDouble("Interest"),
                nbt.getDouble("Rarity"),
                nbt.getDouble("Danger"),
                nbt.getInt("Revisits")
            );
        }
    }

    public void tick(CompanionEntity companion) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld world)) {
            return;
        }
        long tick = world.getTime();
        if (!shouldRun(tick, companion.isInCombat()) || Math.floorMod(tick, CURIOSITY_TICK_STAGGER) != 0L) {
            return;
        }
        this.lastScanTick = tick;
        applyPersonalityBias(companion);
        trackExplorationMovement(companion.getBlockPos());
        companion.getMemorySystem().recordVisitedPosition(companion.getBlockPos());
        rememberDirectionVisit(companion.getBlockPos());
        decayIfNeeded(companion, tick);
        scanBiome(companion, world, tick);
        scanStructures(companion, world, tick);
        scanOres(companion, world, tick);
        scanRareMobs(companion, world, tick);
        scanAnomalies(companion, tick);
        refreshLearningExploreTarget(companion);
        publishSummaryContext(companion, tick);
        debugTick(companion, tick);
    }

    public double getCuriosityBonus(String observationType, Set<String> knownTypes) {
        return isNovel(observationType, knownTypes) ? 2.0D : 0.0D;
    }

    public boolean isNovel(String observationType, Set<String> knownTypes) {
        String normalized = sanitize(observationType);
        return !normalized.isBlank() && (knownTypes == null || !knownTypes.contains(normalized));
    }

    public String emitCuriosityCode(String observationType) {
        return "observation:curious:type=" + sanitize(observationType);
    }

    public double getCuriosityScore(String target) {
        return this.curiosityScores.getOrDefault(sanitize(target), 0.0D);
    }

    public double recordObservation(String target, boolean isNew) {
        String normalized = sanitize(target);
        if (normalized.isBlank()) {
            return 0.0D;
        }
        double current = this.curiosityScores.getOrDefault(normalized, 0.0D);
        double updated = Math.max(0.0D, current + (isNew ? CURIOSITY_NEW_BONUS : 0.0D));
        this.curiosityScores.put(normalized, updated);
        return updated;
    }

    public void decay(String target) {
        String normalized = sanitize(target);
        if (normalized.isBlank()) {
            return;
        }
        this.curiosityScores.put(normalized, Math.max(0.0D, this.curiosityScores.getOrDefault(normalized, 0.0D) - CURIOSITY_DECAY));
    }

    public boolean shouldRun(long tick, boolean inCombat) {
        if (COMBAT_DISABLE && inCombat) {
            return false;
        }
        if (tick - this.lastScanTick <= CACHE_VALID_TICKS) {
            return false;
        }
        return Math.floorMod(tick, RUN_INTERVAL) == 0L || tick - this.lastScanTick >= SCAN_INTERVAL_TICKS;
    }

    public int curiosityLevel() {
        return (int) Math.round(Math.max(MIN_CURIOSITY, Math.min(MAX_CURIOSITY_LEVEL, this.curiosityLevel)));
    }

    public double explorationBonus() {
        double missingCatalogPressure = catalogCoverage() < 0.5D ? 0.1D : 0.0D;
        return curiosityLevel() * CURIOSITY_EXPLORE_BONUS_PER_LEVEL + missingCatalogPressure;
    }

    public Optional<String> suggestedExplorationTarget() {
        if (this.pendingExploreTarget == null || this.pendingExploreTarget.isBlank()) {
            return leastExploredDirection();
        }
        return Optional.of(this.pendingExploreTarget);
    }

    public String leastExploredDirectionCode() {
        return leastExploredDirection().map(direction -> "discovery:unexplored:direction=" + direction).orElse("discovery:unexplored:none");
    }

    public List<String> recentDiscoveryCodes(int limit) {
        int max = Math.max(1, limit);
        List<String> recent = new ArrayList<>();
        for (DiscoveryRecord record : this.discoveryRecords) {
            recent.add(buildReport(record, 0.0D, directionFromOrigin(record.pos()), trustModifier(0)));
            if (recent.size() >= max) {
                break;
            }
        }
        return List.copyOf(recent);
    }

    public String latestSummaryCode() {
        if (this.lastReportCode == null || this.lastReportCode.isBlank()) {
            return "discovery:summary:none";
        }
        return this.lastReportCode;
    }

    public double mapCoverage() {
        return Math.min(1.0D, this.mapMarkers.size() / 100.0D);
    }

    public double catalogCoverage() {
        double discovered = this.discoveredTargets.values().stream().mapToInt(Set::size).sum();
        double total = TOTAL_OVERWORLD_BIOMES + TOTAL_NETHER_BIOMES + TOTAL_END_BIOMES + TOTAL_STRUCTURE_TYPES + TOTAL_MOB_TYPES + TOTAL_ORE_TYPES;
        return Math.max(0.0D, Math.min(1.0D, discovered / total));
    }

    public double categoryCoverage(DiscoveryCategory category) {
        DiscoveryCategory safeCategory = category == null ? DiscoveryCategory.ANOMALY : category;
        double total = switch (safeCategory) {
            case BIOME -> TOTAL_OVERWORLD_BIOMES + TOTAL_NETHER_BIOMES + TOTAL_END_BIOMES;
            case STRUCTURE -> TOTAL_STRUCTURE_TYPES;
            case MOB -> TOTAL_MOB_TYPES;
            case ORE -> TOTAL_ORE_TYPES;
            case ANOMALY -> 5.0D;
        };
        return Math.max(0.0D, Math.min(1.0D, this.discoveredTargets.get(safeCategory).size() / total));
    }

    public String catalogStatusCode(DiscoveryCategory category) {
        DiscoveryCategory safeCategory = category == null ? DiscoveryCategory.ANOMALY : category;
        int discovered = this.discoveredTargets.get(safeCategory).size();
        int total = switch (safeCategory) {
            case BIOME -> TOTAL_OVERWORLD_BIOMES + TOTAL_NETHER_BIOMES + TOTAL_END_BIOMES;
            case STRUCTURE -> TOTAL_STRUCTURE_TYPES;
            case MOB -> TOTAL_MOB_TYPES;
            case ORE -> TOTAL_ORE_TYPES;
            case ANOMALY -> 5;
        };
        StringBuilder code = new StringBuilder("discovery:catalog:")
            .append(safeCategory.name().toLowerCase(Locale.ROOT))
            .append("=")
            .append(String.format(Locale.ROOT, "%.2f", categoryCoverage(safeCategory)))
            .append(":total=")
            .append(discovered)
            .append("/")
            .append(total);
        if (safeCategory == DiscoveryCategory.ORE) {
            code.append(":recommended_y=").append(recommendedOreY());
        }
        if (safeCategory == DiscoveryCategory.MOB) {
            code.append(":hostile_ratio=").append(String.format(Locale.ROOT, "%.2f", hostileMobRatio()));
        }
        return code.toString();
    }

    public Optional<String> rememberDiscovery(DiscoveryCategory category, String target, BlockPos pos, long tick, double interest, double danger) {
        return registerDiscovery(null, category, target, pos, tick, interest, rarityFor(category, target), danger);
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtCompound root = new NbtCompound();
        root.putDouble("CuriosityLevel", this.curiosityLevel);
        root.putInt("TotalDiscoveries", this.totalDiscoveries);
        root.putLong("LastScanTick", this.lastScanTick);
        root.putLong("LastBiomeCheckTick", this.lastBiomeCheckTick);
        root.putLong("LastDecayTick", this.lastDecayTick);
        root.putLong("LastSuggestionTick", this.lastSuggestionTick);
        root.putLong("LastDiscoveryTick", this.lastDiscoveryTick);
        root.putLong("LastDebugTick", this.lastDebugTick);
        root.putDouble("ExplorationWindowBlocks", this.explorationWindowBlocks);
        root.putInt("ExplorationWindowDiscoveries", this.explorationWindowDiscoveries);
        root.putString("LastBiome", this.lastBiome);
        root.putString("LastReportCode", this.lastReportCode);
        root.putString("PendingExploreTarget", this.pendingExploreTarget);
        root.putString("LastLearningTarget", this.lastLearningTarget);
        root.putInt("LastExplorationX", this.lastExplorationPos.getX());
        root.putInt("LastExplorationY", this.lastExplorationPos.getY());
        root.putInt("LastExplorationZ", this.lastExplorationPos.getZ());
        NbtCompound scoreNbt = new NbtCompound();
        this.curiosityScores.forEach(scoreNbt::putDouble);
        root.put("Scores", scoreNbt);
        NbtCompound catalogNbt = new NbtCompound();
        for (Map.Entry<DiscoveryCategory, Set<String>> entry : this.discoveredTargets.entrySet()) {
            NbtList list = new NbtList();
            for (String value : entry.getValue()) {
                list.add(net.minecraft.nbt.NbtString.of(value));
            }
            catalogNbt.put(entry.getKey().name(), list);
        }
        root.put("Catalog", catalogNbt);
        NbtCompound markerNbt = new NbtCompound();
        this.mapMarkers.forEach((key, pos) -> {
            NbtCompound marker = new NbtCompound();
            marker.putInt("X", pos.getX());
            marker.putInt("Y", pos.getY());
            marker.putInt("Z", pos.getZ());
            markerNbt.put(key, marker);
        });
        root.put("Markers", markerNbt);
        NbtList milestoneNbt = new NbtList();
        for (String milestone : this.catalogMilestones) {
            milestoneNbt.add(net.minecraft.nbt.NbtString.of(milestone));
        }
        root.put("CatalogMilestones", milestoneNbt);
        NbtCompound directionNbt = new NbtCompound();
        this.directionVisits.forEach(directionNbt::putInt);
        root.put("Directions", directionNbt);
        NbtList records = new NbtList();
        for (DiscoveryRecord record : this.discoveryRecords) {
            records.add(record.toNbt());
        }
        root.put(NBT_KEY_DISCOVERIES, records);
        nbt.put(NBT_KEY_CURIOSITY, root);
    }

    public void readNbt(NbtCompound nbt) {
        this.curiosityScores.clear();
        this.mapMarkers.clear();
        this.discoveryRecords.clear();
        this.catalogMilestones.clear();
        for (Set<String> values : this.discoveredTargets.values()) {
            values.clear();
        }
        if (nbt == null || !nbt.contains(NBT_KEY_CURIOSITY, NbtElement.COMPOUND_TYPE)) {
            this.curiosityLevel = INITIAL_CURIOSITY;
            this.totalDiscoveries = 0;
            this.lastDiscoveryTick = Long.MIN_VALUE / 4L;
            this.lastDebugTick = Long.MIN_VALUE / 4L;
            this.explorationWindowBlocks = 0.0D;
            this.explorationWindowDiscoveries = 0;
            this.lastBiome = "";
            this.lastReportCode = "";
            this.pendingExploreTarget = "";
            this.lastLearningTarget = "";
            this.lastExplorationPos = BlockPos.ORIGIN;
            return;
        }
        NbtCompound root = nbt.getCompound(NBT_KEY_CURIOSITY);
        this.curiosityLevel = root.contains("CuriosityLevel") ? root.getDouble("CuriosityLevel") : INITIAL_CURIOSITY;
        this.totalDiscoveries = root.getInt("TotalDiscoveries");
        this.lastScanTick = root.getLong("LastScanTick");
        this.lastBiomeCheckTick = root.getLong("LastBiomeCheckTick");
        this.lastDecayTick = root.getLong("LastDecayTick");
        this.lastSuggestionTick = root.getLong("LastSuggestionTick");
        this.lastDiscoveryTick = root.getLong("LastDiscoveryTick");
        this.lastDebugTick = root.getLong("LastDebugTick");
        this.explorationWindowBlocks = root.getDouble("ExplorationWindowBlocks");
        this.explorationWindowDiscoveries = root.getInt("ExplorationWindowDiscoveries");
        this.lastBiome = root.getString("LastBiome");
        this.lastReportCode = root.getString("LastReportCode");
        this.pendingExploreTarget = root.getString("PendingExploreTarget");
        this.lastLearningTarget = root.getString("LastLearningTarget");
        this.lastExplorationPos = new BlockPos(root.getInt("LastExplorationX"), root.getInt("LastExplorationY"), root.getInt("LastExplorationZ"));
        NbtCompound scoreNbt = root.getCompound("Scores");
        for (String key : scoreNbt.getKeys()) {
            this.curiosityScores.put(key, scoreNbt.getDouble(key));
        }
        NbtCompound catalogNbt = root.getCompound("Catalog");
        for (String categoryKey : catalogNbt.getKeys()) {
            DiscoveryCategory category = parseCategory(categoryKey);
            for (NbtElement element : catalogNbt.getList(categoryKey, NbtElement.STRING_TYPE)) {
                this.discoveredTargets.get(category).add(element.asString());
            }
        }
        NbtCompound markerNbt = root.getCompound("Markers");
        for (String key : markerNbt.getKeys()) {
            NbtCompound marker = markerNbt.getCompound(key);
            this.mapMarkers.put(key, new BlockPos(marker.getInt("X"), marker.getInt("Y"), marker.getInt("Z")));
        }
        for (NbtElement element : root.getList("CatalogMilestones", NbtElement.STRING_TYPE)) {
            this.catalogMilestones.add(element.asString());
        }
        this.directionVisits.replaceAll((ignored, value) -> 0);
        NbtCompound directionNbt = root.getCompound("Directions");
        for (String key : directionNbt.getKeys()) {
            this.directionVisits.put(key, directionNbt.getInt(key));
        }
        for (NbtElement element : root.getList(NBT_KEY_DISCOVERIES, NbtElement.COMPOUND_TYPE)) {
            this.discoveryRecords.addLast(DiscoveryRecord.fromNbt((NbtCompound) element));
        }
    }

    public TaskEventBus eventBus() {
        return this.eventBus;
    }

    private void scanBiome(CompanionEntity companion, ServerWorld world, long tick) {
        if (tick - this.lastBiomeCheckTick < BIOME_CHECK_INTERVAL) {
            return;
        }
        this.lastBiomeCheckTick = tick;
        String currentBiome = this.biomeEntryDetector.getCurrentBiome(world, companion.getBlockPos());
        this.biomeEntryDetector.detectBiomeChange(this.lastBiome, currentBiome);
        if (!sanitize(currentBiome).isBlank() && !this.discoveredTargets.get(DiscoveryCategory.BIOME).contains(sanitize(currentBiome))) {
            registerDiscovery(companion, DiscoveryCategory.BIOME, currentBiome, companion.getBlockPos(), tick, BIOME_DISCOVERY_EXCITEMENT, rarityFor(DiscoveryCategory.BIOME, currentBiome), 0.15D);
        }
        this.lastBiome = sanitize(currentBiome);
    }

    private void scanStructures(CompanionEntity companion, ServerWorld world, long tick) {
        int radius = (int) Math.round(scanRadius(companion));
        for (StructureDetector.DetectedStructure structure : this.structureDetector.detectStructures(world, companion.getBlockPos(), radius)) {
            registerDiscovery(companion, DiscoveryCategory.STRUCTURE, structure.type(), structure.pos(), tick, structureInterest(structure.type()), rarityFor(DiscoveryCategory.STRUCTURE, structure.type()), structureDanger(structure.type()));
        }
    }

    private void scanOres(CompanionEntity companion, ServerWorld world, long tick) {
        Map<BlockPos, String> nearbyBlocks = new LinkedHashMap<>();
        Map<String, BlockPos> firstPositions = new LinkedHashMap<>();
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-OreDetector.ORE_SCAN_RADIUS, -OreDetector.ORE_SCAN_RADIUS, -OreDetector.ORE_SCAN_RADIUS), center.add(OreDetector.ORE_SCAN_RADIUS, OreDetector.ORE_SCAN_RADIUS, OreDetector.ORE_SCAN_RADIUS))) {
            String blockId = Registries.BLOCK.getId(world.getBlockState(pos).getBlock()).getPath();
            nearbyBlocks.put(pos.toImmutable(), blockId);
            if (OreDetector.VALUABLE_ORES.contains(blockId) && !firstPositions.containsKey(blockId)) {
                firstPositions.put(blockId, pos.toImmutable());
            }
        }
        for (Map.Entry<String, Integer> entry : this.oreDetector.countValuableOres(nearbyBlocks).entrySet()) {
            BlockPos pos = firstPositions.getOrDefault(entry.getKey(), center);
            registerDiscovery(companion, DiscoveryCategory.ORE, entry.getKey(), pos, tick, ORE_INTEREST_DEFAULT, rarityFor(DiscoveryCategory.ORE, entry.getKey()), 0.2D);
        }
    }

    private void scanRareMobs(CompanionEntity companion, ServerWorld world, long tick) {
        double radius = Math.max(RareMobDetector.RARE_MOB_SCAN_RADIUS, scanRadius(companion));
        for (Entity entity : world.getOtherEntities(companion, new Box(companion.getBlockPos()).expand(radius), Entity::isAlive)) {
            String entityId = Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
            double distance = Math.sqrt(companion.squaredDistanceTo(entity));
            if (this.rareMobDetector.detect(entityId, distance, entity.getBlockPos(), tick).isPresent()) {
                registerDiscovery(companion, DiscoveryCategory.MOB, entityId, entity.getBlockPos(), tick, MOB_INTEREST_DEFAULT, rarityFor(DiscoveryCategory.MOB, entityId), dangerForMob(entityId));
            }
        }
    }

    private void scanAnomalies(CompanionEntity companion, long tick) {
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        if (snapshot.nearbyHostileCount() >= MOB_CLUSTER_THRESHOLD) {
            registerDiscovery(companion, DiscoveryCategory.ANOMALY, "mob_cluster", companion.getBlockPos(), tick, ANOMALY_INTEREST_DEFAULT, 0.7D, 0.9D);
        }
        if (snapshot.nearbyHazardBlocks() >= 10) {
            registerDiscovery(companion, DiscoveryCategory.ANOMALY, "hazard_cluster", companion.getBlockPos(), tick, ANOMALY_INTEREST_DEFAULT - 0.1D, 0.6D, 0.95D);
        }
    }

    private Optional<String> registerDiscovery(
        CompanionEntity companion,
        DiscoveryCategory category,
        String target,
        BlockPos pos,
        long tick,
        double interest,
        double rarity,
        double danger
    ) {
        DiscoveryCategory safeCategory = category == null ? DiscoveryCategory.ANOMALY : category;
        String safeTarget = sanitize(target);
        if (safeTarget.isBlank() || pos == null) {
            return Optional.empty();
        }
        double adjustedInterest = applyPersonalityInterest(companion, safeCategory, interest);
        DiscoveryRecord recentDuplicate = findDuplicate(safeCategory, safeTarget, pos);
        if (recentDuplicate != null) {
            int revisitCount = recentDuplicate.revisits() + 1;
            double revisitedInterest = revisitCount >= MAX_REVISITS_BEFORE_ZERO
                ? 0.0D
                : Math.max(0.0D, recentDuplicate.interest() - (REVISIT_INTEREST_DECAY * revisitCount));
            replaceDuplicate(recentDuplicate, new DiscoveryRecord(safeCategory, safeTarget, pos, tick, revisitedInterest, rarity, danger, revisitCount));
            this.curiosityScores.put(safeTarget, Math.max(0.0D, this.curiosityScores.getOrDefault(safeTarget, 0.0D) - REVISIT_INTEREST_DECAY));
            return Optional.empty();
        }
        boolean firstTarget = this.discoveredTargets.get(safeCategory).add(safeTarget);
        if (!firstTarget) {
            return Optional.empty();
        }
        this.totalDiscoveries++;
        this.lastDiscoveryTick = tick;
        this.explorationWindowDiscoveries++;
        this.curiosityLevel = computeCuriosityLevel();
        double recordedCuriosity = recordObservation(safeTarget, true);
        DiscoveryRecord record = new DiscoveryRecord(safeCategory, safeTarget, pos, tick, adjustedInterest, rarity, danger, 0);
        this.discoveryRecords.addFirst(record);
        while (this.discoveryRecords.size() > MAX_DISCOVERY_RECORDS) {
            this.discoveryRecords.removeLast();
        }
        this.mapMarkers.put(safeCategory.name().toLowerCase(Locale.ROOT) + ":" + safeTarget, pos.toImmutable());
        trimMarkers();
        this.pendingExploreTarget = targetSuggestion(safeCategory, safeTarget);
        String report = buildReport(
            record,
            companion == null ? 0.0D : distance(companion.getBlockPos(), pos),
            companion == null ? directionFromOrigin(pos) : directionFrom(companion.getBlockPos(), pos),
            companion == null ? 0.0D : trustModifier(companion.getRelationshipState().trust())
        );
        this.lastReportCode = report;
        if (companion != null) {
            companion.getBehaviorSettings().setLastDialogueContextSummary(buildContextBundle(companion, record, tick, report, recordedCuriosity));
            companion.getBehaviorSettings().setLastWorkCycleSummary("discovery:" + safeCategory.name().toLowerCase(Locale.ROOT) + ":" + safeTarget);
            int importance = Math.max(2, Math.min(10, (int) Math.round((adjustedInterest + rarity + danger + recordedCuriosity) * 2.0D)));
            companion.getMemorySystem().record(MemoryEventType.OBSERVATION, report, importance, tick, pos);
            companion.getMemorySystem().rememberPointOfInterest(poiKind(safeCategory), safeTarget, pos, tick);
            if (adjustedInterest + rarity >= 1.5D) {
                companion.getEmotionController().requestTransition(EmotionState.EXCITED, "curiosity." + safeTarget, tick);
            }
            companion.getLongTermGoalManager().registerDiscoveryGoal(safeTarget, tick);
        }
        this.eventBus.publish(
            EVENT_KEY_PREFIX + safeCategory.name().toLowerCase(Locale.ROOT),
            new TaskEventBus.TaskEvent(safeTarget, safeCategory.name().toLowerCase(Locale.ROOT), tick)
        );
        return Optional.of(report);
    }

    private void decayIfNeeded(CompanionEntity companion, long tick) {
        if (tick - this.lastDecayTick < CURIOSITY_DECAY_INTERVAL) {
            return;
        }
        if (tick - this.lastDiscoveryTick < CURIOSITY_DECAY_INTERVAL) {
            return;
        }
        this.lastDecayTick = tick;
        double decayAmount = companion != null && companion.getPersonalityType() == PersonalityType.CURIOUS
            ? DECAY_AMOUNT * 0.5D
            : DECAY_AMOUNT;
        this.curiosityLevel = Math.max(MIN_CURIOSITY, this.curiosityLevel - decayAmount);
        List<String> keys = new ArrayList<>(this.curiosityScores.keySet());
        for (String key : keys) {
            this.curiosityScores.put(key, Math.max(0.0D, this.curiosityScores.getOrDefault(key, 0.0D) - CURIOSITY_DECAY));
        }
        if (companion != null) {
            companion.getBehaviorSettings().setLastDialogueContextSummary(
                joinContext(
                    "discovery:curiosity:level=" + curiosityLevel(),
                    leastExploredDirectionCode(),
                    explorationEfficiencyCode()
                )
            );
        }
    }

    private void publishSummaryContext(CompanionEntity companion, long tick) {
        if (companion == null || this.lastReportCode.isBlank()) {
            return;
        }
        if (tick - this.lastSuggestionTick < SUGGEST_INTERVAL) {
            return;
        }
        this.lastSuggestionTick = tick;
        String summary = summaryCode(tick);
        companion.getMemorySystem().record(MemoryEventType.EVALUATION, summary, 2, tick, companion.getBlockPos());
        if (tick - this.lastDiscoveryTick >= SUGGEST_INTERVAL / 2L) {
            companion.getBehaviorSettings().setLastDialogueContextSummary(
                joinContext(summary, leastExploredDirectionCode(), explorationEfficiencyCode(), suggestedExplorationCode(), learningExploreCode())
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        }
    }

    private DiscoveryRecord findDuplicate(DiscoveryCategory category, String target, BlockPos pos) {
        for (DiscoveryRecord record : this.discoveryRecords) {
            if (record.category() == category
                && record.target().equals(target)
                && record.pos().isWithinDistance(pos, DUPLICATE_RANGE)) {
                return record;
            }
        }
        return null;
    }

    private void replaceDuplicate(DiscoveryRecord original, DiscoveryRecord replacement) {
        ArrayDeque<DiscoveryRecord> updated = new ArrayDeque<>();
        for (DiscoveryRecord record : this.discoveryRecords) {
            updated.addLast(record.equals(original) ? replacement : record);
        }
        this.discoveryRecords.clear();
        this.discoveryRecords.addAll(updated);
    }

    private double computeCuriosityLevel() {
        double scaledLevel = INITIAL_CURIOSITY + (this.totalDiscoveries / (double) DISCOVERIES_PER_LEVEL) / LEVEL_SCALING;
        return Math.max(MIN_CURIOSITY, Math.min(MAX_CURIOSITY_LEVEL, scaledLevel + catalogMilestoneBonus()));
    }

    private double scanRadius(CompanionEntity companion) {
        double personalityBonus = companion.getPersonalityType() == PersonalityType.CURIOUS ? 6.0D : 0.0D;
        return Math.max(BASE_SCAN_RADIUS, Math.min(MAX_SCAN_RADIUS, BASE_SCAN_RADIUS + curiosityLevel() * RADIUS_PER_LEVEL + personalityBonus));
    }

    private void rememberDirectionVisit(BlockPos pos) {
        String direction = directionFromOrigin(pos);
        this.directionVisits.put(direction, this.directionVisits.getOrDefault(direction, 0) + 1);
    }

    private Optional<String> leastExploredDirection() {
        return this.directionVisits.entrySet().stream()
            .min(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey);
    }

    String chooseLearningExploreTarget(LearningEngine engine, String fallback) {
        if (engine == null) {
            return fallback == null ? "" : fallback;
        }
        String currentFallback = fallback == null ? "" : sanitize(fallback);
        String bestDirection = List.of("north", "south", "east", "west").stream()
            .max(java.util.Comparator.comparingDouble(direction -> learningDirectionScore(engine, direction)))
            .orElse("");
        if (bestDirection.isBlank()) {
            return currentFallback;
        }
        double bestScore = learningDirectionScore(engine, bestDirection);
        if (currentFallback.isBlank()) {
            return bestScore > 0.0D ? bestDirection : "";
        }
        double fallbackScore = learningDirectionScore(engine, currentFallback);
        return bestScore >= fallbackScore + EXPERIENCE_CURIOSITY_WEIGHT ? bestDirection : currentFallback;
    }

    private void trimMarkers() {
        while (this.mapMarkers.size() > MAP_MAX_MARKERS) {
            String firstKey = this.mapMarkers.keySet().iterator().next();
            this.mapMarkers.remove(firstKey);
        }
    }

    private static double distance(BlockPos from, BlockPos to) {
        return from == null || to == null ? 0.0D : Math.sqrt(from.getSquaredDistance(to));
    }

    private static String directionFrom(BlockPos origin, BlockPos target) {
        if (origin == null || target == null) {
            return "here";
        }
        int dx = target.getX() - origin.getX();
        int dz = target.getZ() - origin.getZ();
        if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) {
            return "here";
        }
        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx >= 0 ? "east" : "west";
        }
        return dz >= 0 ? "south" : "north";
    }

    private static String directionFromOrigin(BlockPos pos) {
        return directionFrom(BlockPos.ORIGIN, pos);
    }

    private String buildReport(DiscoveryRecord record, double distance, String direction, double enthusiasmBonus) {
        return REPORT_KEY_PREFIX
            + ":category=" + record.category().name().toLowerCase(Locale.ROOT)
            + ":target=" + record.target()
            + ":distance=" + String.format(Locale.ROOT, "%.1f", Math.max(0.0D, distance))
            + ":direction=" + sanitize(direction)
            + ":danger=" + String.format(Locale.ROOT, "%.2f", record.danger())
            + ":interest=" + String.format(Locale.ROOT, "%.2f", Math.min(1.0D, record.interest() + enthusiasmBonus))
            + ":rarity=" + String.format(Locale.ROOT, "%.2f", record.rarity())
            + ":pos=" + record.pos().getX() + "," + record.pos().getY() + "," + record.pos().getZ();
    }

    private void applyPersonalityBias(CompanionEntity companion) {
        if (companion == null || companion.getPersonalityType() != PersonalityType.CURIOUS) {
            return;
        }
        if (this.totalDiscoveries == 0) {
            this.curiosityLevel = Math.max(this.curiosityLevel, INITIAL_CURIOSITY + 3.0D);
        }
    }

    private double applyPersonalityInterest(CompanionEntity companion, DiscoveryCategory category, double interest) {
        if (companion == null) {
            return clamp01(interest);
        }
        if (companion.getPersonalityType() == PersonalityType.BRAVE
            && (category == DiscoveryCategory.MOB || category == DiscoveryCategory.ANOMALY)) {
            return clamp01(interest + 0.3D);
        }
        if (companion.getPersonalityType() == PersonalityType.CURIOUS) {
            return clamp01(interest + 0.1D);
        }
        return clamp01(interest);
    }

    private void trackExplorationMovement(BlockPos currentPos) {
        if (currentPos == null) {
            return;
        }
        if (this.lastExplorationPos == null) {
            this.lastExplorationPos = currentPos.toImmutable();
            return;
        }
        this.explorationWindowBlocks += distance(this.lastExplorationPos, currentPos);
        this.lastExplorationPos = currentPos.toImmutable();
        if (this.explorationWindowBlocks > EFFICIENCY_WINDOW_BLOCKS * 2.0D) {
            this.explorationWindowBlocks = EFFICIENCY_WINDOW_BLOCKS;
            this.explorationWindowDiscoveries = Math.max(1, this.explorationWindowDiscoveries / 2);
        }
    }

    private String buildContextBundle(CompanionEntity companion, DiscoveryRecord record, long tick, String report, double recordedCuriosity) {
        return joinContext(
            report,
            shareStatusCode(companion, record),
            followupActionCode(record),
            dangerWarningCode(companion, record),
            avoidanceCode(companion, record),
            catalogStatusCode(record.category()),
            catalogMilestoneCode(companion, tick),
            explorationEfficiencyCode(),
            summaryCode(tick),
            leastExploredDirectionCode(),
            suggestedExplorationCode(),
            learningExploreCode(),
            recordedCuriosity >= 0.5D ? "discovery:curiosity:level=" + curiosityLevel() : ""
        );
    }

    private String shareStatusCode(CompanionEntity companion, DiscoveryRecord record) {
        if (companion == null || record == null) {
            return "";
        }
        double trustRatio = companion.getRelationshipState().trust() / 100.0D;
        if (trustRatio < SHARE_MIN_TRUST) {
            return "";
        }
        double enthusiasm = Math.min(
            1.0D,
            record.interest() + record.rarity() + (trustRatio >= 0.6D ? HIGH_TRUST_ENTHUSIASM_BONUS : 0.0D)
        );
        return "discovery:share:category=" + record.category().name().toLowerCase(Locale.ROOT)
            + ":target=" + record.target()
            + ":enthusiasm=" + String.format(Locale.ROOT, "%.2f", enthusiasm);
    }

    private String followupActionCode(DiscoveryRecord record) {
        if (record == null) {
            return "";
        }
        String action = switch (record.category()) {
            case ORE -> "mine";
            case STRUCTURE -> record.target().contains("village") ? "trade" : "explore";
            case BIOME -> "survey";
            case MOB -> record.danger() >= 0.75D ? "observe" : "approach";
            case ANOMALY -> record.danger() >= 0.8D ? "avoid" : "inspect";
        };
        int steps = switch (record.category()) {
            case ORE, STRUCTURE -> Math.min(ACTION_CHAIN_MAX_LENGTH, 2 + (record.rarity() >= 0.9D ? 1 : 0));
            case ANOMALY -> Math.min(ACTION_CHAIN_MAX_LENGTH, 2);
            case BIOME, MOB -> 1;
        };
        return "discovery:followup:" + action + ":target=" + record.target() + ":steps=" + steps;
    }

    private String dangerWarningCode(CompanionEntity companion, DiscoveryRecord record) {
        if (record == null || companion == null) {
            return "";
        }
        double currentDistance = distance(companion.getBlockPos(), record.pos());
        if (record.danger() < 0.65D || currentDistance > DANGER_WARNING_DISTANCE) {
            return "";
        }
        boolean equipmentReady = companion.getMainHandStack() != null && !companion.getMainHandStack().isEmpty();
        String subject = record.category() == DiscoveryCategory.STRUCTURE ? "structure" : "target";
        return "discovery:danger:" + subject + "=" + record.target()
            + ":risk=" + String.format(Locale.ROOT, "%.2f", record.danger())
            + ":ready=" + equipmentReady;
    }

    private String avoidanceCode(CompanionEntity companion, DiscoveryRecord record) {
        if (record == null || companion == null || record.danger() < 0.85D) {
            return "";
        }
        String direction = directionFrom(record.pos(), companion.getBlockPos());
        double safeDistance = Math.max(DANGER_AVOIDANCE_RADIUS, distance(companion.getBlockPos(), record.pos()));
        return "discovery:avoid:target=" + record.target()
            + ":direction=" + direction
            + ":distance=" + String.format(Locale.ROOT, "%.1f", safeDistance);
    }

    private String catalogMilestoneCode(CompanionEntity companion, long tick) {
        double coverage = catalogCoverage();
        if (coverage >= 1.0D && this.catalogMilestones.add("full")) {
            this.curiosityLevel = Math.min(MAX_CURIOSITY_LEVEL, this.curiosityLevel + FULL_COMPLETE_BONUS);
            return "discovery:catalog:milestone=full";
        }
        if (coverage >= 0.75D && this.catalogMilestones.add("three_quarter")) {
            this.curiosityLevel = Math.min(MAX_CURIOSITY_LEVEL, this.curiosityLevel + THREE_QUARTER_BONUS);
            if (companion != null) {
                companion.getEmotionController().requestTransition(EmotionState.HAPPY, "curiosity.catalog.75", tick);
            }
            return "discovery:catalog:milestone=three_quarter";
        }
        if (coverage >= 0.5D && this.catalogMilestones.add("half")) {
            this.curiosityLevel = Math.min(MAX_CURIOSITY_LEVEL, this.curiosityLevel + HALF_COMPLETE_BONUS);
            return "discovery:catalog:milestone=half";
        }
        return "";
    }

    private String summaryCode(long tick) {
        long window = SUMMARY_INTERVAL_DAYS * 24000L;
        int biomeCount = 0;
        int structureCount = 0;
        int mobCount = 0;
        int oreCount = 0;
        int anomalyCount = 0;
        DiscoveryRecord biggest = null;
        for (DiscoveryRecord record : this.discoveryRecords) {
            if (tick - record.gameTick() > window) {
                continue;
            }
            switch (record.category()) {
                case BIOME -> biomeCount++;
                case STRUCTURE -> structureCount++;
                case MOB -> mobCount++;
                case ORE -> oreCount++;
                case ANOMALY -> anomalyCount++;
            }
            if (biggest == null || record.rarity() + record.interest() > biggest.rarity() + biggest.interest()) {
                biggest = record;
            }
        }
        return "discovery:summary:recent=" + Math.min(RECENT_DISCOVERY_LIMIT, this.discoveryRecords.size())
            + ":level=" + curiosityLevel()
            + ":coverage=" + String.format(Locale.ROOT, "%.2f", catalogCoverage())
            + ":biome=" + biomeCount
            + ":structure=" + structureCount
            + ":mob=" + mobCount
            + ":ore=" + oreCount
            + ":anomaly=" + anomalyCount
            + ":largest=" + (biggest == null ? "none" : biggest.target());
    }

    private String suggestedExplorationCode() {
        List<String> suggestions = new ArrayList<>();
        suggestedExplorationTarget().ifPresent(suggestions::add);
        if (this.lastLearningTarget != null && !this.lastLearningTarget.isBlank() && !suggestions.contains(this.lastLearningTarget)) {
            suggestions.add(this.lastLearningTarget);
        }
        leastExploredDirection().filter(direction -> !suggestions.contains(direction)).ifPresent(suggestions::add);
        if (catalogCoverage() < 0.4D && this.discoveredTargets.get(DiscoveryCategory.BIOME).isEmpty()) {
            suggestions.add("biome");
        }
        if (this.discoveredTargets.get(DiscoveryCategory.STRUCTURE).size() < 2) {
            suggestions.add("structure");
        }
        if (suggestions.isEmpty()) {
            return "";
        }
        return "discovery:unexplored:direction=" + String.join(",", suggestions.stream().limit(SUGGEST_MAX).toList());
    }

    private String explorationEfficiencyCode() {
        double efficiency = explorationEfficiency();
        return "discovery:efficiency:rate="
            + String.format(Locale.ROOT, "%.4f", efficiency)
            + ":target="
            + sanitize(this.pendingExploreTarget.isBlank() ? leastExploredDirection().orElse("none") : this.pendingExploreTarget);
    }

    private String learningExploreCode() {
        return this.lastLearningTarget == null || this.lastLearningTarget.isBlank()
            ? ""
            : "discovery:learning:direction=" + sanitize(this.lastLearningTarget);
    }

    private void refreshLearningExploreTarget(CompanionEntity companion) {
        if (companion == null) {
            return;
        }
        LearningEngine engine = companion.getLearningSystemManager().engine();
        String learned = chooseLearningExploreTarget(engine, this.pendingExploreTarget);
        this.lastLearningTarget = learned;
        if (!learned.isBlank()) {
            this.pendingExploreTarget = learned;
        }
    }

    private double learningDirectionScore(LearningEngine engine, String direction) {
        if (engine == null) {
            return 0.0D;
        }
        String actionId = "explore_" + sanitize(direction);
        double explorationBias = engine.explorationDirectionBias(direction);
        double routineBias = engine.routineActionBias(actionId, 6000L);
        double nightPenalty = Math.max(0.0D, -engine.nightActionBias(actionId)) * 0.3D;
        return explorationBias + routineBias - nightPenalty - (directionDanger(direction) * EXPERIENCE_CURIOSITY_WEIGHT);
    }

    private double directionDanger(String direction) {
        String normalized = sanitize(direction);
        double maxDanger = 0.0D;
        for (DiscoveryRecord record : this.discoveryRecords) {
            if (normalized.equals(directionFromOrigin(record.pos()))) {
                maxDanger = Math.max(maxDanger, record.danger());
            }
        }
        return maxDanger;
    }

    private double explorationEfficiency() {
        double blocks = Math.max(1.0D, this.explorationWindowBlocks);
        return Math.max(MIN_EFFICIENCY, this.explorationWindowDiscoveries / blocks);
    }

    private int recommendedOreY() {
        int totalY = 0;
        int count = 0;
        for (DiscoveryRecord record : this.discoveryRecords) {
            if (record.category() != DiscoveryCategory.ORE) {
                continue;
            }
            totalY += record.pos().getY();
            count++;
        }
        return count == 0 ? 12 : (int) Math.round(totalY / (double) count);
    }

    private double hostileMobRatio() {
        int hostile = 0;
        int total = 0;
        for (String mob : this.discoveredTargets.get(DiscoveryCategory.MOB)) {
            total++;
            if (dangerForMob(mob) >= 0.7D) {
                hostile++;
            }
        }
        if (total == 0) {
            return 0.0D;
        }
        return hostile / (double) total;
    }

    private double catalogMilestoneBonus() {
        if (this.catalogMilestones.contains("full")) {
            return FULL_COMPLETE_BONUS;
        }
        if (this.catalogMilestones.contains("three_quarter")) {
            return THREE_QUARTER_BONUS;
        }
        if (this.catalogMilestones.contains("half")) {
            return HALF_COMPLETE_BONUS;
        }
        return 0.0D;
    }

    private void debugTick(CompanionEntity companion, long tick) {
        if (tick - this.lastDebugTick < DEBUG_LOG_INTERVAL) {
            return;
        }
        this.lastDebugTick = tick;
        AiCompanionMod.LOGGER.debug(
            "Curiosity tick entity={} level={} total={} pending={} coverage={} efficiency={}",
            companion == null ? "none" : companion.getUuidAsString(),
            curiosityLevel(),
            this.totalDiscoveries,
            this.pendingExploreTarget,
            String.format(Locale.ROOT, "%.2f", catalogCoverage()),
            String.format(Locale.ROOT, "%.4f", explorationEfficiency())
        );
    }

    private static String joinContext(String... parts) {
        List<String> filtered = new ArrayList<>();
        for (String part : parts) {
            if (part != null && !part.isBlank()) {
                filtered.add(part);
            }
        }
        return String.join(CONTEXT_SEPARATOR, filtered);
    }

    private static double trustModifier(int trust) {
        return trust >= 30 ? 0.2D : 0.0D;
    }

    private static double rarityFor(DiscoveryCategory category, String target) {
        String normalized = sanitize(target);
        if (normalized.contains("diamond")) {
            return RARITY_DIAMOND;
        }
        if (normalized.contains("emerald")) {
            return RARITY_EMERALD;
        }
        if (normalized.contains("stronghold")) {
            return RARITY_STRONGHOLD;
        }
        if (normalized.contains("village")) {
            return RARITY_VILLAGE;
        }
        return switch (category) {
            case ORE -> 0.8D;
            case STRUCTURE -> 0.75D;
            case MOB -> 0.7D;
            case BIOME -> 0.6D;
            case ANOMALY -> 0.85D;
        };
    }

    private static double structureInterest(String target) {
        String normalized = sanitize(target);
        if (normalized.contains("stronghold") || normalized.contains("temple")) {
            return 0.95D;
        }
        if (normalized.contains("village")) {
            return 0.9D;
        }
        if (normalized.contains("fortress") || normalized.contains("monument")) {
            return 0.85D;
        }
        return STRUCTURE_INTEREST_DEFAULT;
    }

    private static double structureDanger(String target) {
        String normalized = sanitize(target);
        if (normalized.contains("outpost") || normalized.contains("fortress")) {
            return 0.8D;
        }
        if (normalized.contains("temple") || normalized.contains("monument")) {
            return 0.7D;
        }
        return 0.3D;
    }

    private static double dangerForMob(String entityId) {
        String normalized = sanitize(entityId);
        if (normalized.contains("warden") || normalized.contains("ravager")) {
            return 1.0D;
        }
        if (normalized.contains("evoker") || normalized.contains("enderman")) {
            return 0.8D;
        }
        return 0.6D;
    }

    private static String targetSuggestion(DiscoveryCategory category, String target) {
        return switch (category) {
            case STRUCTURE -> target;
            case ORE -> target.contains("diamond") || target.contains("emerald") ? "cave" : "mine";
            case BIOME -> target;
            case MOB, ANOMALY -> "";
        };
    }

    private static String poiKind(DiscoveryCategory category) {
        return switch (category) {
            case BIOME -> "biome";
            case STRUCTURE -> "structure";
            case MOB -> "rare_mob";
            case ORE -> "ore";
            case ANOMALY -> "anomaly";
        };
    }

    private static DiscoveryCategory parseCategory(String value) {
        if (value == null || value.isBlank()) {
            return DiscoveryCategory.ANOMALY;
        }
        try {
            return DiscoveryCategory.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return DiscoveryCategory.ANOMALY;
        }
    }

    private static String sanitize(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    private static double clamp01(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }
}
