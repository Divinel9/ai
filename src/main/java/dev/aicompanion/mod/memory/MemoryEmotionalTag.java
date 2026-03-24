package dev.aicompanion.mod.memory;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class MemoryEmotionalTag {
    private static final Map<String, EmotionType> KEYWORD_EMOTION_MAP = new HashMap<>();

    static {
        KEYWORD_EMOTION_MAP.put("died", EmotionType.SCARY);
        KEYWORD_EMOTION_MAP.put("death", EmotionType.SCARY);
        KEYWORD_EMOTION_MAP.put("killed", EmotionType.SCARY);
        KEYWORD_EMOTION_MAP.put("creeper", EmotionType.SCARY);
        KEYWORD_EMOTION_MAP.put("explosion", EmotionType.SCARY);
        KEYWORD_EMOTION_MAP.put("lava", EmotionType.SCARY);
        KEYWORD_EMOTION_MAP.put("lost", EmotionType.SAD);
        KEYWORD_EMOTION_MAP.put("failed", EmotionType.SAD);
        KEYWORD_EMOTION_MAP.put("broke", EmotionType.SAD);
        KEYWORD_EMOTION_MAP.put("diamond", EmotionType.HAPPY);
        KEYWORD_EMOTION_MAP.put("found", EmotionType.HAPPY);
        KEYWORD_EMOTION_MAP.put("crafted", EmotionType.PROUD);
        KEYWORD_EMOTION_MAP.put("built", EmotionType.PROUD);
        KEYWORD_EMOTION_MAP.put("defeated", EmotionType.PROUD);
        KEYWORD_EMOTION_MAP.put("victory", EmotionType.PROUD);
        KEYWORD_EMOTION_MAP.put("completed", EmotionType.PROUD);
        KEYWORD_EMOTION_MAP.put("helped", EmotionType.HAPPY);
        KEYWORD_EMOTION_MAP.put("danger", EmotionType.SCARY);
        KEYWORD_EMOTION_MAP.put("attack", EmotionType.SCARY);
        KEYWORD_EMOTION_MAP.put("skeleton", EmotionType.SCARY);
        KEYWORD_EMOTION_MAP.put("zombie", EmotionType.SCARY);
        KEYWORD_EMOTION_MAP.put("discover", EmotionType.CURIOUS);
        KEYWORD_EMOTION_MAP.put("explored", EmotionType.CURIOUS);
        KEYWORD_EMOTION_MAP.put("new", EmotionType.CURIOUS);
        KEYWORD_EMOTION_MAP.put("strange", EmotionType.CURIOUS);
    }

    private final Map<String, EmotionType> taggedMemories = new HashMap<>();

    public EmotionType tagMemory(MemoryEvent event) {
        try {
            EmotionType typeFromEvent = inferFromEventType(event.type());
            EmotionType typeFromKeyword = inferFromKeywords(event.summary());
            EmotionType chosen = typeFromKeyword != EmotionType.NEUTRAL ? typeFromKeyword : typeFromEvent;
            taggedMemories.put(buildKey(event), chosen);
            return chosen;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryEmotionalTag.tagMemory failed: {}", e.getMessage());
            return EmotionType.NEUTRAL;
        }
    }

    public EmotionType getTag(MemoryEvent event) {
        try {
            return taggedMemories.getOrDefault(buildKey(event), EmotionType.NEUTRAL);
        } catch (Exception e) {
            return EmotionType.NEUTRAL;
        }
    }

    public List<MemoryEvent> retrieveByEmotion(List<MemoryEvent> memories, EmotionType emotion) {
        try {
            List<MemoryEvent> result = new ArrayList<>();
            for (MemoryEvent event : memories) {
                EmotionType tag = taggedMemories.getOrDefault(buildKey(event), inferFromEventType(event.type()));
                if (tag == emotion) {
                    result.add(event);
                }
            }
            return result;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryEmotionalTag.retrieveByEmotion failed: {}", e.getMessage());
            return List.of();
        }
    }

    public Map<EmotionType, Integer> getEmotionDistribution(List<MemoryEvent> memories) {
        try {
            Map<EmotionType, Integer> dist = new EnumMap<>(EmotionType.class);
            for (EmotionType type : EmotionType.values()) {
                dist.put(type, 0);
            }
            for (MemoryEvent event : memories) {
                EmotionType tag = taggedMemories.getOrDefault(buildKey(event), inferFromEventType(event.type()));
                dist.merge(tag, 1, Integer::sum);
            }
            return dist;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryEmotionalTag.getEmotionDistribution failed: {}", e.getMessage());
            return Collections.emptyMap();
        }
    }

    private EmotionType inferFromEventType(MemoryEventType type) {
        return switch (type) {
            case COMBAT, HAZARD -> EmotionType.SCARY;
            case BUILD -> EmotionType.PROUD;
            case EXPLORE -> EmotionType.CURIOUS;
            case GATHER -> EmotionType.HAPPY;
            default -> EmotionType.NEUTRAL;
        };
    }

    private EmotionType inferFromKeywords(String summary) {
        if (summary == null || summary.isBlank()) {
            return EmotionType.NEUTRAL;
        }
        String lower = summary.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, EmotionType> entry : KEYWORD_EMOTION_MAP.entrySet()) {
            if (lower.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return EmotionType.NEUTRAL;
    }

    private String buildKey(MemoryEvent event) {
        return event.type().name() + ":" + event.gameTime() + ":" + event.summary().hashCode();
    }

    public enum EmotionType {
        HAPPY, SAD, SCARY, PROUD, CURIOUS, NEUTRAL
    }
}
