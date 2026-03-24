package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

public final class TeachingAcknowledger {
    public static final String TEACHING_DETECT_CODE = "teaching.detect";
    public static final String TEACHING_ACK_CODE = "teaching.acknowledge";
    public static final String TEACHING_MEMORY_TYPE = "teaching";
    public static final int MAX_CONTENT_LENGTH = 200;
    public static final int MAX_MASTERY = 5;
    private static final String DEFAULT_TOPIC = "general";
    private static final String NBT_TOPIC_MASTERY = "TeachingTopicMastery";
    private static final String TEACHING_CONFLICT_KEY = "teaching.conflict";
    private static final String TEACHING_ALREADY_KNOWN_KEY = "teaching.already_known";
    private static final String TEACHING_REQUEST_KEY = "teaching.request";
    private static final String TEACHING_APPLIED_KEY = "teaching.applied";
    private static final String TEACHING_ACKNOWLEDGED_FALLBACK = "teaching_acknowledged";
    private static final String TEACHING_CONFLICT_FALLBACK = "teaching_conflict";
    private static final String TEACHING_MASTERY_FALLBACK = "teaching_mastery";

    private final Map<String, Integer> topicMastery = new LinkedHashMap<>();
    private final TargetReferenceParser targetReferenceParser = new TargetReferenceParser();
    private CompanionEntity companion;
    private MemorySystem memorySystem;

    public TeachingAcknowledger() {
    }

    public TeachingAcknowledger(CompanionEntity companion) {
        bind(companion);
    }

    public TeachingAcknowledger bind(CompanionEntity companion) {
        this.companion = companion;
        this.memorySystem = companion == null ? null : companion.getMemorySystem();
        return this;
    }

    public boolean detectTeaching(String playerMessage) {
        String normalized = normalize(playerMessage);
        return !normalized.isBlank() && RegistryLexicon.matchesTeaching(normalized);
    }

    public String parseTeachingTopic(String message) {
        String normalized = normalize(message);
        if (normalized.isBlank()) {
            return DEFAULT_TOPIC;
        }
        TargetReferenceParser.TargetReference targetReference = this.targetReferenceParser.parseTarget(normalized);
        if (targetReference != null && !targetReference.value().isBlank()) {
            return sanitizeTopic(targetReference.value());
        }
        if (RegistryLexicon.matchesTargetZombie(normalized)) {
            return "zombie";
        }
        if (RegistryLexicon.matchesMineTargetBlock(normalized) || RegistryLexicon.matchesTargetBlock(normalized)) {
            return "block";
        }
        if (RegistryLexicon.matchesDangerContext(normalized)) {
            return "danger";
        }
        if (RegistryLexicon.matchesCombatPriority(normalized)
            || RegistryLexicon.matchesCombatMisc(normalized)
            || RegistryLexicon.matchesCombatStyle(normalized)
            || RegistryLexicon.matchesImplicitCombat(normalized)) {
            return "combat";
        }
        if (RegistryLexicon.matchesCraftAction(normalized) || RegistryLexicon.matchesCraftRecipe(normalized)) {
            return "craft";
        }
        if (RegistryLexicon.matchesPrepareFarmland(normalized)
            || RegistryLexicon.matchesCheckFarm(normalized)
            || RegistryLexicon.matchesFarmLocation(normalized)) {
            return "farming";
        }
        if (RegistryLexicon.matchesAnimalInteract(normalized)
            || RegistryLexicon.matchesFeedAnimals(normalized)
            || RegistryLexicon.matchesAnimalBreed(normalized)
            || RegistryLexicon.matchesAnimalHunt(normalized)) {
            return "animal";
        }
        if (RegistryLexicon.matchesTrade(normalized) || RegistryLexicon.matchesOpenTrade(normalized)) {
            return "trade";
        }
        if (RegistryLexicon.matchesPlaceUtility(normalized)) {
            return "utility";
        }
        if (RegistryLexicon.matchesResourceBudgetItem(normalized)
            || RegistryLexicon.matchesResourceBudgetTrigger(normalized)
            || RegistryLexicon.matchesResourceAreaSearch(normalized)
            || RegistryLexicon.matchesMineLocation(normalized)) {
            return "resource";
        }
        return DEFAULT_TOPIC;
    }

    public String parseTeachingContent(String message, String topic) {
        String normalized = normalize(message);
        if (normalized.isBlank()) {
            return "";
        }
        String sanitizedTopic = sanitizeTopic(topic);
        String content = normalized;
        if (!sanitizedTopic.isBlank()) {
            content = content.replace(sanitizedTopic, "").trim();
        }
        if (content.length() > MAX_CONTENT_LENGTH) {
            content = content.substring(0, MAX_CONTENT_LENGTH).trim();
        }
        return content;
    }

    public String generateAcknowledgment(String topic, SocialStyle style) {
        String normalizedTopic = sanitizeTopic(topic);
        if (masteryLevel(normalizedTopic) >= MAX_MASTERY) {
            return ResponseTemplateLoader.get(
                TEACHING_ALREADY_KNOWN_KEY,
                ResponseTemplateLoader.get(TEACHING_MASTERY_FALLBACK, "dialogue:teaching:already_known:" + normalizedTopic)
            );
        }
        return ResponseTemplateLoader.getWithStyle(
            TEACHING_ACK_CODE,
            ResponseTemplateLoader.get(TEACHING_ACKNOWLEDGED_FALLBACK, "dialogue:teaching:ack:" + normalizedTopic),
            style == null ? SocialStyle.ADAPTIVE : style
        );
    }

    public void storeTeaching(String topic, String content, MemorySystem memory) {
        storeTeaching(topic, content, memory, "", 0L, BlockPos.ORIGIN);
    }

    public void storeTeaching(String topic, String content, MemorySystem memory, String playerName, long gameTime, BlockPos position) {
        MemorySystem resolvedMemory = memory == null ? this.memorySystem : memory;
        if (resolvedMemory == null) {
            return;
        }
        String normalizedTopic = sanitizeTopic(topic);
        String normalizedContent = sanitizeContent(content);
        String normalizedTeacher = sanitizeTopic(playerName);
        long resolvedGameTime = gameTime > 0L
            ? gameTime
            : this.companion == null || this.companion.getWorld() == null ? 1L : Math.max(1L, this.companion.getWorld().getTime());
        BlockPos resolvedPos = position == null
            ? this.companion == null ? BlockPos.ORIGIN : this.companion.getBlockPos()
            : position;
        resolvedMemory.storeTeaching(
            new MemorySystem.TeachingEntry(
                normalizedTopic,
                normalizedTeacher.isBlank()
                    ? normalizedContent
                    : normalizedContent + ":teacher=" + normalizedTeacher + ":time=" + resolvedGameTime,
                resolvedPos,
                resolvedGameTime,
                3
            )
        );
        resolvedMemory.record(
            MemoryEventType.DEMONSTRATION,
            TEACHING_MEMORY_TYPE
                + ":topic=" + normalizedTopic
                + ":content=" + normalizedContent
                + ":teacher=" + (normalizedTeacher.isBlank() ? "player" : normalizedTeacher)
                + ":time=" + resolvedGameTime,
            3,
            resolvedGameTime,
            resolvedPos
        );
        resolvedMemory.record(
            MemoryEventType.OBSERVATION,
            TEACHING_MEMORY_TYPE + ":ack:" + normalizedTopic + ":" + normalizedContent,
            1,
            resolvedGameTime,
            resolvedPos
        );
        increaseMastery(normalizedTopic);
    }

    public boolean detectConflict(String topic, String newContent, MemorySystem memory) {
        MemorySystem resolvedMemory = memory == null ? this.memorySystem : memory;
        if (resolvedMemory == null) {
            return false;
        }
        String normalizedTopic = sanitizeTopic(topic);
        String normalizedContent = sanitizeContent(newContent);
        if (normalizedContent.isBlank()) {
            return false;
        }
        return resolvedMemory.findTeachings(normalizedTopic).stream()
            .map(MemoryEvent::summary)
            .map(this::extractTeachingContent)
            .filter(existing -> !existing.isBlank())
            .anyMatch(existing -> !existing.equals(normalizedContent));
    }

    public String confirmApplication(String topic) {
        return ResponseTemplateLoader.get(TEACHING_APPLIED_KEY, "dialogue:teaching:applied:" + sanitizeTopic(topic));
    }

    public String requestTeaching(String topic) {
        return ResponseTemplateLoader.get(TEACHING_REQUEST_KEY, "dialogue:teaching:request:" + sanitizeTopic(topic));
    }

    public String getEmotionalLearningResponse(EmotionState emotion, String topic) {
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        String fallback = "dialogue:teaching:emotion:" + resolvedEmotion.name().toLowerCase(Locale.ROOT) + ":" + sanitizeTopic(topic);
        return ResponseTemplateLoader.getWithEmotion(TEACHING_ACK_CODE, fallback, resolvedEmotion);
    }

    public String getStyledLearningResponse(SocialStyle style, String topic) {
        return ResponseTemplateLoader.getWithStyle(
            TEACHING_ACK_CODE,
            "dialogue:teaching:style:" + (style == null ? SocialStyle.ADAPTIVE : style).promptKey() + ":" + sanitizeTopic(topic),
            style == null ? SocialStyle.ADAPTIVE : style
        );
    }

    public int masteryLevel(String topic) {
        return this.topicMastery.getOrDefault(sanitizeTopic(topic), 0);
    }

    public Map<String, Integer> topicMastery() {
        return Map.copyOf(this.topicMastery);
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtCompound mastery = new NbtCompound();
        this.topicMastery.forEach((topic, level) -> mastery.putInt(topic, level));
        nbt.put(NBT_TOPIC_MASTERY, mastery);
    }

    public void readNbt(NbtCompound nbt) {
        this.topicMastery.clear();
        if (nbt == null || !nbt.contains(NBT_TOPIC_MASTERY)) {
            return;
        }
        NbtCompound mastery = nbt.getCompound(NBT_TOPIC_MASTERY);
        for (String key : mastery.getKeys()) {
            this.topicMastery.put(key, Math.max(0, Math.min(MAX_MASTERY, mastery.getInt(key))));
        }
    }

    public String acknowledgeTeaching(
        String message,
        EmotionState emotion,
        SocialStyle style,
        ServerPlayerEntity player
    ) {
        String topic = parseTeachingTopic(message);
        String content = parseTeachingContent(message, topic);
        boolean conflict = detectConflict(topic, content, this.memorySystem);
        long gameTime = this.companion == null || this.companion.getWorld() == null ? 0L : this.companion.getWorld().getTime();
        BlockPos pos = player == null ? BlockPos.ORIGIN : player.getBlockPos();
        String playerName = player == null ? "" : player.getName().getString();
        storeTeaching(topic, content, this.memorySystem, playerName, gameTime, pos);
        if (conflict) {
            return ResponseTemplateLoader.get(
                TEACHING_CONFLICT_KEY,
                ResponseTemplateLoader.get(TEACHING_CONFLICT_FALLBACK, "dialogue:teaching:conflict:" + topic)
            );
        }
        if (masteryLevel(topic) >= MAX_MASTERY) {
            return ResponseTemplateLoader.get(
                TEACHING_ALREADY_KNOWN_KEY,
                ResponseTemplateLoader.get(TEACHING_MASTERY_FALLBACK, "dialogue:teaching:already_known:" + topic)
            );
        }
        String acknowledged = generateAcknowledgment(topic, style);
        String emotional = getEmotionalLearningResponse(emotion, topic);
        if (emotional.equals(acknowledged)) {
            return acknowledged;
        }
        return acknowledged + " " + emotional;
    }

    private void increaseMastery(String topic) {
        String normalizedTopic = sanitizeTopic(topic);
        int next = Math.min(MAX_MASTERY, this.topicMastery.getOrDefault(normalizedTopic, 0) + 1);
        this.topicMastery.put(normalizedTopic, next);
    }

    private String extractTeachingContent(String summary) {
        String normalized = normalize(summary);
        if (normalized.isBlank()) {
            return "";
        }
        int equals = normalized.indexOf('=');
        if (equals >= 0 && equals + 1 < normalized.length()) {
            return sanitizeContent(normalized.substring(equals + 1));
        }
        int contentMarker = normalized.indexOf(":content=");
        if (contentMarker >= 0) {
            return sanitizeContent(normalized.substring(contentMarker + ":content=".length()));
        }
        return sanitizeContent(normalized);
    }

    private String sanitizeTopic(String topic) {
        String normalized = normalize(topic);
        return normalized.isBlank() ? DEFAULT_TOPIC : normalized.replace(' ', '_');
    }

    private String sanitizeContent(String content) {
        String normalized = normalize(content);
        if (normalized.length() > MAX_CONTENT_LENGTH) {
            return normalized.substring(0, MAX_CONTENT_LENGTH).trim();
        }
        return normalized;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
