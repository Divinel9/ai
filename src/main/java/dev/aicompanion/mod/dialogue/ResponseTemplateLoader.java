package dev.aicompanion.mod.dialogue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 외부 JSON 파일에서 응답 템플릿을 로드합니다.
 * 하드코딩된 한국어 응답 문자열 대신 이 클래스를 사용합니다.
 *
 * 감정/관계 상태별 변형을 지원하며, 랜덤으로 선택하여 반복을 방지합니다.
 */
public final class ResponseTemplateLoader {
    private static final String RESOURCE_PATH = "/assets/ai-companion/responses.json";
    private static final int TRUST_CASUAL_THRESHOLD = 60;
    private static final int TRUST_FRIENDLY_THRESHOLD = 80;
    private static final Map<String, List<String>> TEMPLATES = new ConcurrentHashMap<>();
    private static final Random RANDOM = new Random();
    private static boolean loaded = false;

    private ResponseTemplateLoader() {}

    public static synchronized void ensureLoaded() {
        if (loaded) return;
        try (InputStream is = ResponseTemplateLoader.class.getResourceAsStream(RESOURCE_PATH)) {
            if (is == null) {
                AiCompanionMod.LOGGER.warn("ResponseTemplateLoader: {} not found, using fallbacks", RESOURCE_PATH);
                loaded = true;
                return;
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(is, StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : root.keySet()) {
                JsonArray arr = root.getAsJsonArray(key);
                List<String> variants = new ArrayList<>();
                for (int i = 0; i < arr.size(); i++) {
                    variants.add(arr.get(i).getAsString());
                }
                TEMPLATES.put(key, List.copyOf(variants));
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("ResponseTemplateLoader: failed to load responses", e);
        }
        loaded = true;
    }

    /**
     * 키에 해당하는 응답 변형 중 하나를 랜덤으로 반환합니다.
     * 키가 없으면 fallback을 반환합니다.
     */
    public static String get(String key, String fallback) {
        ensureLoaded();
        List<String> variants = TEMPLATES.get(key);
        if (variants == null || variants.isEmpty()) {
            return fallback;
        }
        return variants.get(RANDOM.nextInt(variants.size()));
    }

    /**
     * 키에 해당하는 첫 번째 응답을 반환합니다 (결정적 — 테스트용).
     */
    public static String getFirst(String key, String fallback) {
        ensureLoaded();
        List<String> variants = TEMPLATES.get(key);
        if (variants == null || variants.isEmpty()) {
            return fallback;
        }
        return variants.getFirst();
    }

    public static String getWithEmotion(String key, String fallback, EmotionState emotion) {
        String baseKey = key == null ? "" : key;
        if (emotion != null) {
            String emotionKey = baseKey + "." + emotion.name().toLowerCase(Locale.ROOT);
            if (hasKey(emotionKey)) {
                return get(emotionKey, fallback);
            }
        }
        return get(baseKey, fallback);
    }

    public static String getWithRelation(String key, String fallback, int trustLevel) {
        String baseKey = key == null ? "" : key;
        String suffix = trustLevel >= TRUST_FRIENDLY_THRESHOLD
            ? "friendly"
            : trustLevel >= TRUST_CASUAL_THRESHOLD ? "casual" : "formal";
        String relationKey = baseKey + "." + suffix;
        if (hasKey(relationKey)) {
            return get(relationKey, fallback);
        }
        return get(baseKey, fallback);
    }

    public static String getWithStyle(String key, String fallback, SocialStyle style) {
        String baseKey = key == null ? "" : key;
        if (style != null) {
            String styleKey = baseKey + "." + style.promptKey();
            if (hasKey(styleKey)) {
                return get(styleKey, fallback);
            }
        }
        return get(baseKey, fallback);
    }

    public static synchronized void reload() {
        TEMPLATES.clear();
        loaded = false;
        ensureLoaded();
    }

    public static boolean hasKey(String key) {
        ensureLoaded();
        List<String> variants = TEMPLATES.get(key);
        return variants != null && !variants.isEmpty();
    }

    public static List<String> getAll(String key) {
        ensureLoaded();
        List<String> variants = TEMPLATES.get(key);
        return variants == null ? List.of() : List.copyOf(variants);
    }

    public static int variantCount(String key) {
        return getAll(key).size();
    }

    public static String getAvoidingRecent(String key, String fallback, String lastUsed) {
        ensureLoaded();
        List<String> variants = TEMPLATES.get(key);
        if (variants == null || variants.isEmpty()) {
            return fallback;
        }
        if (variants.size() == 1 || lastUsed == null || lastUsed.isBlank()) {
            return variants.get(RANDOM.nextInt(variants.size()));
        }
        List<String> filtered = variants.stream()
            .filter(variant -> !lastUsed.equals(variant))
            .toList();
        if (filtered.isEmpty()) {
            return variants.get(RANDOM.nextInt(variants.size()));
        }
        return filtered.get(RANDOM.nextInt(filtered.size()));
    }
}
