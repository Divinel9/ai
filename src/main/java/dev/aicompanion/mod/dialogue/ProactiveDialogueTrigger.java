package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.relationship.RelationshipState;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.CompanionTaskQueue;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.biome.Biome;

public final class ProactiveDialogueTrigger {
    public static final int PROACTIVE_COOLDOWN_TICKS = 6000;
    public static final int MAX_CANDIDATES = 10;
    public static final int MIN_INTERVAL_TICKS = 3000;
    public static final int SAME_TYPE_COOLDOWN_TICKS = 3600;
    public static final double TALK_MAX_DIST = 20.0D;
    public static final double TALK_CLOSE_DIST = 10.0D;
    public static final double CLOSE_DIST_MULT = 0.7D;
    public static final double ENEMY_SCAN_RADIUS = 24.0D;
    public static final double ENEMY_TRIGGER_PRIORITY = 0.99D;
    public static final long DUSK_START = 12000L;
    public static final long DUSK_END = 13000L;
    public static final double NIGHT_TRIGGER_PRIORITY = 0.7D;
    public static final double HEALTH_WARNING_THRESHOLD = 0.5D;
    public static final double HEALTH_TRIGGER_PRIORITY = 0.85D;
    public static final int IDLE_BOREDOM_TICKS = 1200;
    public static final double BOREDOM_PRIORITY = 0.4D;
    public static final double RARE_ITEM_PRIORITY = 0.92D;
    public static final double WEATHER_TRIGGER_PRIORITY = 0.5D;
    public static final double BIOME_TRIGGER_PRIORITY = 0.65D;
    public static final double PLAYER_AWAY_DIST = 50.0D;
    public static final double RETURN_CLOSE_DIST = 10.0D;
    public static final double RETURN_PRIORITY = 0.8D;
    public static final int POST_COMBAT_DELAY_TICKS = 200;
    public static final double POST_COMBAT_PRIORITY = 0.75D;
    public static final long MORNING_START = 0L;
    public static final long MORNING_END = 1000L;
    public static final double MORNING_PRIORITY = 0.55D;
    public static final double DANGER_SCAN_RADIUS = 8.0D;
    public static final int CLIFF_HEIGHT = 10;
    public static final double DANGER_PRIORITY = 0.92D;
    public static final double PLAYER_DEATH_PRIORITY = 0.98D;
    public static final double INV_FULL_THRESHOLD = 0.9D;
    public static final double INV_FULL_PRIORITY = 0.6D;
    public static final double FIRST_MEETING_PRIORITY = 1.0D;
    public static final double MILESTONE_PRIORITY = 0.85D;
    public static final int MINING_CHATTER_TICKS = 600;
    public static final double MINING_CHATTER_PRIORITY = 0.35D;
    public static final double STRUCTURE_SCAN_RADIUS = 48.0D;
    public static final double STRUCTURE_PRIORITY = 0.75D;
    public static final double PLAYER_HP_OFFER_THRESHOLD = 0.6D;
    public static final double FOOD_OFFER_PRIORITY = 0.7D;
    public static final long DAYS_TOGETHER_INTERVAL_TICKS = 72000L;
    public static final double TIME_REFLECT_PRIORITY = 0.45D;
    public static final double LEVELUP_PRIORITY = 0.65D;
    public static final double MOOD_TRIGGER_PRIORITY = 0.3D;
    public static final long MOOD_COOLDOWN_TICKS = 12000L;
    public static final double MEMORY_TRIGGER_PRIORITY = 0.6D;
    public static final int MAX_PROMPT_TOKENS = 200;
    public static final double HIGH_TRUST_COOLDOWN_MULT = 0.7D;
    public static final double LOW_TRUST_COOLDOWN_MULT = 1.5D;
    public static final int HIGH_TRUST_THRESHOLD = 60;
    public static final double HAPPY_WEIGHT_BOOST = 1.3D;
    public static final double TIRED_WEIGHT_PENALTY = 0.5D;
    public static final double CRITICAL_PRIORITY_THRESHOLD = 0.95D;
    public static final int TRIGGER_LOG_SIZE = 10;
    public static final double BUILD_COMPLETE_PRIORITY = 0.7D;
    private static final long TICKS_PER_DAY = 24000L;
    private static final String NBT_LAST_TRIGGER_TICK = "LastTriggerTick";
    private static final String NBT_HAS_INTRODUCED = "HasIntroduced";
    private static final String NBT_LAST_MORNING_DAY = "LastMorningDay";
    private static final String NBT_DAYS_TOGETHER = "DaysTogether";
    private static final String NBT_RECENT_TYPES = "RecentTriggerTypes";
    private static final String NBT_TRIGGER_LOG = "TriggerLog";
    private static final String NBT_LAST_WEATHER = "LastWeather";
    private static final String NBT_LAST_BIOME = "LastBiome";
    private static final String NBT_MAX_DIST_SEEN = "MaxDistSeen";
    private static final String NBT_LAST_NIGHT_DAY = "LastNightDay";
    private static final String NBT_LAST_MOOD_TRIGGER_TICK = "LastMoodTriggerTick";
    private static final String NBT_TICKS_TOGETHER_BASE = "TicksTogetherBase";
    private static final String NBT_LAST_REFLECTED_COMBAT_TICK = "LastReflectedCombatTick";
    private static final String NBT_LAST_MILESTONE_CODE = "LastMilestoneCode";
    private static final String NBT_LAST_TERMINAL_TASK_ID = "LastTerminalTaskId";
    private static final String NBT_LAST_LEVEL_UP_CODE = "LastLevelUpCode";
    private static final String NBT_LAST_BUILD_TASK_ID = "LastBuildTaskId";
    private static final String NBT_REPORTED_STRUCTURES = "ReportedStructures";
    private static final String STATUS_PREFIX = "dialogue:proactive:";
    private static final String CONTEXT_SEPARATOR = ":context=";
    private static final String TYPE_ENEMY_WARNING = "enemy_warning";
    private static final String TYPE_NIGHT_APPROACH = "night_approach";
    private static final String TYPE_HEALTH_WARNING = "health_warning";
    private static final String TYPE_IDLE_BOREDOM = "idle_boredom";
    private static final String TYPE_RARE_ITEM = "rare_item";
    private static final String TYPE_WEATHER_CHANGE = "weather_change";
    private static final String TYPE_BIOME_ENTER = "biome_enter";
    private static final String TYPE_PLAYER_RETURN = "player_return";
    private static final String TYPE_POST_COMBAT = "post_combat";
    private static final String TYPE_MORNING_GREETING = "morning_greeting";
    private static final String TYPE_DANGER_ZONE = "danger_zone";
    private static final String TYPE_PLAYER_DEATH = "player_death";
    private static final String TYPE_INVENTORY_FULL = "inventory_full";
    private static final String TYPE_FIRST_MEETING = "first_meeting";
    private static final String TYPE_MILESTONE = "milestone";
    private static final String TYPE_MINING_CHATTER = "mining_chatter";
    private static final String TYPE_STRUCTURE_FOUND = "structure_found";
    private static final String TYPE_FOOD_OFFER = "food_offer";
    private static final String TYPE_TIME_TOGETHER = "time_together";
    private static final String TYPE_LEVELUP = "levelup";
    private static final String TYPE_MOOD_CONVERSATION = "mood_conversation";
    private static final String TYPE_MEMORY_RECALL = "memory_recall";
    private static final String TYPE_BUILD_COMPLETE = "build_complete";
    private static final Set<String> WARNING_ONLY_TYPES = Set.of(
        TYPE_ENEMY_WARNING,
        TYPE_DANGER_ZONE,
        TYPE_HEALTH_WARNING,
        TYPE_PLAYER_DEATH
    );
    private static final Set<String> RARE_ITEM_IDS = Set.of(
        "diamond",
        "emerald",
        "netherite_ingot",
        "netherite_scrap",
        "ancient_debris",
        "enchanted_book"
    );
    private static final Set<String> STRUCTURE_KEYS = Set.of("village", "temple", "fortress", "stronghold", "shipwreck", "outpost");

    private final Map<String, Long> recentTriggerTypes = new LinkedHashMap<>();
    private final Deque<String> triggerLog = new ArrayDeque<>();
    private final Map<String, Integer> triggerCounts = new LinkedHashMap<>();
    private final Map<String, Long> lastTriggerByType = new LinkedHashMap<>();
    private final Set<String> reportedStructures = new LinkedHashSet<>();
    private long lastTriggerTick = Long.MIN_VALUE / 4;
    private long lastMoodTriggerTick = Long.MIN_VALUE / 4;
    private long lastMorningDay = -1L;
    private long lastNightDay = -1L;
    private long lastCombatEndTick = Long.MIN_VALUE / 4;
    private long lastReflectedCombatTick = Long.MIN_VALUE / 4;
    private long ticksTogetherBase = -1L;
    private int daysTogether;
    private double maxDistSeen;
    private boolean hasIntroduced;
    private boolean wasInCombat;
    private boolean pendingPlayerDeath;
    private long miningStartTick = Long.MIN_VALUE / 4;
    private String previousInventorySignature = "";
    private String lastWeather = "";
    private String lastBiomeId = "";
    private String lastMilestoneCode = "";
    private String lastTerminalTaskId = "";
    private String lastLevelUpCode = "";
    private String lastBuildTaskId = "";
    private double externalTalkFrequencyMultiplier = Double.NaN;

    public record TriggerCandidate(String type, double priority, String contextCode) {
        public TriggerCandidate {
            type = type == null ? "" : type;
            contextCode = contextCode == null ? "" : contextCode;
        }
    }

    public record TriggerStats(Map<String, Integer> triggerCounts, Map<String, Long> lastTriggerTicks) {
    }

    public Optional<TriggerCandidate> evaluateAll(CompanionEntity companion, long currentTick) {
        if (companion == null) {
            return Optional.empty();
        }
        List<TriggerCandidate> candidates = new ArrayList<>(MAX_CANDIDATES);
        collectCandidate(candidates, checkEnemyWarning(companion));
        collectCandidate(candidates, checkNightApproach(companion));
        collectCandidate(candidates, checkHealthWarning(companion));
        collectCandidate(candidates, checkIdleBoredom(companion, currentTick));
        collectCandidate(candidates, checkRareItemPickup(companion));
        collectCandidate(candidates, checkWeatherChange(companion));
        collectCandidate(candidates, checkBiomeChange(companion));
        collectCandidate(candidates, checkPlayerReturn(companion));
        collectCandidate(candidates, checkPostCombatReflection(companion, currentTick));
        collectCandidate(candidates, checkMorningGreeting(companion));
        collectCandidate(candidates, checkDangerZone(companion));
        collectCandidate(candidates, checkInventoryFull(companion));
        collectCandidate(candidates, checkFirstMeeting(companion));
        collectCandidate(candidates, checkRelationshipMilestone(companion));
        collectCandidate(candidates, checkMiningChatter(companion, currentTick));
        collectCandidate(candidates, checkStructureDiscovery(companion));
        collectCandidate(candidates, checkFoodOffer(companion));
        collectCandidate(candidates, checkTimeTogether(companion, currentTick));
        collectCandidate(candidates, checkSkillLevelUp(companion));
        collectCandidate(candidates, checkMoodConversation(companion, currentTick));
        collectCandidate(candidates, checkMemoryRecall(companion));
        collectCandidate(candidates, checkBuildCompletion(companion));
        return candidates.stream().max(Comparator.comparingDouble(TriggerCandidate::priority));
    }

    public boolean canTrigger(long currentTick) {
        return canTrigger("", currentTick, 1.0D);
    }

    public boolean canTrigger(String type, long currentTick, double cooldownMultiplier) {
        long baseCooldown = Math.max(
            MIN_INTERVAL_TICKS,
            Math.round(PROACTIVE_COOLDOWN_TICKS * Math.max(0.1D, cooldownMultiplier))
        );
        if (currentTick - this.lastTriggerTick < baseCooldown) {
            return false;
        }
        String normalizedType = normalizeKey(type);
        if (normalizedType.isBlank()) {
            return true;
        }
        long recentTick = this.recentTriggerTypes.getOrDefault(normalizedType, Long.MIN_VALUE / 4);
        return currentTick - recentTick >= SAME_TYPE_COOLDOWN_TICKS;
    }

    public void resetCooldown(long currentTick) {
        this.lastTriggerTick = Math.max(this.lastTriggerTick, currentTick);
    }

    public double adjustByDistance(double distToPlayer) {
        if (distToPlayer > TALK_MAX_DIST) {
            return Double.POSITIVE_INFINITY;
        }
        if (distToPlayer <= TALK_CLOSE_DIST) {
            return CLOSE_DIST_MULT;
        }
        return 1.0D;
    }

    public boolean shouldSuppress(CompanionEntity companion) {
        return companion == null || companion.isSleeping();
    }

    public Optional<TriggerCandidate> checkEnemyWarning(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return Optional.empty();
        }
        List<HostileEntity> hostiles = companion.getWorld().getEntitiesByClass(
            HostileEntity.class,
            new Box(companion.getBlockPos()).expand(ENEMY_SCAN_RADIUS),
            hostile -> hostile != null && hostile.isAlive()
        );
        if (hostiles.isEmpty()) {
            return Optional.empty();
        }
        String primary = hostiles.stream()
            .map(hostile -> Registries.ENTITY_TYPE.getId(hostile.getType()).getPath())
            .filter(id -> !id.isBlank())
            .findFirst()
            .orElse("hostile");
        return Optional.of(new TriggerCandidate(
            TYPE_ENEMY_WARNING,
            ENEMY_TRIGGER_PRIORITY,
            "entity=" + sanitize(primary) + ":count=" + hostiles.size()
        ));
    }

    public Optional<TriggerCandidate> checkNightApproach(CompanionEntity companion) {
        long gameTime = gameTime(companion);
        long day = gameTime / TICKS_PER_DAY;
        long timeOfDay = Math.floorMod(gameTime, TICKS_PER_DAY);
        if (timeOfDay < DUSK_START || timeOfDay > DUSK_END || day == this.lastNightDay) {
            return Optional.empty();
        }
        return Optional.of(new TriggerCandidate(TYPE_NIGHT_APPROACH, NIGHT_TRIGGER_PRIORITY, "day=" + day + ":time=" + timeOfDay));
    }

    public Optional<TriggerCandidate> checkHealthWarning(CompanionEntity companion) {
        if (companion == null || companion.getMaxHealth() <= 0.0F) {
            return Optional.empty();
        }
        double healthRatio = companion.getHealth() / companion.getMaxHealth();
        if (healthRatio > HEALTH_WARNING_THRESHOLD) {
            return Optional.empty();
        }
        boolean hasFood = holdsFood(companion);
        return Optional.of(new TriggerCandidate(
            TYPE_HEALTH_WARNING,
            HEALTH_TRIGGER_PRIORITY,
            "health=" + Math.round(healthRatio * 100.0D) + ":food=" + (hasFood ? "available" : "missing")
        ));
    }

    public Optional<TriggerCandidate> checkIdleBoredom(CompanionEntity companion, long currentTick) {
        if (companion == null || isMiningTaskActive(companion) || isCombatActive(companion)) {
            return Optional.empty();
        }
        CompanionTaskQueue queue = companion.getTaskQueue();
        if (queue != null && queue.size() > 0) {
            return Optional.empty();
        }
        long referenceTick = companion.getBehaviorSettings().getLastPlayerCommandTick();
        if (referenceTick == Long.MIN_VALUE) {
            referenceTick = currentTick;
        }
        if (currentTick - referenceTick < IDLE_BOREDOM_TICKS) {
            return Optional.empty();
        }
        return Optional.of(new TriggerCandidate(TYPE_IDLE_BOREDOM, BOREDOM_PRIORITY, "idle=" + Math.max(0L, currentTick - referenceTick)));
    }

    public Optional<TriggerCandidate> checkRareItemPickup(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        InventorySignature signature = buildInventorySignature(companion);
        String previous = this.previousInventorySignature;
        this.previousInventorySignature = signature.signature();
        if (previous.isBlank() || previous.equals(signature.signature()) || signature.rareItems().isEmpty()) {
            return Optional.empty();
        }
        String rareId = signature.rareItems().getFirst();
        return Optional.of(new TriggerCandidate(TYPE_RARE_ITEM, RARE_ITEM_PRIORITY, "item=" + sanitize(rareId)));
    }

    public Optional<TriggerCandidate> checkWeatherChange(CompanionEntity companion) {
        String weather = currentWeather(companion);
        if (this.lastWeather.isBlank()) {
            this.lastWeather = weather;
            return Optional.empty();
        }
        if (weather.equals(this.lastWeather)) {
            return Optional.empty();
        }
        String previous = this.lastWeather;
        this.lastWeather = weather;
        return Optional.of(new TriggerCandidate(TYPE_WEATHER_CHANGE, WEATHER_TRIGGER_PRIORITY, "weather=" + sanitize(previous) + "_to_" + sanitize(weather)));
    }

    public Optional<TriggerCandidate> checkBiomeChange(CompanionEntity companion) {
        String biomeId = currentBiomeId(companion);
        if (biomeId.isBlank()) {
            return Optional.empty();
        }
        if (this.lastBiomeId.isBlank()) {
            this.lastBiomeId = biomeId;
            return Optional.empty();
        }
        if (biomeId.equals(this.lastBiomeId)) {
            return Optional.empty();
        }
        this.lastBiomeId = biomeId;
        return Optional.of(new TriggerCandidate(TYPE_BIOME_ENTER, BIOME_TRIGGER_PRIORITY, "biome=" + sanitize(biomeId)));
    }

    public Optional<TriggerCandidate> checkPlayerReturn(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            return Optional.empty();
        }
        double distance = companion.distanceTo(owner);
        this.maxDistSeen = Math.max(this.maxDistSeen, distance);
        if (this.maxDistSeen < PLAYER_AWAY_DIST || distance > RETURN_CLOSE_DIST) {
            return Optional.empty();
        }
        return Optional.of(new TriggerCandidate(TYPE_PLAYER_RETURN, RETURN_PRIORITY, "distance=" + Math.round(distance) + ":peak=" + Math.round(this.maxDistSeen)));
    }

    public Optional<TriggerCandidate> checkPostCombatReflection(CompanionEntity companion, long currentTick) {
        boolean inCombat = isCombatActive(companion);
        if (this.wasInCombat && !inCombat) {
            this.lastCombatEndTick = currentTick;
        }
        this.wasInCombat = inCombat;
        if (inCombat || currentTick - this.lastCombatEndTick < POST_COMBAT_DELAY_TICKS || this.lastCombatEndTick <= this.lastReflectedCombatTick) {
            return Optional.empty();
        }
        int kills = recentCombatKillCount(companion, this.lastCombatEndTick);
        return Optional.of(new TriggerCandidate(TYPE_POST_COMBAT, POST_COMBAT_PRIORITY, "kills=" + kills + ":ended=" + this.lastCombatEndTick));
    }

    public Optional<TriggerCandidate> checkMorningGreeting(CompanionEntity companion) {
        long gameTime = gameTime(companion);
        long day = gameTime / TICKS_PER_DAY;
        long timeOfDay = Math.floorMod(gameTime, TICKS_PER_DAY);
        if (timeOfDay < MORNING_START || timeOfDay > MORNING_END || day == this.lastMorningDay) {
            return Optional.empty();
        }
        return Optional.of(new TriggerCandidate(TYPE_MORNING_GREETING, MORNING_PRIORITY, "day=" + day));
    }

    public Optional<TriggerCandidate> checkDangerZone(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return Optional.empty();
        }
        BlockPos origin = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterateOutwards(origin, (int) DANGER_SCAN_RADIUS, 3, (int) DANGER_SCAN_RADIUS)) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (!state.getFluidState().isEmpty() && state.getFluidState().isStill()) {
                String fluidId = Registries.FLUID.getId(state.getFluidState().getFluid()).getPath();
                if (fluidId.contains("lava")) {
                    return Optional.of(new TriggerCandidate(TYPE_DANGER_ZONE, DANGER_PRIORITY, "danger=lava:pos=" + formatPos(pos)));
                }
            }
            if (hasCliffDrop(companion, pos)) {
                return Optional.of(new TriggerCandidate(TYPE_DANGER_ZONE, DANGER_PRIORITY, "danger=cliff:pos=" + formatPos(pos)));
            }
        }
        return Optional.empty();
    }

    public void onPlayerDeath(CompanionEntity companion) {
        if (companion == null) {
            return;
        }
        this.pendingPlayerDeath = true;
        this.lastTriggerTick = Long.MIN_VALUE / 4;
    }

    public Optional<TriggerCandidate> checkInventoryFull(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        String summary = companion.getBehaviorSettings().getLastInventorySummary();
        double utilization = estimateInventoryUtilization(summary);
        if (utilization < INV_FULL_THRESHOLD) {
            return Optional.empty();
        }
        return Optional.of(new TriggerCandidate(TYPE_INVENTORY_FULL, INV_FULL_PRIORITY, "used=" + Math.round(utilization * 100.0D)));
    }

    public Optional<TriggerCandidate> checkFirstMeeting(CompanionEntity companion) {
        if (companion == null || this.hasIntroduced) {
            return Optional.empty();
        }
        RelationshipState state = companion.getRelationshipState();
        if (state == null || state.totalInteractions() > 0L || state.trust() > 10) {
            return Optional.empty();
        }
        return Optional.of(new TriggerCandidate(TYPE_FIRST_MEETING, FIRST_MEETING_PRIORITY, "trust=" + state.trust()));
    }

    public Optional<TriggerCandidate> checkRelationshipMilestone(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        String milestone = companion.getRelationshipState().lastMilestoneCode();
        if (milestone == null || milestone.isBlank() || milestone.equals(this.lastMilestoneCode)) {
            return Optional.empty();
        }
        return Optional.of(new TriggerCandidate(TYPE_MILESTONE, MILESTONE_PRIORITY, sanitize(milestone)));
    }

    public Optional<TriggerCandidate> checkMiningChatter(CompanionEntity companion, long currentTick) {
        if (!isMiningTaskActive(companion)) {
            this.miningStartTick = Long.MIN_VALUE / 4;
            return Optional.empty();
        }
        if (this.miningStartTick <= Long.MIN_VALUE / 8) {
            this.miningStartTick = currentTick;
            return Optional.empty();
        }
        long elapsed = Math.max(0L, currentTick - this.miningStartTick);
        if (elapsed < MINING_CHATTER_TICKS) {
            return Optional.empty();
        }
        return Optional.of(new TriggerCandidate(TYPE_MINING_CHATTER, MINING_CHATTER_PRIORITY, "elapsed=" + elapsed));
    }

    public Optional<TriggerCandidate> checkStructureDiscovery(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        if (snapshot == null || snapshot.nearbyVillagerCount() < 3) {
            return Optional.empty();
        }
        String structureKey = "village@" + formatPos(companion.getBlockPos());
        if (this.reportedStructures.contains(structureKey)) {
            return Optional.empty();
        }
        return Optional.of(new TriggerCandidate(TYPE_STRUCTURE_FOUND, STRUCTURE_PRIORITY, formatPos(companion.getBlockPos())));
    }

    public Optional<TriggerCandidate> checkFoodOffer(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null || owner.getMaxHealth() <= 0.0F || !holdsFood(companion)) {
            return Optional.empty();
        }
        double playerHealthRatio = owner.getHealth() / owner.getMaxHealth();
        if (playerHealthRatio > PLAYER_HP_OFFER_THRESHOLD) {
            return Optional.empty();
        }
        return Optional.of(new TriggerCandidate(TYPE_FOOD_OFFER, FOOD_OFFER_PRIORITY, "owner_health=" + Math.round(playerHealthRatio * 100.0D)));
    }

    public Optional<TriggerCandidate> checkTimeTogether(CompanionEntity companion, long currentTick) {
        if (companion == null) {
            return Optional.empty();
        }
        if (this.ticksTogetherBase < 0L) {
            this.ticksTogetherBase = currentTick;
            return Optional.empty();
        }
        int elapsedIntervals = (int) Math.max(0L, (currentTick - this.ticksTogetherBase) / DAYS_TOGETHER_INTERVAL_TICKS);
        if (elapsedIntervals <= this.daysTogether) {
            return Optional.empty();
        }
        return Optional.of(new TriggerCandidate(TYPE_TIME_TOGETHER, TIME_REFLECT_PRIORITY, "days=" + elapsedIntervals));
    }

    public Optional<TriggerCandidate> checkSkillLevelUp(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        String summary = companion.getBehaviorSettings().getLastWorkCycleSummary();
        String lastReply = companion.getBehaviorSettings().getLastDialogueReply();
        String levelCode = extractLevelUpCode(summary);
        if (levelCode.isBlank()) {
            levelCode = extractLevelUpCode(lastReply);
        }
        if (levelCode.isBlank() || levelCode.equals(this.lastLevelUpCode)) {
            return Optional.empty();
        }
        return Optional.of(new TriggerCandidate(TYPE_LEVELUP, LEVELUP_PRIORITY, sanitize(levelCode)));
    }

    public Optional<TriggerCandidate> checkMoodConversation(CompanionEntity companion, long currentTick) {
        if (companion == null || currentTick - this.lastMoodTriggerTick < MOOD_COOLDOWN_TICKS) {
            return Optional.empty();
        }
        if (hasSpecialTriggerContext(companion, currentTick)) {
            return Optional.empty();
        }
        EmotionState emotion = resolveEmotionState(companion);
        return Optional.of(new TriggerCandidate(TYPE_MOOD_CONVERSATION, MOOD_TRIGGER_PRIORITY, "emotion=" + emotion.name().toLowerCase(Locale.ROOT)));
    }

    public Optional<TriggerCandidate> checkMemoryRecall(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        List<MemoryEvent> nearby = companion.getMemorySystem().queryByArea(companion.getBlockPos(), 48);
        return nearby.stream()
            .filter(event -> event != null && event.summary() != null && !event.summary().isBlank())
            .filter(event -> event.gameTime() < gameTime(companion))
            .filter(event -> event.type() != MemoryEventType.DEMONSTRATION)
            .findFirst()
            .map(event -> new TriggerCandidate(
                TYPE_MEMORY_RECALL,
                MEMORY_TRIGGER_PRIORITY,
                "memory=" + event.type().name().toLowerCase(Locale.ROOT) + ":importance=" + event.importance()
            ));
    }

    public String selectResponse(TriggerCandidate candidate) {
        if (candidate == null || candidate.type().isBlank()) {
            return "";
        }
        // Build grounded speech from the trigger type and context — never use LLM prompts as speech
        return buildGroundedProactiveSpeech(candidate);
    }

    /**
     * Builds a grounded, factual proactive speech from the trigger type and context data.
     * Reads actual game state from the candidate's contextCode instead of using templates or LLM prompts.
     */
    private String buildGroundedProactiveSpeech(TriggerCandidate candidate) {
        String type = candidate.type();
        String ctx = candidate.contextCode();
        return switch (type) {
            case TYPE_ENEMY_WARNING -> {
                String enemy = extractValue(ctx, "enemy=");
                int count = parseTrailingInt(ctx, "count=");
                yield (enemy.isEmpty() ? "적" : enemy)
                    + (count > 1 ? " " + count + "마리" : "")
                    + " 근처에 있어!";
            }
            case TYPE_NIGHT_APPROACH -> "해가 지고 있어, 곧 밤이야.";
            case TYPE_HEALTH_WARNING -> {
                String hp = extractValue(ctx, "hp=");
                yield "체력이 " + (hp.isEmpty() ? "낮아" : hp) + "... 조심해야 해.";
            }
            case TYPE_IDLE_BOREDOM -> "한동안 할 일이 없네.";
            case TYPE_RARE_ITEM -> {
                String item = extractValue(ctx, "item=");
                yield (item.isEmpty() ? "희귀한 아이템" : item) + " 발견!";
            }
            case TYPE_WEATHER_CHANGE -> {
                String weather = extractValue(ctx, "weather=");
                if (weather.contains("thunder")) yield "천둥이 치고 있어!";
                else if (weather.contains("rain")) yield "비가 오기 시작했어.";
                else yield "날씨가 바뀌었어.";
            }
            case TYPE_BIOME_ENTER -> {
                String biome = extractValue(ctx, "biome=");
                yield (biome.isEmpty() ? "새로운 지역" : biome) + "에 들어왔어.";
            }
            case TYPE_PLAYER_RETURN -> "다시 만났다!";
            case TYPE_POST_COMBAT -> "전투가 끝났어.";
            case TYPE_MORNING_GREETING -> "아침이야.";
            case TYPE_DANGER_ZONE -> {
                String danger = extractValue(ctx, "danger=");
                yield (danger.isEmpty() ? "위험한 곳" : danger) + " 근처야, 조심하자.";
            }
            case TYPE_PLAYER_DEATH -> "안 돼...!";
            case TYPE_INVENTORY_FULL -> "인벤토리가 거의 다 찼어.";
            case TYPE_FIRST_MEETING -> "만나서 반가워!";
            case TYPE_MILESTONE -> {
                String milestone = extractValue(ctx, "milestone=");
                yield (milestone.isEmpty() ? "무언가를 달성" : milestone) + "했어!";
            }
            case TYPE_MINING_CHATTER -> "계속 캐는 중...";
            case TYPE_STRUCTURE_FOUND -> {
                String structure = extractValue(ctx, "structure=");
                yield (structure.isEmpty() ? "건물" : structure) + " 발견!";
            }
            case TYPE_FOOD_OFFER -> "음식 있으면 나눠줄까?";
            case TYPE_TIME_TOGETHER -> {
                int days = parseTrailingInt(ctx, "days=");
                yield days > 0 ? "벌써 " + days + "일째 같이 다니고 있네." : "같이 다닌 지 꽤 됐다.";
            }
            case TYPE_LEVELUP -> "레벨업!";
            case TYPE_MOOD_CONVERSATION -> {
                String emotion = extractValue(ctx, "emotion=");
                yield switch (emotion) {
                    case "happy", "excited" -> "기분 좋다!";
                    case "afraid", "alert" -> "좀 불안해...";
                    case "bored" -> "심심하다...";
                    case "tired" -> "좀 쉬고 싶어...";
                    default -> "";
                };
            }
            case TYPE_MEMORY_RECALL -> {
                String memType = extractValue(ctx, "memory=");
                yield (memType.isEmpty() ? "여기" : "이 근처에서 " + memType) + " 기억나.";
            }
            case TYPE_BUILD_COMPLETE -> "건축 끝!";
            default -> "";
        };
    }

    private static String extractValue(String ctx, String prefix) {
        if (ctx == null || ctx.isEmpty() || prefix == null) return "";
        int start = ctx.indexOf(prefix);
        if (start < 0) return "";
        start += prefix.length();
        int end = ctx.indexOf(':', start);
        if (end < 0) end = ctx.indexOf(',', start);
        if (end < 0) end = ctx.length();
        return ctx.substring(start, end).trim();
    }

    public String buildProactivePrompt(TriggerCandidate candidate, EmotionState emotion, SocialStyle style) {
        TriggerCandidate resolved = candidate == null ? new TriggerCandidate("general", 0.0D, "") : candidate;
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        String context = resolved.contextCode().isBlank() ? "none" : resolved.contextCode();
        String prompt = "You are a grounded Minecraft companion. Start one short proactive line."
            + " Trigger=" + resolved.type()
            + ". Emotion=" + resolvedEmotion.name().toLowerCase(Locale.ROOT)
            + ". SocialStyle=" + resolvedStyle.promptKey()
            + ". Context=" + context
            + ". Keep it brief, observant, and survival-focused.";
        if (prompt.length() > MAX_PROMPT_TOKENS * 4) {
            return prompt.substring(0, MAX_PROMPT_TOKENS * 4);
        }
        return prompt;
    }

    public double adjustByRelationship(int trustLevel) {
        if (trustLevel >= HIGH_TRUST_THRESHOLD) {
            return HIGH_TRUST_COOLDOWN_MULT;
        }
        if (trustLevel <= 20) {
            return LOW_TRUST_COOLDOWN_MULT;
        }
        return 1.0D;
    }

    public double adjustByEmotion(EmotionState emotion) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        return switch (resolved) {
            case HAPPY -> HAPPY_WEIGHT_BOOST;
            case TIRED -> TIRED_WEIGHT_PENALTY;
            default -> 1.0D;
        };
    }

    public double adjustByStyle(SocialStyle style) {
        if (!Double.isNaN(this.externalTalkFrequencyMultiplier)) {
            return Math.max(0.1D, this.externalTalkFrequencyMultiplier);
        }
        SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
        return Math.max(0.1D, resolved.dialogueFrequencyMultiplier());
    }

    public void applyDialogueBehavior(SocialStyleDialogueIntegrator.DialogueBehavior behavior) {
        this.externalTalkFrequencyMultiplier = behavior == null ? Double.NaN : Math.max(0.1D, behavior.talkFreq());
    }

    public boolean forceIfCritical(TriggerCandidate candidate) {
        return candidate != null && candidate.priority() >= CRITICAL_PRIORITY_THRESHOLD;
    }

    public void logTrigger(TriggerCandidate candidate, long tick) {
        if (candidate == null) {
            return;
        }
        String entry = normalizeKey(candidate.type()) + "@tick=" + tick + ":priority=" + candidate.priority();
        this.triggerLog.addLast(entry);
        while (this.triggerLog.size() > TRIGGER_LOG_SIZE) {
            this.triggerLog.removeFirst();
        }
    }

    public List<String> getRecentTriggers() {
        return List.copyOf(this.triggerLog);
    }

    public void writeNbt(NbtCompound nbt) {
        nbt.putLong(NBT_LAST_TRIGGER_TICK, this.lastTriggerTick);
        nbt.putBoolean(NBT_HAS_INTRODUCED, this.hasIntroduced);
        nbt.putLong(NBT_LAST_MORNING_DAY, this.lastMorningDay);
        nbt.putInt(NBT_DAYS_TOGETHER, this.daysTogether);
        nbt.putLong(NBT_LAST_NIGHT_DAY, this.lastNightDay);
        nbt.putString(NBT_LAST_WEATHER, this.lastWeather);
        nbt.putString(NBT_LAST_BIOME, this.lastBiomeId);
        nbt.putDouble(NBT_MAX_DIST_SEEN, this.maxDistSeen);
        nbt.putLong(NBT_LAST_MOOD_TRIGGER_TICK, this.lastMoodTriggerTick);
        nbt.putLong(NBT_TICKS_TOGETHER_BASE, this.ticksTogetherBase);
        nbt.putLong(NBT_LAST_REFLECTED_COMBAT_TICK, this.lastReflectedCombatTick);
        nbt.putString(NBT_LAST_MILESTONE_CODE, this.lastMilestoneCode);
        nbt.putString(NBT_LAST_TERMINAL_TASK_ID, this.lastTerminalTaskId);
        nbt.putString(NBT_LAST_LEVEL_UP_CODE, this.lastLevelUpCode);
        nbt.putString(NBT_LAST_BUILD_TASK_ID, this.lastBuildTaskId);
        NbtCompound recentTypesNbt = new NbtCompound();
        this.recentTriggerTypes.forEach(recentTypesNbt::putLong);
        nbt.put(NBT_RECENT_TYPES, recentTypesNbt);
        NbtList logNbt = new NbtList();
        this.triggerLog.forEach(entry -> logNbt.add(NbtString.of(entry)));
        nbt.put(NBT_TRIGGER_LOG, logNbt);
        NbtList structuresNbt = new NbtList();
        this.reportedStructures.forEach(entry -> structuresNbt.add(NbtString.of(entry)));
        nbt.put(NBT_REPORTED_STRUCTURES, structuresNbt);
    }

    public void readNbt(NbtCompound nbt) {
        this.lastTriggerTick = nbt.contains(NBT_LAST_TRIGGER_TICK) ? nbt.getLong(NBT_LAST_TRIGGER_TICK) : Long.MIN_VALUE / 4;
        this.hasIntroduced = nbt.getBoolean(NBT_HAS_INTRODUCED);
        this.lastMorningDay = nbt.contains(NBT_LAST_MORNING_DAY) ? nbt.getLong(NBT_LAST_MORNING_DAY) : -1L;
        this.daysTogether = nbt.getInt(NBT_DAYS_TOGETHER);
        this.lastNightDay = nbt.contains(NBT_LAST_NIGHT_DAY) ? nbt.getLong(NBT_LAST_NIGHT_DAY) : -1L;
        this.lastWeather = nbt.getString(NBT_LAST_WEATHER);
        this.lastBiomeId = nbt.getString(NBT_LAST_BIOME);
        this.maxDistSeen = nbt.contains(NBT_MAX_DIST_SEEN) ? nbt.getDouble(NBT_MAX_DIST_SEEN) : 0.0D;
        this.lastMoodTriggerTick = nbt.contains(NBT_LAST_MOOD_TRIGGER_TICK) ? nbt.getLong(NBT_LAST_MOOD_TRIGGER_TICK) : Long.MIN_VALUE / 4;
        this.ticksTogetherBase = nbt.contains(NBT_TICKS_TOGETHER_BASE) ? nbt.getLong(NBT_TICKS_TOGETHER_BASE) : -1L;
        this.lastReflectedCombatTick = nbt.contains(NBT_LAST_REFLECTED_COMBAT_TICK) ? nbt.getLong(NBT_LAST_REFLECTED_COMBAT_TICK) : Long.MIN_VALUE / 4;
        this.lastMilestoneCode = nbt.getString(NBT_LAST_MILESTONE_CODE);
        this.lastTerminalTaskId = nbt.getString(NBT_LAST_TERMINAL_TASK_ID);
        this.lastLevelUpCode = nbt.getString(NBT_LAST_LEVEL_UP_CODE);
        this.lastBuildTaskId = nbt.getString(NBT_LAST_BUILD_TASK_ID);
        this.recentTriggerTypes.clear();
        if (nbt.contains(NBT_RECENT_TYPES, NbtElement.COMPOUND_TYPE)) {
            NbtCompound recentTypesNbt = nbt.getCompound(NBT_RECENT_TYPES);
            for (String key : recentTypesNbt.getKeys()) {
                this.recentTriggerTypes.put(key, recentTypesNbt.getLong(key));
            }
        }
        this.triggerLog.clear();
        NbtList logNbt = nbt.getList(NBT_TRIGGER_LOG, NbtElement.STRING_TYPE);
        for (int i = 0; i < logNbt.size(); i++) {
            this.triggerLog.addLast(logNbt.getString(i));
        }
        this.reportedStructures.clear();
        NbtList structuresNbt = nbt.getList(NBT_REPORTED_STRUCTURES, NbtElement.STRING_TYPE);
        for (int i = 0; i < structuresNbt.size(); i++) {
            this.reportedStructures.add(structuresNbt.getString(i));
        }
    }

    public Optional<TriggerCandidate> checkBuildCompletion(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        Optional<CompanionTask> lastTerminalTask = companion.getTaskQueue().lastTerminalTask();
        if (lastTerminalTask.isEmpty()) {
            return Optional.empty();
        }
        CompanionTask task = lastTerminalTask.get();
        if (!task.isTerminal() || !isBuildTask(task) || task.id().equals(this.lastBuildTaskId)) {
            return Optional.empty();
        }
        return Optional.of(new TriggerCandidate(
            TYPE_BUILD_COMPLETE,
            BUILD_COMPLETE_PRIORITY,
            "task=" + sanitize(task.actionId()) + ":id=" + sanitize(task.id())
        ));
    }

    public TriggerStats getStats() {
        return new TriggerStats(Map.copyOf(this.triggerCounts), Map.copyOf(this.lastTriggerByType));
    }

    public Optional<String> tick(CompanionEntity companion, long currentTick) {
        if (companion == null) {
            return Optional.empty();
        }
        if (this.pendingPlayerDeath) {
            TriggerCandidate forced = new TriggerCandidate(TYPE_PLAYER_DEATH, PLAYER_DEATH_PRIORITY, "owner=dead");
            return Optional.of(emitCandidate(forced, currentTick, true));
        }
        if (shouldSuppress(companion)) {
            return Optional.empty();
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        double distanceMultiplier = owner == null ? 1.0D : adjustByDistance(companion.distanceTo(owner));
        if (Double.isInfinite(distanceMultiplier)) {
            return Optional.empty();
        }
        Optional<TriggerCandidate> candidateOptional = evaluateAll(companion, currentTick);
        if (candidateOptional.isEmpty()) {
            return Optional.empty();
        }
        TriggerCandidate candidate = candidateOptional.get();
        EmotionState emotion = resolveEmotionState(companion);
        if (emotion == EmotionState.AFRAID && !WARNING_ONLY_TYPES.contains(candidate.type())) {
            return Optional.empty();
        }
        if (isCombatActive(companion) && !WARNING_ONLY_TYPES.contains(candidate.type())) {
            return Optional.empty();
        }
        double relationshipMultiplier = adjustByRelationship(companion.getRelationshipState().trust());
        double emotionFrequency = adjustByEmotion(emotion);
        double styleFrequency = adjustByStyle(companion.getBehaviorSettings().getSocialStyle());
        double cooldownMultiplier = Math.max(0.1D, distanceMultiplier * relationshipMultiplier / Math.max(0.1D, emotionFrequency * styleFrequency));
        if (!forceIfCritical(candidate) && !canTrigger(candidate.type(), currentTick, cooldownMultiplier)) {
            return Optional.empty();
        }
        return Optional.of(emitCandidate(candidate, currentTick, forceIfCritical(candidate)));
    }

    public boolean selfTest() {
        TriggerCandidate boredom = new TriggerCandidate(TYPE_IDLE_BOREDOM, BOREDOM_PRIORITY, "idle=1200");
        TriggerCandidate critical = new TriggerCandidate(TYPE_PLAYER_DEATH, PLAYER_DEATH_PRIORITY, "owner=dead");
        boolean responseOk = !selectResponse(boredom).isBlank();
        String prompt = buildProactivePrompt(new TriggerCandidate(TYPE_MOOD_CONVERSATION, MOOD_TRIGGER_PRIORITY, "emotion=calm"), EmotionState.CALM, SocialStyle.ADAPTIVE);
        boolean promptOk = !prompt.isBlank();
        resetCooldown(100L);
        boolean cooldownBlocks = !canTrigger(100L + MIN_INTERVAL_TICKS - 1L);
        boolean cooldownReleases = canTrigger(100L + PROACTIVE_COOLDOWN_TICKS);
        boolean criticalOk = forceIfCritical(critical);
        logTrigger(boredom, 200L);
        return responseOk && promptOk && cooldownBlocks && cooldownReleases && criticalOk && !getRecentTriggers().isEmpty();
    }

    private String emitCandidate(TriggerCandidate candidate, long currentTick, boolean forced) {
        String normalizedType = normalizeKey(candidate.type());
        if (!forced) {
            resetCooldown(currentTick);
        } else {
            this.lastTriggerTick = currentTick;
        }
        this.recentTriggerTypes.put(normalizedType, currentTick);
        this.triggerCounts.merge(normalizedType, 1, Integer::sum);
        this.lastTriggerByType.put(normalizedType, currentTick);
        logTrigger(candidate, currentTick);
        switch (normalizedType) {
            case TYPE_FIRST_MEETING -> this.hasIntroduced = true;
            case TYPE_PLAYER_RETURN -> this.maxDistSeen = 0.0D;
            case TYPE_MORNING_GREETING -> this.lastMorningDay = currentTick / TICKS_PER_DAY;
            case TYPE_NIGHT_APPROACH -> this.lastNightDay = currentTick / TICKS_PER_DAY;
            case TYPE_POST_COMBAT -> this.lastReflectedCombatTick = this.lastCombatEndTick;
            case TYPE_TIME_TOGETHER -> this.daysTogether = Math.max(this.daysTogether, parseTrailingInt(candidate.contextCode(), "days="));
            case TYPE_MOOD_CONVERSATION -> this.lastMoodTriggerTick = currentTick;
            case TYPE_MILESTONE -> this.lastMilestoneCode = candidate.contextCode();
            case TYPE_STRUCTURE_FOUND -> this.reportedStructures.add("village@" + candidate.contextCode());
            case TYPE_BUILD_COMPLETE -> this.lastBuildTaskId = extractId(candidate.contextCode());
            case TYPE_LEVELUP -> this.lastLevelUpCode = candidate.contextCode();
            case TYPE_PLAYER_DEATH -> this.pendingPlayerDeath = false;
            default -> {
            }
        }
        return selectResponse(candidate);
    }

    private static void collectCandidate(List<TriggerCandidate> candidates, Optional<TriggerCandidate> candidate) {
        if (candidate.isEmpty() || candidates.size() >= MAX_CANDIDATES) {
            return;
        }
        candidates.add(candidate.get());
    }

    private static String proactiveStatusCode(TriggerCandidate candidate) {
        return STATUS_PREFIX + sanitize(candidate.type()) + CONTEXT_SEPARATOR + sanitize(candidate.contextCode());
    }

    private static String sanitize(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT)
            .replace(' ', '_')
            .replace('|', '_')
            .replace(',', '_');
        return normalized.replaceAll("[^a-z0-9:_=./@-]", "_");
    }

    private static String normalizeKey(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private static long gameTime(CompanionEntity companion) {
        return companion == null || companion.getWorld() == null ? 0L : companion.getWorld().getTime();
    }

    private static String currentWeather(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return "clear";
        }
        if (companion.getWorld().isThundering()) {
            return "thunder";
        }
        if (companion.getWorld().isRaining()) {
            return "rain";
        }
        return "clear";
    }

    private static String currentBiomeId(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return "";
        }
        RegistryEntry<Biome> entry = companion.getWorld().getBiome(companion.getBlockPos());
        return entry.getKey().map(key -> key.getValue().getPath()).orElse("");
    }

    private static boolean isCombatActive(CompanionEntity companion) {
        if (companion == null) {
            return false;
        }
        CompanionBehaviorSettings settings = companion.getBehaviorSettings();
        String summary = settings == null ? "" : settings.getLastWorkCycleSummary();
        return companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.COMBAT_SUPPORT
            || (summary != null && summary.startsWith("combat:"))
            || companion.getPerceptionSnapshot().nearbyHostileCount() > 0;
    }

    private static boolean holdsFood(CompanionEntity companion) {
        return companion != null && (isFoodStack(companion.getMainHandStack()) || isFoodStack(companion.getOffHandStack()));
    }

    private static boolean isFoodStack(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.contains(net.minecraft.component.DataComponentTypes.FOOD);
    }

    private static boolean hasCliffDrop(CompanionEntity companion, BlockPos pos) {
        if (companion == null || companion.getWorld() == null || pos == null) {
            return false;
        }
        if (Math.abs(pos.getY() - companion.getBlockPos().getY()) > 1) {
            return false;
        }
        int airDepth = 0;
        BlockPos.Mutable cursor = pos.mutableCopy();
        while (airDepth <= CLIFF_HEIGHT && companion.getWorld().isAir(cursor.down())) {
            cursor.move(0, -1, 0);
            airDepth++;
        }
        return airDepth >= CLIFF_HEIGHT;
    }

    private static double estimateInventoryUtilization(String summary) {
        if (summary == null || summary.isBlank() || "empty".equalsIgnoreCase(summary)) {
            return 0.0D;
        }
        int items = 1;
        for (int i = 0; i < summary.length(); i++) {
            char ch = summary.charAt(i);
            if (ch == ',' || ch == '|' || ch == ';') {
                items++;
            }
        }
        return Math.min(1.0D, items / 10.0D);
    }

    private static boolean isMiningTaskActive(CompanionEntity companion) {
        if (companion == null) {
            return false;
        }
        CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();
        if (directive == CompanionDirective.GATHER_RESOURCE || directive == CompanionDirective.DIG_TERRAIN) {
            return true;
        }
        Optional<CompanionTask> head = companion.getTaskQueue().peek();
        if (head.isPresent()) {
            String actionId = normalizeKey(head.get().actionId());
            String goal = normalizeKey(head.get().goal());
            return actionId.contains("mine") || actionId.contains("dig") || goal.contains("min") || goal.contains("dig");
        }
        return false;
    }

    private static int recentCombatKillCount(CompanionEntity companion, long combatEndTick) {
        if (companion == null) {
            return 0;
        }
        long startTick = Math.max(0L, combatEndTick - 400L);
        return (int) companion.getMemorySystem().queryByTimeRange(startTick, combatEndTick).stream()
            .filter(event -> event.type() == MemoryEventType.COMBAT || event.type() == MemoryEventType.ACTION_OUTCOME)
            .filter(event -> event.summary() != null && event.summary().toLowerCase(Locale.ROOT).contains("combat"))
            .count();
    }

    private static String extractLevelUpCode(String status) {
        String normalized = normalizeKey(status);
        if (normalized.contains("mastery_level_up=")) {
            return normalized.substring(normalized.indexOf("mastery_level_up="));
        }
        if (normalized.contains("level_up")) {
            return normalized;
        }
        return "";
    }

    private static boolean hasSpecialTriggerContext(CompanionEntity companion, long currentTick) {
        if (companion == null) {
            return false;
        }
        String summary = companion.getBehaviorSettings().getLastWorkCycleSummary();
        return isCombatActive(companion)
            || isMiningTaskActive(companion)
            || (summary != null && (summary.startsWith("danger:") || summary.startsWith("discovery:")));
    }

    private static EmotionState resolveEmotionState(CompanionEntity companion) {
        if (companion == null) {
            return EmotionState.CALM;
        }
        try {
            Method getter = companion.getClass().getMethod("getEmotionController");
            Object controller = getter.invoke(companion);
            if (controller == null) {
                return EmotionState.CALM;
            }
            Method current = controller.getClass().getMethod("getCurrent");
            Object value = current.invoke(controller);
            return value instanceof EmotionState emotion ? emotion : EmotionState.CALM;
        } catch (ReflectiveOperationException ignored) {
            return EmotionState.CALM;
        }
    }

    private static String formatPos(BlockPos pos) {
        return pos == null ? "0,0,0" : pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private static int parseTrailingInt(String contextCode, String prefix) {
        if (contextCode == null || prefix == null) {
            return 0;
        }
        int index = contextCode.indexOf(prefix);
        if (index < 0) {
            return 0;
        }
        int start = index + prefix.length();
        int end = start;
        while (end < contextCode.length() && Character.isDigit(contextCode.charAt(end))) {
            end++;
        }
        if (end <= start) {
            return 0;
        }
        try {
            return Integer.parseInt(contextCode.substring(start, end));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private static boolean isBuildTask(CompanionTask task) {
        if (task == null) {
            return false;
        }
        String actionId = normalizeKey(task.actionId());
        String goal = normalizeKey(task.goal());
        return actionId.contains("build") || goal.contains("build");
    }

    private static InventorySignature buildInventorySignature(CompanionEntity companion) {
        List<String> parts = new ArrayList<>();
        List<String> rare = new ArrayList<>();
        collectStackSignature(parts, rare, companion.getMainHandStack());
        collectStackSignature(parts, rare, companion.getOffHandStack());
        for (ItemStack stack : companion.getArmorItems()) {
            collectStackSignature(parts, rare, stack);
        }
        String summary = companion.getBehaviorSettings().getLastInventorySummary();
        if (summary != null && !summary.isBlank()) {
            parts.add("summary=" + sanitize(summary));
        }
        return new InventorySignature(String.join("|", parts), rare);
    }

    private static void collectStackSignature(List<String> parts, List<String> rare, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        String itemId = Registries.ITEM.getId(stack.getItem()).getPath();
        parts.add(itemId + "x" + stack.getCount());
        if (stack.hasEnchantments() && !rare.contains("enchanted")) {
            rare.add("enchanted");
        }
        if (RARE_ITEM_IDS.contains(itemId) && !rare.contains(itemId)) {
            rare.add(itemId);
        }
    }

    private static String extractId(String contextCode) {
        if (contextCode == null || contextCode.isBlank()) {
            return "";
        }
        int index = contextCode.indexOf(":id=");
        if (index < 0) {
            return contextCode;
        }
        return contextCode.substring(index + 4);
    }

    private record InventorySignature(String signature, List<String> rareItems) {
        private InventorySignature {
            signature = signature == null ? "" : signature;
            rareItems = rareItems == null ? List.of() : List.copyOf(rareItems);
        }
    }
}
