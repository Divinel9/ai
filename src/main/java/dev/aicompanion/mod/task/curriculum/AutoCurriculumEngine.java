package dev.aicompanion.mod.task.curriculum;

import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.longterm.LongTermGoalManager;
import dev.aicompanion.mod.task.skill.SkillLibrary;
import dev.aicompanion.mod.task.skill.SkillRecord;
import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

public final class AutoCurriculumEngine {
    public static final int DIFFICULTY_MIN = 1;
    public static final int DIFFICULTY_MAX = 10;
    public static final double URGENCY_WEIGHT = 2.0D;
    public static final double PREFERENCE_WEIGHT = 1.5D;
    public static final int MAX_HISTORY_SIZE = 500;
    public static final int CONSECUTIVE_FAIL_THRESHOLD = 3;
    public static final double DEFAULT_PREFERENCE = 1.0D;
    public static final double BEHAVIOR_WEIGHT_INCREMENT = 0.1D;
    public static final int MAX_CHAIN_DEPTH = 5;
    public static final int GOALS_PER_DAY = 5;
    public static final int MILESTONE_SKILL_COUNT = 10;
    public static final int MILESTONE_STREAK = 5;
    public static final int MAX_SAME_CATEGORY_CONSECUTIVE = 3;
    public static final double FAST_LEARN_THRESHOLD = 0.8D;
    public static final double SLOW_LEARN_THRESHOLD = 0.4D;
    public static final long GOAL_EXPIRY_TICKS = 120000L;
    public static final long TICK_INTERVAL = 60L;
    private static final int GOAL_HISTORY_WINDOW = 10;
    private static final int MIN_DAILY_GOALS = 3;
    private static final int NETHER_DIFFICULTY_FLOOR = 7;
    private static final int END_DIFFICULTY_FLOOR = 9;
    private static final int EARLY_SKILL_THRESHOLD = 5;
    private static final int RECENT_USAGE_WINDOW = 8;

    public enum CurriculumEvent {
        GOAL_GENERATED,
        GOAL_STARTED,
        GOAL_COMPLETED,
        GOAL_FAILED,
        MILESTONE_REACHED,
        DIFFICULTY_CHANGED
    }

    public enum PlayerAction {
        MINING,
        BUILDING,
        COMBAT,
        FARMING,
        TRADING,
        EXPLORATION,
        SURVIVAL,
        CRAFTING
    }

    public record SkillInventoryReport(
        int totalSkills,
        Map<SkillRegistry.SkillCategory, Integer> categoryCounts,
        Map<SkillRegistry.SkillCategory, Double> categorySuccessRates,
        Map<SkillRegistry.SkillCategory, Integer> recentUsage
    ) {
    }

    public record WorldStateReport(
        String biomeKey,
        String dimensionKey,
        boolean isNight,
        String weather,
        int hostileCount,
        int hazardCount,
        int cropCount,
        int containerCount,
        List<String> nearbyEntities,
        List<String> nearbyBlocks,
        int resourceScore,
        int dangerScore
    ) {
    }

    public record CurriculumProgressReport(
        int totalLearnedSkills,
        Map<SkillRegistry.SkillCategory, Double> categoryProgress,
        int currentDifficulty,
        double recentSuccessRate,
        double dailyCompletionRate
    ) {
    }

    public record CurriculumEventRecord(CurriculumEvent event, String code, long tick) {
    }

    private final Map<SkillRegistry.SkillCategory, Double> playerPreferences = new EnumMap<>(SkillRegistry.SkillCategory.class);
    private final List<CurriculumHistoryEntry> history = new ArrayList<>();
    private final List<CurriculumGoal> plannedGoals = new ArrayList<>();
    private final List<CurriculumEventRecord> events = new ArrayList<>();
    private final List<Consumer<CurriculumEventRecord>> listeners = new ArrayList<>();
    private final Deque<String> recentMilestones = new ArrayDeque<>();
    private final CurriculumNbtSerializer serializer = new CurriculumNbtSerializer();
    private CurriculumGoal currentGoal;
    private long currentGoalStartedAt;
    private long lastTick = Long.MIN_VALUE;
    private String lastEnvironmentSignature = "";
    private int difficultyBias;
    private String lastProgressCode = "curriculum:progress:none";
    private String lastMilestoneCode = "";
    private String lastDifficultyCode = "curriculum:difficulty:5";
    private SkillInventoryReport lastSkillInventoryReport = emptySkillInventoryReport();
    private WorldStateReport lastWorldStateReport = emptyWorldStateReport();

    public AutoCurriculumEngine() {
        resetPreferences();
    }

    public SkillInventoryReport analyzeSkillInventory(SkillRegistry registry) {
        Map<SkillRegistry.SkillCategory, Integer> counts = new EnumMap<>(SkillRegistry.SkillCategory.class);
        Map<SkillRegistry.SkillCategory, Double> success = new EnumMap<>(SkillRegistry.SkillCategory.class);
        Map<SkillRegistry.SkillCategory, Integer> recentUsage = new EnumMap<>(SkillRegistry.SkillCategory.class);
        resetCategoryIntMap(counts, 0);
        resetCategoryDoubleMap(success, 0.0D);
        resetCategoryIntMap(recentUsage, 0);
        if (registry == null) {
            this.lastSkillInventoryReport = new SkillInventoryReport(0, counts, success, recentUsage);
            return this.lastSkillInventoryReport;
        }
        List<SkillRecord> allSkills = registry.allSkills();
        for (SkillRecord skill : allSkills) {
            counts.merge(skill.category(), 1, Integer::sum);
            success.merge(skill.category(), skill.successRate(), Double::sum);
        }
        counts.forEach((category, count) -> {
            if (count > 0) {
                success.put(category, success.getOrDefault(category, 0.0D) / count);
            }
        });
        for (SkillRecord skill : registry.getRecentlyUsed(RECENT_USAGE_WINDOW)) {
            recentUsage.merge(skill.category(), 1, Integer::sum);
        }
        this.lastSkillInventoryReport = new SkillInventoryReport(allSkills.size(), counts, success, recentUsage);
        return this.lastSkillInventoryReport;
    }

    public WorldStateReport analyzeWorldState(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            this.lastWorldStateReport = emptyWorldStateReport();
            return this.lastWorldStateReport;
        }
        World world = companion.getWorld();
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        RegistryEntry<Biome> biomeEntry = world.getBiome(companion.getBlockPos());
        String biomeKey = biomeEntry.getKey().map(RegistryKey::getValue).map(value -> value.getPath()).orElse("plains");
        String dimensionKey = world.getRegistryKey().getValue().getPath();
        List<String> nearbyEntities = snapshot == null ? List.of() : List.copyOf(snapshot.nearbyEntities());
        List<String> nearbyBlocks = snapshot == null ? List.of() : List.copyOf(snapshot.nearbyInteractableBlocks());
        int resourceScore = (snapshot == null ? 0 : snapshot.nearbyCropBlocks() + snapshot.nearbyContainerBlocks() + snapshot.nearbyDroppedItemCount());
        int dangerScore = snapshot == null ? 0 : snapshot.dangerLevel() + snapshot.nearbyHostileCount();
        this.lastWorldStateReport = new WorldStateReport(
            biomeKey,
            dimensionKey,
            snapshot != null && snapshot.isNight(),
            snapshot == null ? "clear" : snapshot.weather(),
            snapshot == null ? 0 : snapshot.nearbyHostileCount(),
            snapshot == null ? 0 : snapshot.nearbyHazardBlocks(),
            snapshot == null ? 0 : snapshot.nearbyCropBlocks(),
            snapshot == null ? 0 : snapshot.nearbyContainerBlocks(),
            nearbyEntities,
            nearbyBlocks,
            resourceScore,
            dangerScore
        );
        return this.lastWorldStateReport;
    }

    public List<CurriculumGoal> getBiomeGoals(Biome biome) {
        String id = biome == null ? "plains" : biome.toString().toLowerCase(Locale.ROOT);
        if (id.contains("desert")) {
            return List.of(
                goal("curriculum.resource.sand", SkillRegistry.SkillCategory.BUILDING, 3, List.of("gather_sand"), List.of("glass_build")),
                goal("curriculum.explore.temple", SkillRegistry.SkillCategory.MOVEMENT, 5, List.of("move_safe"), List.of("desert_navigation"))
            );
        }
        if (id.contains("forest") || id.contains("taiga")) {
            return List.of(
                goal("curriculum.early.wood", SkillRegistry.SkillCategory.MINING, 2, List.of("gather_wood"), List.of("tool_basics")),
                goal("curriculum.survival.shelter", SkillRegistry.SkillCategory.UTILITY, 3, List.of("build_shelter"), List.of("night_survival"))
            );
        }
        if (id.contains("cave") || id.contains("deep")) {
            return List.of(
                goal("curriculum.mine.ore", SkillRegistry.SkillCategory.MINING, 4, List.of("mine_iron"), List.of("ore_pathing")),
                goal("curriculum.safety.lava", SkillRegistry.SkillCategory.UTILITY, 5, List.of("move_safe"), List.of("hazard_avoid"))
            );
        }
        return List.of(
            goal("curriculum.explore.biome", SkillRegistry.SkillCategory.MOVEMENT, 3, List.of("move_safe"), List.of("map_area")),
            goal("curriculum.resource.food", SkillRegistry.SkillCategory.FARMING, 2, List.of("gather_food"), List.of("food_buffer"))
        );
    }

    public CurriculumGoal generateResourceGoal(WorldStateReport report) {
        WorldStateReport safeReport = report == null ? emptyWorldStateReport() : report;
        if (safeReport.cropCount() > 0) {
            return goal("curriculum.resource.crop", SkillRegistry.SkillCategory.FARMING, 3, List.of("harvest_crop"), List.of("farm_cycle"));
        }
        if (safeReport.containerCount() > 0) {
            return goal("curriculum.resource.sort", SkillRegistry.SkillCategory.UTILITY, 4, List.of("inventory_sort"), List.of("storage_route"));
        }
        if (safeReport.resourceScore() > 2) {
            return goal("curriculum.resource.collect", SkillRegistry.SkillCategory.MINING, 4, List.of("gather_basic"), List.of("resource_routing"));
        }
        return goal("curriculum.resource.search", SkillRegistry.SkillCategory.MOVEMENT, 3, List.of("move_safe"), List.of("resource_search"));
    }

    public CurriculumGoal generateSafetyGoal(WorldStateReport report) {
        WorldStateReport safeReport = report == null ? emptyWorldStateReport() : report;
        if (safeReport.hostileCount() >= 3) {
            return goal("curriculum.safety.retreat", SkillRegistry.SkillCategory.UTILITY, 7, List.of("retreat_safe"), List.of("threat_escape"));
        }
        if (safeReport.hazardCount() > 0) {
            return goal("curriculum.safety.hazard", SkillRegistry.SkillCategory.UTILITY, 5, List.of("hazard_scan"), List.of("hazard_pathing"));
        }
        if (safeReport.isNight()) {
            return goal("curriculum.safety.night", SkillRegistry.SkillCategory.UTILITY, 4, List.of("build_shelter"), List.of("night_route"));
        }
        return goal("curriculum.safety.patrol", SkillRegistry.SkillCategory.COMBAT, 4, List.of("combat_basic"), List.of("threat_watch"));
    }

    public CurriculumGoal adjustDifficulty(CurriculumGoal goal, SkillInventoryReport report) {
        if (goal == null) {
            return null;
        }
        SkillInventoryReport safeReport = report == null ? emptySkillInventoryReport() : report;
        double success = safeReport.categorySuccessRates().getOrDefault(goal.category(), 0.5D);
        int adjustedDifficulty = goal.difficulty();
        if (success >= 0.75D) {
            adjustedDifficulty += 1 + Math.max(0, this.difficultyBias);
        } else if (success <= 0.35D) {
            adjustedDifficulty -= 1;
        }
        return new CurriculumGoal(goal.description(), goal.category(), clampDifficulty(adjustedDifficulty), goal.requiredSkills(), goal.rewardSkills(), goal.status());
    }

    public List<CurriculumGoal> prioritizeGoals(List<CurriculumGoal> goals) {
        List<CurriculumGoal> safeGoals = goals == null ? List.of() : goals;
        return safeGoals.stream()
            .sorted(Comparator.comparingDouble(this::priorityScore).reversed().thenComparing(CurriculumGoal::description))
            .toList();
    }

    public CurriculumGoal selectNextGoal() {
        if (this.plannedGoals.isEmpty()) {
            return null;
        }
        this.currentGoal = prioritizeGoals(this.plannedGoals).get(0).withStatus(CurriculumGoal.GoalStatus.IN_PROGRESS);
        this.currentGoalStartedAt = Math.max(0L, this.lastTick);
        emit(CurriculumEvent.GOAL_STARTED, this.currentGoal.code(), this.lastTick);
        return this.currentGoal;
    }

    public void recordCompletion(CurriculumGoal goal, boolean success, long duration) {
        if (goal == null) {
            return;
        }
        CurriculumGoal completed = goal.withStatus(success ? CurriculumGoal.GoalStatus.COMPLETED : CurriculumGoal.GoalStatus.FAILED);
        this.history.add(new CurriculumHistoryEntry(completed, success, duration, this.lastTick, success ? "" : "curriculum:failed"));
        while (this.history.size() > MAX_HISTORY_SIZE) {
            this.history.remove(0);
        }
        emit(success ? CurriculumEvent.GOAL_COMPLETED : CurriculumEvent.GOAL_FAILED, completed.code(), this.lastTick);
        if (this.currentGoal != null && Objects.equals(this.currentGoal.description(), goal.description())) {
            this.currentGoal = null;
        }
    }

    public Map<SkillRegistry.SkillCategory, Integer> analyzeFailurePatterns() {
        Map<SkillRegistry.SkillCategory, Integer> failures = new EnumMap<>(SkillRegistry.SkillCategory.class);
        resetCategoryIntMap(failures, 0);
        int streak = 0;
        SkillRegistry.SkillCategory streakCategory = null;
        for (int index = this.history.size() - 1; index >= 0; index--) {
            CurriculumHistoryEntry entry = this.history.get(index);
            if (entry.success()) {
                streak = 0;
                streakCategory = null;
                continue;
            }
            failures.merge(entry.goal().category(), 1, Integer::sum);
            if (streakCategory == entry.goal().category()) {
                streak++;
            } else {
                streakCategory = entry.goal().category();
                streak = 1;
            }
            if (streak >= CONSECUTIVE_FAIL_THRESHOLD) {
                this.difficultyBias = Math.max(-2, this.difficultyBias - 1);
                emit(CurriculumEvent.DIFFICULTY_CHANGED, "curriculum:difficulty:down", this.lastTick);
                break;
            }
        }
        return failures;
    }

    public void applyPlayerFeedback(String feedback) {
        String normalized = feedback == null ? "" : feedback.trim().toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) {
            return;
        }
        for (SkillRegistry.SkillCategory category : SkillRegistry.SkillCategory.values()) {
            String token = category.name().toLowerCase(Locale.ROOT);
            if (normalized.contains(token)) {
                double base = this.playerPreferences.getOrDefault(category, DEFAULT_PREFERENCE);
                if (normalized.contains("avoid") || normalized.contains("disable") || normalized.contains("skip")) {
                    this.playerPreferences.put(category, Math.max(0.0D, base - 0.5D));
                } else {
                    this.playerPreferences.put(category, Math.min(2.0D, base + 0.5D));
                }
            }
        }
    }

    public void observePlayerBehavior(PlayerAction action) {
        if (action == null) {
            return;
        }
        SkillRegistry.SkillCategory category = switch (action) {
            case MINING -> SkillRegistry.SkillCategory.MINING;
            case BUILDING -> SkillRegistry.SkillCategory.BUILDING;
            case COMBAT -> SkillRegistry.SkillCategory.COMBAT;
            case FARMING -> SkillRegistry.SkillCategory.FARMING;
            case TRADING -> SkillRegistry.SkillCategory.TRADING;
            case EXPLORATION -> SkillRegistry.SkillCategory.MOVEMENT;
            case SURVIVAL -> SkillRegistry.SkillCategory.UTILITY;
            case CRAFTING -> SkillRegistry.SkillCategory.CRAFTING;
        };
        this.playerPreferences.put(category, Math.min(2.0D, this.playerPreferences.getOrDefault(category, DEFAULT_PREFERENCE) + BEHAVIOR_WEIGHT_INCREMENT));
    }

    public List<CurriculumGoal> integrateWithLongTermGoals(LongTermGoalManager engine) {
        if (engine == null) {
            return List.of();
        }
        List<CurriculumGoal> integrated = new ArrayList<>();
        engine.getActiveGoal().ifPresent(goal -> integrated.addAll(decomposeLongTermGoal(goal.goalType() + ":" + goal.target())));
        return integrated;
    }

    public List<CurriculumGoal> decomposeLongTermGoal(String goal) {
        String normalized = goal == null ? "" : goal.toLowerCase(Locale.ROOT);
        if (normalized.contains("diamond")) {
            return List.of(
                goal("curriculum.longterm.iron_pickaxe", SkillRegistry.SkillCategory.CRAFTING, 4, List.of("gather_iron"), List.of("iron_pickaxe")),
                goal("curriculum.longterm.diamond_mining", SkillRegistry.SkillCategory.MINING, 6, List.of("iron_pickaxe"), List.of("mine_diamond")),
                goal("curriculum.longterm.diamond_gear", SkillRegistry.SkillCategory.CRAFTING, 7, List.of("mine_diamond"), List.of("craft_diamond_gear"))
            );
        }
        if (normalized.contains("nether")) {
            return List.of(
                goal("curriculum.longterm.obsidian", SkillRegistry.SkillCategory.MINING, 6, List.of("mine_obsidian"), List.of("portal_prep")),
                goal("curriculum.longterm.portal", SkillRegistry.SkillCategory.BUILDING, 7, List.of("portal_prep"), List.of("nether_entry")),
                goal("curriculum.longterm.nether_survival", SkillRegistry.SkillCategory.COMBAT, 8, List.of("nether_entry"), List.of("nether_route"))
            );
        }
        if (normalized.contains("emerald") || normalized.contains("trade")) {
            return List.of(
                goal("curriculum.longterm.villager_route", SkillRegistry.SkillCategory.TRADING, 4, List.of("find_villager"), List.of("trade_route")),
                goal("curriculum.longterm.stockpile", SkillRegistry.SkillCategory.FARMING, 4, List.of("gather_food"), List.of("trade_stock"))
            );
        }
        if (normalized.contains("build") || normalized.contains("house")) {
            return List.of(
                goal("curriculum.longterm.materials", SkillRegistry.SkillCategory.MINING, 3, List.of("gather_wood"), List.of("build_materials")),
                goal("curriculum.longterm.layout", SkillRegistry.SkillCategory.BUILDING, 5, List.of("build_materials"), List.of("house_layout"))
            );
        }
        return List.of(goal("curriculum.longterm.general", SkillRegistry.SkillCategory.UTILITY, 4, List.of("move_safe"), List.of("goal_progress")));
    }

    public List<String> analyzeSkillGaps(CurriculumGoal goal, SkillRegistry registry) {
        if (goal == null || registry == null) {
            return List.of();
        }
        return goal.requiredSkills().stream().filter(required -> !registry.contains(required)).toList();
    }

    public List<CurriculumGoal> buildPrerequisiteChain(CurriculumGoal goal, SkillRegistry registry) {
        List<CurriculumGoal> chain = new ArrayList<>();
        buildPrerequisiteChain(goal, registry, chain, 0, new LinkedHashSet<>());
        return chain;
    }

    private void buildPrerequisiteChain(CurriculumGoal goal, SkillRegistry registry, List<CurriculumGoal> chain, int depth, Set<String> visited) {
        if (goal == null || registry == null || depth >= MAX_CHAIN_DEPTH) {
            return;
        }
        for (String missing : analyzeSkillGaps(goal, registry)) {
            if (!visited.add(missing)) {
                continue;
            }
            CurriculumGoal prerequisite = goal("curriculum.prerequisite." + missing, goal.category(), Math.max(DIFFICULTY_MIN, goal.difficulty() - 1), List.of(), List.of(missing));
            buildPrerequisiteChain(prerequisite, registry, chain, depth + 1, visited);
            chain.add(prerequisite);
        }
    }

    public List<CurriculumGoal> planDailyCurriculum() {
        List<CurriculumGoal> candidates = new ArrayList<>(this.plannedGoals);
        if (candidates.isEmpty() && this.currentGoal != null) {
            candidates.add(this.currentGoal);
        }
        List<CurriculumGoal> prioritized = ensureDiversity(prioritizeGoals(candidates));
        List<CurriculumGoal> plan = new ArrayList<>();
        if (!prioritized.isEmpty()) {
            plan.add(new CurriculumGoal(prioritized.get(0).description(), prioritized.get(0).category(), Math.max(1, prioritized.get(0).difficulty() - 1), prioritized.get(0).requiredSkills(), prioritized.get(0).rewardSkills(), CurriculumGoal.GoalStatus.PENDING));
        }
        for (CurriculumGoal goal : prioritized) {
            if (plan.size() >= GOALS_PER_DAY) {
                break;
            }
            plan.add(goal);
        }
        while (plan.size() < MIN_DAILY_GOALS && !prioritized.isEmpty()) {
            plan.add(prioritized.get(Math.min(plan.size() - 1, prioritized.size() - 1)));
        }
        return List.copyOf(plan);
    }

    public CurriculumProgressReport getProgressReport() {
        Map<SkillRegistry.SkillCategory, Double> progress = new EnumMap<>(SkillRegistry.SkillCategory.class);
        for (SkillRegistry.SkillCategory category : SkillRegistry.SkillCategory.values()) {
            double categorySkills = this.lastSkillInventoryReport.categoryCounts().getOrDefault(category, 0);
            progress.put(category, Math.min(1.0D, categorySkills / 8.0D));
        }
        long completedToday = this.history.stream().filter(CurriculumHistoryEntry::success).count();
        double dailyRate = this.plannedGoals.isEmpty() ? 0.0D : completedToday / (double) Math.max(1, this.plannedGoals.size());
        return new CurriculumProgressReport(
            this.lastSkillInventoryReport.totalSkills(),
            progress,
            currentDifficulty(),
            recentSuccessRate(),
            Math.max(0.0D, Math.min(1.0D, dailyRate))
        );
    }

    public List<String> checkMilestones() {
        List<String> milestones = new ArrayList<>();
        if (this.lastSkillInventoryReport.totalSkills() >= MILESTONE_SKILL_COUNT) {
            milestones.add("curriculum:milestone:skill_count");
        }
        if (recentSuccessStreak() >= MILESTONE_STREAK) {
            milestones.add("curriculum:milestone:streak");
        }
        for (SkillRegistry.SkillCategory category : SkillRegistry.SkillCategory.values()) {
            if (this.lastSkillInventoryReport.categoryCounts().getOrDefault(category, 0) >= 5) {
                milestones.add("curriculum:milestone:category=" + category.name().toLowerCase(Locale.ROOT));
            }
        }
        if (!milestones.isEmpty()) {
            this.lastMilestoneCode = milestones.get(milestones.size() - 1);
            this.recentMilestones.addLast(this.lastMilestoneCode);
            while (this.recentMilestones.size() > 8) {
                this.recentMilestones.removeFirst();
            }
            emit(CurriculumEvent.MILESTONE_REACHED, this.lastMilestoneCode, this.lastTick);
        }
        return List.copyOf(milestones);
    }

    public boolean detectEnvironmentChange() {
        String signature = this.lastWorldStateReport.dimensionKey() + ":" + this.lastWorldStateReport.biomeKey() + ":" + this.lastWorldStateReport.weather() + ":" + this.lastWorldStateReport.isNight();
        boolean changed = !signature.equals(this.lastEnvironmentSignature);
        this.lastEnvironmentSignature = signature;
        return changed;
    }

    public List<CurriculumGoal> generateNetherCurriculum() {
        return List.of(
            goal("curriculum.nether.lava", SkillRegistry.SkillCategory.UTILITY, NETHER_DIFFICULTY_FLOOR, List.of("hazard_pathing"), List.of("lava_evade")),
            goal("curriculum.nether.blaze", SkillRegistry.SkillCategory.COMBAT, 8, List.of("combat_basic"), List.of("blaze_fight")),
            goal("curriculum.nether.fortress", SkillRegistry.SkillCategory.MOVEMENT, 9, List.of("move_safe"), List.of("fortress_route"))
        );
    }

    public List<CurriculumGoal> generateEndCurriculum() {
        return List.of(
            goal("curriculum.end.enderman", SkillRegistry.SkillCategory.COMBAT, END_DIFFICULTY_FLOOR, List.of("combat_basic"), List.of("enderman_control")),
            goal("curriculum.end.dragon", SkillRegistry.SkillCategory.COMBAT, 10, List.of("enderman_control"), List.of("dragon_strategy")),
            goal("curriculum.end.city", SkillRegistry.SkillCategory.MOVEMENT, 10, List.of("dragon_strategy"), List.of("elytra_route"))
        );
    }

    public List<CurriculumGoal> generateEarlySurvivalCurriculum() {
        return List.of(
            goal("curriculum.early.wood", SkillRegistry.SkillCategory.MINING, 1, List.of(), List.of("gather_wood")),
            goal("curriculum.early.tools", SkillRegistry.SkillCategory.CRAFTING, 2, List.of("gather_wood"), List.of("tool_basics")),
            goal("curriculum.early.shelter", SkillRegistry.SkillCategory.UTILITY, 3, List.of("tool_basics"), List.of("build_shelter"))
        );
    }

    public void resetCurriculum() {
        this.currentGoal = null;
        this.currentGoalStartedAt = 0L;
        this.plannedGoals.clear();
        this.lastProgressCode = "curriculum:progress:reset";
    }

    public void requestDifficultyDown(String reason) {
        int previousBias = this.difficultyBias;
        this.difficultyBias = Math.max(-2, this.difficultyBias - 1);
        this.lastDifficultyCode = "curriculum:difficulty:" + currentDifficulty() + ":reason=" + sanitize(reason);
        if (previousBias != this.difficultyBias) {
            emit(CurriculumEvent.DIFFICULTY_CHANGED, this.lastDifficultyCode, this.lastTick);
        }
    }

    public List<CurriculumGoal> generateExplorationCurriculum() {
        return List.of(
            goal("curriculum.explore.biome", SkillRegistry.SkillCategory.MOVEMENT, 4, List.of("move_safe"), List.of("discover_biome")),
            goal("curriculum.explore.structure", SkillRegistry.SkillCategory.MOVEMENT, 5, List.of("discover_biome"), List.of("structure_route")),
            goal("curriculum.explore.map", SkillRegistry.SkillCategory.UTILITY, 6, List.of("structure_route"), List.of("map_area"))
        );
    }

    public List<CurriculumGoal> generateBuildingCurriculum() {
        return List.of(
            goal("curriculum.build.shelter", SkillRegistry.SkillCategory.BUILDING, 3, List.of("gather_wood"), List.of("build_shelter")),
            goal("curriculum.build.house", SkillRegistry.SkillCategory.BUILDING, 5, List.of("build_shelter"), List.of("build_house")),
            goal("curriculum.build.base", SkillRegistry.SkillCategory.BUILDING, 7, List.of("build_house"), List.of("build_base"))
        );
    }

    public List<CurriculumGoal> generateCombatCurriculum() {
        return List.of(
            goal("curriculum.combat.zombie", SkillRegistry.SkillCategory.COMBAT, 3, List.of("combat_basic"), List.of("fight_zombie")),
            goal("curriculum.combat.skeleton", SkillRegistry.SkillCategory.COMBAT, 5, List.of("fight_zombie"), List.of("fight_skeleton")),
            goal("curriculum.combat.creeper", SkillRegistry.SkillCategory.COMBAT, 6, List.of("fight_skeleton"), List.of("fight_creeper")),
            goal("curriculum.combat.enderman", SkillRegistry.SkillCategory.COMBAT, 8, List.of("fight_creeper"), List.of("fight_enderman"))
        );
    }

    public List<CurriculumGoal> generateCraftingCurriculum() {
        return List.of(
            goal("curriculum.craft.tool", SkillRegistry.SkillCategory.CRAFTING, 2, List.of("gather_wood"), List.of("craft_tool")),
            goal("curriculum.craft.armor", SkillRegistry.SkillCategory.CRAFTING, 5, List.of("craft_tool"), List.of("craft_armor")),
            goal("curriculum.craft.potion", SkillRegistry.SkillCategory.CRAFTING, 7, List.of("craft_armor"), List.of("craft_potion")),
            goal("curriculum.craft.enchant", SkillRegistry.SkillCategory.CRAFTING, 8, List.of("craft_potion"), List.of("craft_enchant"))
        );
    }

    public List<CurriculumGoal> ensureDiversity(List<CurriculumGoal> goals) {
        List<CurriculumGoal> safeGoals = goals == null ? List.of() : goals;
        List<CurriculumGoal> remaining = new ArrayList<>(safeGoals);
        List<CurriculumGoal> diversified = new ArrayList<>();
        int sameCount = 0;
        SkillRegistry.SkillCategory lastCategory = null;
        while (!remaining.isEmpty()) {
            CurriculumGoal next = remaining.remove(0);
            if (lastCategory == next.category() && sameCount >= MAX_SAME_CATEGORY_CONSECUTIVE - 1) {
                int alternativeIndex = -1;
                for (int index = 0; index < remaining.size(); index++) {
                    if (remaining.get(index).category() != lastCategory) {
                        alternativeIndex = index;
                        break;
                    }
                }
                if (alternativeIndex >= 0) {
                    remaining.add(next);
                    next = remaining.remove(alternativeIndex);
                }
            }
            diversified.add(next);
            if (lastCategory == next.category()) {
                sameCount++;
            } else {
                lastCategory = next.category();
                sameCount = 1;
            }
        }
        return List.copyOf(diversified);
    }

    public void adaptLearningRate() {
        double successRate = recentSuccessRate();
        int previousBias = this.difficultyBias;
        if (successRate >= FAST_LEARN_THRESHOLD) {
            this.difficultyBias = Math.min(2, this.difficultyBias + 1);
        } else if (successRate <= SLOW_LEARN_THRESHOLD) {
            this.difficultyBias = Math.max(-2, this.difficultyBias - 1);
        }
        if (previousBias != this.difficultyBias) {
            this.lastDifficultyCode = "curriculum:difficulty:" + currentDifficulty();
            emit(CurriculumEvent.DIFFICULTY_CHANGED, this.lastDifficultyCode, this.lastTick);
        }
    }

    public void expireStaleGoals() {
        if (this.currentGoal == null) {
            return;
        }
        if (this.lastTick - this.currentGoalStartedAt < GOAL_EXPIRY_TICKS) {
            return;
        }
        recordCompletion(this.currentGoal.withStatus(CurriculumGoal.GoalStatus.SKIPPED), false, this.lastTick - this.currentGoalStartedAt);
        this.lastProgressCode = "curriculum:goal:expired:" + sanitize(this.currentGoal.description());
        this.currentGoal = null;
    }

    public void tick(CompanionEntity companion, SkillLibrary skillLibrary, LongTermGoalManager longTermGoalManager) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        long gameTime = companion.getWorld().getTime();
        if (this.lastTick != Long.MIN_VALUE && gameTime - this.lastTick < TICK_INTERVAL) {
            return;
        }
        this.lastTick = gameTime;
        SkillInventoryReport inventoryReport = analyzeSkillInventory(skillLibrary == null ? null : skillLibrary.registry());
        WorldStateReport worldReport = analyzeWorldState(companion);
        boolean environmentChanged = detectEnvironmentChange();
        expireStaleGoals();
        adaptLearningRate();
        analyzeFailurePatterns();
        List<CurriculumGoal> generated = new ArrayList<>();
        if (inventoryReport.totalSkills() <= EARLY_SKILL_THRESHOLD) {
            generated.addAll(generateEarlySurvivalCurriculum());
        }
        if ("the_nether".equals(worldReport.dimensionKey()) || "nether".equals(worldReport.dimensionKey())) {
            generated.addAll(generateNetherCurriculum());
        } else if ("the_end".equals(worldReport.dimensionKey()) || "end".equals(worldReport.dimensionKey())) {
            generated.addAll(generateEndCurriculum());
        } else {
            generated.addAll(List.of(generateResourceGoal(worldReport), generateSafetyGoal(worldReport)));
            generated.addAll(generateExplorationCurriculum());
            generated.addAll(generateBuildingCurriculum());
            generated.addAll(generateCombatCurriculum());
            generated.addAll(generateCraftingCurriculum());
            generated.addAll(getBiomeGoals(companion.getWorld().getBiome(companion.getBlockPos()).value()));
        }
        generated.addAll(integrateWithLongTermGoals(longTermGoalManager));
        List<CurriculumGoal> adjusted = generated.stream().filter(Objects::nonNull).map(goal -> adjustDifficulty(goal, inventoryReport)).toList();
        this.plannedGoals.clear();
        this.plannedGoals.addAll(ensureDiversity(prioritizeGoals(adjusted)));
        if (environmentChanged || this.currentGoal == null) {
            selectNextGoal();
        }
        if (this.currentGoal != null) {
            this.lastProgressCode = "curriculum:goal:active:" + sanitize(this.currentGoal.description()) + ":difficulty=" + this.currentGoal.difficulty();
        } else {
            this.lastProgressCode = "curriculum:goal:none";
        }
        checkMilestones();
    }

    public CurriculumGoal currentGoal() {
        return this.currentGoal;
    }

    public List<CurriculumGoal> plannedGoals() {
        return List.copyOf(this.plannedGoals);
    }

    public List<CurriculumHistoryEntry> history() {
        return List.copyOf(this.history);
    }

    public Map<SkillRegistry.SkillCategory, Double> playerPreferences() {
        return Map.copyOf(this.playerPreferences);
    }

    public String progressCode() {
        return this.lastProgressCode;
    }

    public String milestoneCode() {
        return this.lastMilestoneCode.isBlank() ? "curriculum:milestone:none" : this.lastMilestoneCode;
    }

    public String difficultyCode() {
        return this.lastDifficultyCode;
    }

    public CurriculumProgressReport progressReport() {
        return getProgressReport();
    }

    public Map<String, String> contextSnapshot() {
        CurriculumProgressReport progressReport = getProgressReport();
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("learning_curriculum_goal", this.currentGoal == null ? "none" : sanitize(this.currentGoal.description()));
        snapshot.put("learning_curriculum_progress", progressCode());
        snapshot.put("learning_curriculum_difficulty", String.valueOf(progressReport.currentDifficulty()));
        snapshot.put("learning_curriculum_success", String.valueOf((int) Math.round(progressReport.recentSuccessRate() * 100.0D)));
        snapshot.put("learning_curriculum_daily", String.valueOf((int) Math.round(progressReport.dailyCompletionRate() * 100.0D)));
        snapshot.put("learning_curriculum_milestone", milestoneCode());
        snapshot.put("learning_curriculum_plan", this.plannedGoals.stream().limit(3).map(goal -> sanitize(goal.description())).reduce((left, right) -> left + "," + right).orElse("none"));
        return snapshot;
    }

    public void writeNbt(NbtCompound nbt) {
        NbtCompound serialized = this.serializer.serialize(this);
        serialized.getKeys().forEach(key -> nbt.put(key, serialized.get(key).copy()));
    }

    public void readNbt(NbtCompound nbt) {
        this.serializer.deserialize(nbt, this);
    }

    void restoreState(
        CurriculumGoal currentGoal,
        long currentGoalStartedAt,
        List<CurriculumGoal> plannedGoals,
        List<CurriculumHistoryEntry> history,
        Map<SkillRegistry.SkillCategory, Double> playerPreferences,
        List<CurriculumEventRecord> events,
        long lastTick,
        String lastEnvironmentSignature,
        int difficultyBias,
        String lastProgressCode,
        String lastMilestoneCode,
        String lastDifficultyCode
    ) {
        this.currentGoal = currentGoal;
        this.currentGoalStartedAt = Math.max(0L, currentGoalStartedAt);
        this.plannedGoals.clear();
        if (plannedGoals != null) {
            this.plannedGoals.addAll(plannedGoals);
        }
        this.history.clear();
        if (history != null) {
            this.history.addAll(history);
        }
        resetPreferences();
        if (playerPreferences != null) {
            this.playerPreferences.putAll(playerPreferences);
        }
        this.events.clear();
        if (events != null) {
            this.events.addAll(events);
        }
        this.lastTick = lastTick;
        this.lastEnvironmentSignature = lastEnvironmentSignature == null ? "" : lastEnvironmentSignature;
        this.difficultyBias = difficultyBias;
        this.lastProgressCode = lastProgressCode == null ? "curriculum:progress:none" : lastProgressCode;
        this.lastMilestoneCode = lastMilestoneCode == null ? "" : lastMilestoneCode;
        this.lastDifficultyCode = lastDifficultyCode == null ? "curriculum:difficulty:5" : lastDifficultyCode;
    }

    public List<CurriculumEventRecord> events() {
        return List.copyOf(this.events);
    }

    long currentGoalStartedAt() {
        return this.currentGoalStartedAt;
    }

    long lastTickValue() {
        return this.lastTick;
    }

    String lastEnvironmentSignature() {
        return this.lastEnvironmentSignature;
    }

    int difficultyBias() {
        return this.difficultyBias;
    }

    public void addListener(Consumer<CurriculumEventRecord> listener) {
        if (listener != null) {
            this.listeners.add(listener);
        }
    }

    private void emit(CurriculumEvent event, String code, long tick) {
        CurriculumEventRecord record = new CurriculumEventRecord(event, code == null ? "" : code, Math.max(0L, tick));
        this.events.add(record);
        while (this.events.size() > 64) {
            this.events.remove(0);
        }
        for (Consumer<CurriculumEventRecord> listener : this.listeners) {
            listener.accept(record);
        }
    }

    private int currentDifficulty() {
        int base = this.currentGoal == null ? 5 : this.currentGoal.difficulty();
        return clampDifficulty(base + this.difficultyBias);
    }

    private double recentSuccessRate() {
        if (this.history.isEmpty()) {
            return 0.5D;
        }
        int fromIndex = Math.max(0, this.history.size() - GOAL_HISTORY_WINDOW);
        List<CurriculumHistoryEntry> recent = this.history.subList(fromIndex, this.history.size());
        long successes = recent.stream().filter(CurriculumHistoryEntry::success).count();
        return successes / (double) Math.max(1, recent.size());
    }

    private int recentSuccessStreak() {
        int streak = 0;
        for (int index = this.history.size() - 1; index >= 0; index--) {
            if (!this.history.get(index).success()) {
                break;
            }
            streak++;
        }
        return streak;
    }

    private double priorityScore(CurriculumGoal goal) {
        double preference = this.playerPreferences.getOrDefault(goal.category(), DEFAULT_PREFERENCE);
        double urgency = goal.category() == SkillRegistry.SkillCategory.COMBAT || goal.category() == SkillRegistry.SkillCategory.UTILITY ? 1.0D : 0.4D;
        return goal.difficulty() + (urgency * URGENCY_WEIGHT) + (preference * PREFERENCE_WEIGHT);
    }

    private void resetPreferences() {
        for (SkillRegistry.SkillCategory category : SkillRegistry.SkillCategory.values()) {
            this.playerPreferences.put(category, DEFAULT_PREFERENCE);
        }
    }

    private static CurriculumGoal goal(String description, SkillRegistry.SkillCategory category, int difficulty, List<String> requiredSkills, List<String> rewardSkills) {
        return new CurriculumGoal(description, category, difficulty, requiredSkills, rewardSkills, CurriculumGoal.GoalStatus.PENDING);
    }

    private static int clampDifficulty(int value) {
        return Math.max(DIFFICULTY_MIN, Math.min(DIFFICULTY_MAX, value));
    }

    private static void resetCategoryIntMap(Map<SkillRegistry.SkillCategory, Integer> map, int value) {
        for (SkillRegistry.SkillCategory category : SkillRegistry.SkillCategory.values()) {
            map.put(category, value);
        }
    }

    private static void resetCategoryDoubleMap(Map<SkillRegistry.SkillCategory, Double> map, double value) {
        for (SkillRegistry.SkillCategory category : SkillRegistry.SkillCategory.values()) {
            map.put(category, value);
        }
    }

    private static SkillInventoryReport emptySkillInventoryReport() {
        Map<SkillRegistry.SkillCategory, Integer> counts = new EnumMap<>(SkillRegistry.SkillCategory.class);
        Map<SkillRegistry.SkillCategory, Double> success = new EnumMap<>(SkillRegistry.SkillCategory.class);
        Map<SkillRegistry.SkillCategory, Integer> recent = new EnumMap<>(SkillRegistry.SkillCategory.class);
        resetCategoryIntMap(counts, 0);
        resetCategoryDoubleMap(success, 0.0D);
        resetCategoryIntMap(recent, 0);
        return new SkillInventoryReport(0, counts, success, recent);
    }

    private static WorldStateReport emptyWorldStateReport() {
        return new WorldStateReport("plains", "overworld", false, "clear", 0, 0, 0, 0, List.of(), List.of(), 0, 0);
    }

    private static String sanitize(String value) {
        return value == null ? "" : value.trim().replace(' ', '_').toLowerCase(Locale.ROOT);
    }
}
