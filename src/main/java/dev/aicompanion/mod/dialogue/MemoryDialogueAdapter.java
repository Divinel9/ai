package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.emotion.EmotionalMemory;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.HabitProfile;
import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.memory.PlayerPreferenceModel;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

public final class MemoryDialogueAdapter {
    public static final int DEFAULT_MAX_RESULTS = 5;
    public static final double RELEVANCE_THRESHOLD = 0.5D;
    public static final int LOCATION_QUERY_RADIUS = 64;
    public static final long RECENT_MEMORY_TICKS = 72000L;
    public static final int MAX_SUMMARY_LENGTH = 300;
    public static final double COMBAT_IMPORTANCE = 0.8D;
    public static final double DISCOVERY_IMPORTANCE = 0.7D;
    public static final double ROUTINE_IMPORTANCE = 0.2D;
    public static final long RECENT_MENTION_COOLDOWN_TICKS = 24000L;
    public static final int MAX_MEMORY_PROMPT_ENTRIES = 3;
    public static final long MEMORY_MENTION_COOLDOWN_TICKS = 6000L;
    public static final String MEMORY_FALLBACK_CODE = "dialogue:memory:none";
    public static final int POI_RECALL_RADIUS = 100;
    private static final String NBT_LAST_MENTION_TICK = "memory_dialogue_last_mention_tick";
    private static final String NBT_RECENT_MEMORY_IDS = "memory_dialogue_recent_ids";
    private static final int MAX_RECENTLY_MENTIONED_IDS = 12;
    private static final String MEMORY_REFERENCE_PREFIX = "dialogue:memory:recall:";
    private static final String MEMORY_PROMPT_PREFIX = "You remember: ";

    private MemorySystem memorySystem;
    private EmotionalMemory emotionalMemory;
    private HabitProfile habitProfile;
    private PlayerPreferenceModel preferenceModel;
    private long lastMemoryMentionTick = Long.MIN_VALUE;
    private final Deque<String> recentlyMentionedMemoryIds = new ArrayDeque<>();

    public MemoryDialogueAdapter() {
    }

    public MemoryDialogueAdapter(CompanionEntity companion) {
        bind(companion);
    }

    public MemoryDialogueAdapter(MemorySystem memorySystem) {
        this.memorySystem = memorySystem;
    }

    public MemoryDialogueAdapter bind(CompanionEntity companion) {
        if (companion == null) {
            return this;
        }
        this.memorySystem = companion.getMemorySystem();
        this.emotionalMemory = companion.getEmotionController().getEmotionalMemory();
        this.habitProfile = companion.getHabitAnalyzer().snapshot();
        this.preferenceModel = companion.getPlayerPreferenceModel();
        return this;
    }

    public MemoryDialogueAdapter bind(MemorySystem memorySystem) {
        this.memorySystem = memorySystem;
        return this;
    }

    public List<MemoryEvent> queryRelevantMemories(String context, int maxResults) {
        if (this.memorySystem == null) {
            return List.of();
        }
        String normalized = normalize(context);
        if (normalized.isBlank()) {
            return this.memorySystem.getRecentMemories(resolveLimit(maxResults)).stream()
                .sorted(Comparator.comparingDouble(this::scoreImportance).reversed())
                .toList();
        }
        return this.memorySystem.search(normalized, resolveLimit(maxResults)).stream()
            .filter(event -> relevanceScore(event, normalized) >= RELEVANCE_THRESHOLD)
            .sorted(Comparator.comparingDouble((MemoryEvent event) -> relevanceScore(event, normalized))
                .thenComparingDouble(this::scoreImportance)
                .reversed())
            .toList();
    }

    public List<MemoryEvent> queryByLocation(BlockPos pos, int radius) {
        if (this.memorySystem == null || pos == null) {
            return List.of();
        }
        int resolvedRadius = radius <= 0 ? LOCATION_QUERY_RADIUS : radius;
        return this.memorySystem.queryByArea(pos, resolvedRadius);
    }

    public List<MemoryEvent> queryRecent(int maxAgeTicks) {
        if (this.memorySystem == null) {
            return List.of();
        }
        long latestTick = latestTick();
        long ageWindow = maxAgeTicks <= 0 ? RECENT_MEMORY_TICKS : maxAgeTicks;
        return this.memorySystem.snapshot().stream()
            .filter(event -> latestTick - event.gameTime() <= ageWindow)
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .toList();
    }

    public List<MemoryEvent> queryByType(MemoryEventType type, int maxResults) {
        if (this.memorySystem == null || type == null) {
            return List.of();
        }
        return this.memorySystem.snapshot().stream()
            .filter(event -> event.type() == type)
            .sorted(Comparator.comparingDouble(this::scoreImportance).reversed())
            .limit(resolveLimit(maxResults))
            .toList();
    }

    public String summarizeMemories(List<MemoryEvent> events) {
        if (events == null || events.isEmpty()) {
            return "";
        }
        String summary = events.stream()
            .filter(event -> event != null && event.summary() != null && !event.summary().isBlank())
            .sorted(Comparator.comparingDouble(this::scoreImportance).reversed())
            .map(this::summarizeEvent)
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
        if (summary.length() <= MAX_SUMMARY_LENGTH) {
            return summary;
        }
        return summary.substring(0, MAX_SUMMARY_LENGTH).trim();
    }

    public List<MemoryEvent> queryEmotionalMemories(EmotionState emotion) {
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        List<MemoryEvent> recent = queryRecent((int) RECENT_MEMORY_TICKS);
        if (this.emotionalMemory == null) {
            return recent.stream()
                .filter(event -> normalize(event.summary()).contains(resolvedEmotion.name().toLowerCase(Locale.ROOT)))
                .toList();
        }
        return recent.stream()
            .filter(event -> event.position() != null)
            .filter(event -> this.emotionalMemory.getEmotionalAssociation(event.position()) == resolvedEmotion)
            .toList();
    }

    public List<MemoryEvent> queryPlayerRelated(String playerName) {
        if (this.memorySystem == null) {
            return List.of();
        }
        String normalizedPlayer = normalize(playerName);
        return this.memorySystem.snapshot().stream()
            .filter(event -> event.type() == MemoryEventType.RELATIONSHIP_CHANGE || event.type() == MemoryEventType.PLAYER_ACTION || event.type() == MemoryEventType.COMMAND)
            .filter(event -> normalizedPlayer.isBlank() || normalize(event.summary()).contains(normalizedPlayer))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .toList();
    }

    public double scoreImportance(MemoryEvent event) {
        if (event == null) {
            return 0.0D;
        }
        double base = switch (event.type()) {
            case COMBAT, HAZARD -> COMBAT_IMPORTANCE;
            case EXPLORE, POINT_OF_INTEREST, BUILD -> DISCOVERY_IMPORTANCE;
            default -> ROUTINE_IMPORTANCE;
        };
        double eventWeight = Math.max(0.0D, Math.min(1.0D, event.importance() / 10.0D));
        double recency = 1.0D - Math.min(1.0D, Math.max(0L, latestTick() - event.gameTime()) / (double) RECENT_MEMORY_TICKS);
        return Math.max(0.0D, Math.min(1.0D, base * 0.5D + eventWeight * 0.3D + recency * 0.2D));
    }

    public Optional<MemoryEvent> selectBestMemory(List<MemoryEvent> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            return Optional.empty();
        }
        long latestTick = latestTick();
        return candidates.stream()
            .filter(event -> event != null)
            .filter(event -> !this.recentlyMentionedMemoryIds.contains(memoryId(event)) || latestTick - event.gameTime() >= RECENT_MENTION_COOLDOWN_TICKS)
            .max(Comparator.comparingDouble(this::scoreImportance));
    }

    public String generateMemoryReference(MemoryEvent memory) {
        if (memory == null) {
            return getMemoryFallback();
        }
        rememberMention(memory);
        return MEMORY_REFERENCE_PREFIX + memory.type().name().toLowerCase(Locale.ROOT);
    }

    public String buildMemoryPromptSection(List<MemoryEvent> memories) {
        String summary = summarizeMemories(memories == null ? List.of() : memories.stream().limit(MAX_MEMORY_PROMPT_ENTRIES).toList());
        return summary.isBlank() ? "" : MEMORY_PROMPT_PREFIX + summary;
    }

    public Optional<String> recallBiomeMemory(String biomeId) {
        String normalized = normalize(biomeId);
        return queryRelevantMemories(normalized, DEFAULT_MAX_RESULTS).stream()
            .filter(event -> normalize(event.summary()).contains(normalized))
            .findFirst()
            .map(event -> MEMORY_REFERENCE_PREFIX + "biome:" + normalized);
    }

    public Optional<String> recallCombatMemory(String enemyType) {
        String normalized = normalize(enemyType);
        return queryByType(MemoryEventType.COMBAT, DEFAULT_MAX_RESULTS).stream()
            .filter(event -> normalize(event.summary()).contains(normalized))
            .findFirst()
            .map(event -> MEMORY_REFERENCE_PREFIX + "combat:" + normalized);
    }

    public Optional<String> recallPlayerHabit(String habitKey) {
        if (this.habitProfile == null) {
            return Optional.empty();
        }
        String normalized = normalize(habitKey);
        if (normalized.isBlank()) {
            return Optional.empty();
        }
        return this.habitProfile.getPreferredActivities().stream()
            .map(this::normalize)
            .filter(activity -> activity.contains(normalized) || normalized.contains(activity))
            .findFirst()
            .map(activity -> MEMORY_REFERENCE_PREFIX + "habit:" + activity);
    }

    public boolean canMentionMemory(long currentTick) {
        return currentTick - this.lastMemoryMentionTick >= MEMORY_MENTION_COOLDOWN_TICKS;
    }

    public String getMemoryFallback() {
        return MEMORY_FALLBACK_CODE;
    }

    public List<MemoryEvent> queryTeachingMemories() {
        return this.memorySystem == null ? List.of() : this.memorySystem.findTeachings("");
    }

    public Optional<String> applyTeachingInDialogue(String situation) {
        String normalized = normalize(situation);
        return queryTeachingMemories().stream()
            .filter(event -> normalized.isBlank() || normalize(event.summary()).contains(normalized))
            .findFirst()
            .map(event -> MEMORY_REFERENCE_PREFIX + "teaching:" + extractTeachingTopic(event.summary()));
    }

    public Optional<String> applyPreferenceMemory(String itemId) {
        if (this.preferenceModel == null) {
            return Optional.empty();
        }
        String normalized = normalize(itemId);
        if (normalized.isBlank()) {
            return Optional.empty();
        }
        return List.of(
                this.preferenceModel.snapshot().gatherPreference(),
                this.preferenceModel.snapshot().farmingPreference(),
                this.preferenceModel.snapshot().explorationPreference()
            ).stream()
            .map(this::normalize)
            .filter(preference -> !preference.isBlank() && (preference.contains(normalized) || normalized.contains(preference)))
            .findFirst()
            .map(preference -> MEMORY_REFERENCE_PREFIX + "preference:" + preference);
    }

    public Optional<String> recallNearbyPoi(BlockPos pos) {
        if (this.memorySystem == null || pos == null) {
            return Optional.empty();
        }
        return this.memorySystem.snapshotPointsOfInterest().stream()
            .filter(poi -> poi.position() != null && poi.position().isWithinDistance(pos, POI_RECALL_RADIUS))
            .sorted(Comparator.comparingDouble((PointOfInterestMemory poi) -> poi.position().getSquaredDistance(pos))
                .thenComparing(Comparator.comparingLong(PointOfInterestMemory::lastSeenGameTime).reversed()))
            .findFirst()
            .map(poi -> MEMORY_REFERENCE_PREFIX + "poi:" + normalize(poi.kind()));
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putLong(NBT_LAST_MENTION_TICK, this.lastMemoryMentionTick);
        NbtCompound recent = new NbtCompound();
        int index = 0;
        for (String id : this.recentlyMentionedMemoryIds) {
            recent.putString("id_" + index++, id);
        }
        nbt.put(NBT_RECENT_MEMORY_IDS, recent);
    }

    public void readNbt(NbtCompound nbt) {
        this.lastMemoryMentionTick = nbt == null ? Long.MIN_VALUE : nbt.getLong(NBT_LAST_MENTION_TICK);
        this.recentlyMentionedMemoryIds.clear();
        if (nbt == null || !nbt.contains(NBT_RECENT_MEMORY_IDS)) {
            return;
        }
        NbtCompound recent = nbt.getCompound(NBT_RECENT_MEMORY_IDS);
        List<String> orderedKeys = recent.getKeys().stream().sorted().toList();
        for (String key : orderedKeys) {
            String id = recent.getString(key);
            if (!id.isBlank()) {
                this.recentlyMentionedMemoryIds.addLast(id);
            }
        }
    }

    private int resolveLimit(int maxResults) {
        return maxResults <= 0 ? DEFAULT_MAX_RESULTS : maxResults;
    }

    private double relevanceScore(MemoryEvent event, String normalizedContext) {
        String summary = event == null ? "" : normalize(event.summary());
        if (summary.isBlank() || normalizedContext.isBlank()) {
            return 0.0D;
        }
        String[] tokens = normalizedContext.split("\\s+");
        int matches = 0;
        for (String token : tokens) {
            if (!token.isBlank() && summary.contains(token)) {
                matches++;
            }
        }
        return tokens.length == 0 ? 0.0D : matches / (double) tokens.length;
    }

    private String summarizeEvent(MemoryEvent event) {
        String summary = event == null || event.summary() == null ? "" : event.summary().trim();
        if (summary.isBlank()) {
            return event == null ? "" : event.type().name().toLowerCase(Locale.ROOT);
        }
        if (summary.length() <= 80) {
            return summary;
        }
        return summary.substring(0, 80).trim();
    }

    private long latestTick() {
        return this.memorySystem == null
            ? 0L
            : this.memorySystem.snapshot().stream().mapToLong(MemoryEvent::gameTime).max().orElse(0L);
    }

    private void rememberMention(MemoryEvent event) {
        this.lastMemoryMentionTick = Math.max(this.lastMemoryMentionTick, Math.max(latestTick(), event.gameTime()));
        String id = memoryId(event);
        this.recentlyMentionedMemoryIds.remove(id);
        this.recentlyMentionedMemoryIds.addLast(id);
        while (this.recentlyMentionedMemoryIds.size() > MAX_RECENTLY_MENTIONED_IDS) {
            this.recentlyMentionedMemoryIds.removeFirst();
        }
    }

    private String memoryId(MemoryEvent event) {
        if (event == null) {
            return "";
        }
        return event.type().name() + ":" + event.gameTime() + ":" + normalize(event.summary());
    }

    private String extractTeachingTopic(String summary) {
        String normalized = normalize(summary);
        int separator = normalized.indexOf('=');
        if (separator <= 0) {
            return normalized.isBlank() ? "general" : normalized;
        }
        String prefix = normalized.substring(0, separator);
        int marker = prefix.lastIndexOf(':');
        return marker >= 0 ? prefix.substring(marker + 1) : prefix;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
