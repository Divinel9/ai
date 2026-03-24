package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public final class HumorInjector {
    static final double HUMOR_CHANCE = 0.1D;
    static final String STATUS_HUMOR = "dialogue:humor:joke";
    static final String CATEGORY_PREFIX = "dialogue:humor:";
    static final String[] HUMOR_CODES = {
        STATUS_HUMOR + ":v1",
        STATUS_HUMOR + ":v2",
        STATUS_HUMOR + ":v3",
        STATUS_HUMOR + ":v4",
        STATUS_HUMOR + ":v5"
    };
    static final double SELF_DEPRECATING_CHANCE = 0.15D;
    static final double CALLBACK_CHANCE = 0.08D;
    static final int TEASING_TRUST_THRESHOLD = 70;
    static final double TEASING_CHANCE = 0.1D;
    static final double HAPPY_HUMOR_BOOST = 2.0D;
    static final double BORED_HUMOR_BOOST = 1.5D;
    static final long HUMOR_COOLDOWN_TICKS = 3600L;
    static final int MAX_RECENT_HUMOR = 10;
    private static final String TEMPLATE_HUMOR_WORDPLAY = "humor_wordplay";
    private static final String TEMPLATE_HUMOR_CALLBACK = "humor_callback";
    private static final String TEMPLATE_HUMOR_TEASING = "humor_teasing";
    private static final String TEMPLATE_HUMOR_IDLE = "humor_idle";
    private static final String TEMPLATE_HUMOR_MINING = "humor_mining";
    private static final String TEMPLATE_HUMOR_COMBAT = "humor_combat";
    private static final String TEMPLATE_HUMOR_SELF_DEPRECATING = "humor_self_deprecating";
    private static final String SITUATION_COMBAT = "combat";
    private static final String SITUATION_MINING = "mining";
    private static final String SITUATION_DIG = "dig";
    private static final String SITUATION_IDLE = "idle";
    private static final String SITUATION_GREET = "greet";
    private static final String SITUATION_FAIL = "fail";
    private static final String SITUATION_ABORT = "abort";
    private static final String HUMOR_JOINER = " ";
    private long lastHumorTick = Long.MIN_VALUE;
    private double externalHumorChance = Double.NaN;
    private final Deque<String> recentHumorOrder = new ArrayDeque<>();
    private final Set<String> recentHumorCodes = new LinkedHashSet<>();

    public HumorInjector() {
    }

    public static boolean shouldInjectHumor(Random random) {
        Random safeRandom = random == null ? new Random(0L) : random;
        return safeRandom.nextDouble() < HUMOR_CHANCE;
    }

    public static String selectHumorCode(Random random) {
        Random safeRandom = random == null ? new Random(0L) : random;
        return HUMOR_CODES[safeRandom.nextInt(HUMOR_CODES.length)];
    }

    public static boolean isAppropriate(boolean inCombat, boolean isDangerous) {
        return !inCombat && !isDangerous;
    }

    public String selectSituationalHumor(String situationCode) {
        String normalized = normalizeSituation(situationCode);
        if (normalized.contains(SITUATION_COMBAT)) {
            return ResponseTemplateLoader.get(TEMPLATE_HUMOR_COMBAT, "");
        }
        if (normalized.contains(SITUATION_MINING) || normalized.contains(SITUATION_DIG)) {
            return ResponseTemplateLoader.get(TEMPLATE_HUMOR_MINING, "");
        }
        if (normalized.contains(SITUATION_IDLE) || normalized.contains(SITUATION_GREET)) {
            return ResponseTemplateLoader.get(TEMPLATE_HUMOR_IDLE, "");
        }
        return ResponseTemplateLoader.get(TEMPLATE_HUMOR_WORDPLAY, "");
    }

    public String selectSelfDeprecatingHumor(String failureContext) {
        String normalized = normalizeSituation(failureContext);
        if (!normalized.contains(SITUATION_FAIL) && !normalized.contains(SITUATION_ABORT) && !normalized.contains(SITUATION_COMBAT)) {
            return "";
        }
        return ResponseTemplateLoader.get(TEMPLATE_HUMOR_SELF_DEPRECATING, "");
    }

    public java.util.Optional<String> selectCallbackHumor(List<String> recentTopics) {
        if (recentTopics == null || recentTopics.stream().noneMatch(topic -> topic != null && !topic.isBlank())) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.of(ResponseTemplateLoader.get(TEMPLATE_HUMOR_CALLBACK, ""))
            .filter(value -> !value.isBlank());
    }

    public java.util.Optional<String> selectTeasingHumor(int trustLevel) {
        if (trustLevel < TEASING_TRUST_THRESHOLD) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.of(ResponseTemplateLoader.get(TEMPLATE_HUMOR_TEASING, ""))
            .filter(value -> !value.isBlank());
    }

    public boolean isAppropriateForEmotion(EmotionState emotion) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        return resolved != EmotionState.SAD && resolved != EmotionState.AFRAID;
    }

    public double adjustHumorChanceForStyle(double baseChance, SocialStyle style) {
        double resolvedBase = Double.isNaN(this.externalHumorChance)
            ? Math.max(0.0D, baseChance)
            : Math.max(0.0D, this.externalHumorChance);
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        return switch (resolvedStyle) {
            case PLAYFUL -> resolvedBase * 3.0D;
            case FAITHFUL -> resolvedBase * 0.5D;
            case QUIET -> 0.0D;
            case FREEBIRD -> resolvedBase * 2.0D;
            case ADAPTIVE -> resolvedBase;
        };
    }

    public boolean canInjectHumor(long currentTick) {
        if (this.lastHumorTick == Long.MIN_VALUE) {
            return true;
        }
        return currentTick - this.lastHumorTick >= HUMOR_COOLDOWN_TICKS;
    }

    public void applyDialogueBehavior(SocialStyleDialogueIntegrator.DialogueBehavior behavior) {
        this.externalHumorChance = behavior == null ? Double.NaN : Math.max(0.0D, behavior.humorChance());
    }

    public String inject(
        String response,
        EmotionState emotion,
        SocialStyle style,
        int trustLevel,
        String situationCode,
        long currentTick
    ) {
        return inject(response, emotion, style, trustLevel, situationCode, currentTick, List.of());
    }

    public String inject(
        String response,
        EmotionState emotion,
        SocialStyle style,
        int trustLevel,
        String situationCode,
        long currentTick,
        List<String> recentTopics
    ) {
        String baseResponse = response == null ? "" : response.trim();
        if (!canInjectHumor(currentTick) || !isAppropriateForEmotion(emotion)) {
            return baseResponse;
        }

        Random random = new Random(seedFor(baseResponse, situationCode, currentTick, trustLevel));
        double humorChance = adjustHumorChanceForStyle(HUMOR_CHANCE * emotionMultiplier(emotion), style);
        if (humorChance <= 0.0D || random.nextDouble() >= humorChance) {
            return baseResponse;
        }

        HumorSelection selection = chooseHumor(random, trustLevel, situationCode, recentTopics);
        if (selection == null || selection.code().isBlank() || selection.text().isBlank() || isRecent(selection.code())) {
            return baseResponse;
        }
        remember(selection.code(), currentTick);
        if (baseResponse.isBlank()) {
            return selection.text();
        }
        return baseResponse + HUMOR_JOINER + selection.text();
    }

    private HumorSelection chooseHumor(Random random, int trustLevel, String situationCode, List<String> recentTopics) {
        List<HumorSelection> candidates = new ArrayList<>();
        java.util.Optional<String> callback = selectCallbackHumor(recentTopics);
        if (callback.isPresent() && random.nextDouble() < CALLBACK_CHANCE) {
            candidates.add(new HumorSelection(HumorCategory.CALLBACK.code(), callback.get()));
        }
        java.util.Optional<String> teasing = selectTeasingHumor(trustLevel);
        if (teasing.isPresent() && random.nextDouble() < TEASING_CHANCE) {
            candidates.add(new HumorSelection(HumorCategory.TEASING.code(), teasing.get()));
        }
        String selfDeprecating = selectSelfDeprecatingHumor(situationCode);
        if (!selfDeprecating.isBlank() && random.nextDouble() < SELF_DEPRECATING_CHANCE) {
            candidates.add(new HumorSelection(HumorCategory.SELF_DEPRECATING.code(), selfDeprecating));
        }
        String situational = selectSituationalHumor(situationCode);
        if (!situational.isBlank()) {
            candidates.add(new HumorSelection(HumorCategory.SITUATIONAL.code() + ":" + normalizeSituation(situationCode), situational));
        }
        String wordplay = ResponseTemplateLoader.get(TEMPLATE_HUMOR_WORDPLAY, "");
        if (!wordplay.isBlank()) {
            candidates.add(new HumorSelection(HumorCategory.WORDPLAY.code(), wordplay));
        }
        if (candidates.isEmpty()) {
            return null;
        }
        return candidates.get(random.nextInt(candidates.size()));
    }

    private double emotionMultiplier(EmotionState emotion) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        return switch (resolved) {
            case HAPPY, EXCITED -> HAPPY_HUMOR_BOOST;
            case BORED -> BORED_HUMOR_BOOST;
            default -> 1.0D;
        };
    }

    private boolean isRecent(String humorCode) {
        return this.recentHumorCodes.contains(humorCode);
    }

    private void remember(String humorCode, long currentTick) {
        this.lastHumorTick = currentTick;
        this.recentHumorCodes.remove(humorCode);
        this.recentHumorOrder.remove(humorCode);
        this.recentHumorCodes.add(humorCode);
        this.recentHumorOrder.addLast(humorCode);
        while (this.recentHumorOrder.size() > MAX_RECENT_HUMOR) {
            String removed = this.recentHumorOrder.removeFirst();
            this.recentHumorCodes.remove(removed);
        }
    }

    private long seedFor(String response, String situationCode, long currentTick, int trustLevel) {
        long seed = 17L;
        seed = seed * 31L + (response == null ? 0L : response.hashCode());
        seed = seed * 31L + (situationCode == null ? 0L : situationCode.hashCode());
        seed = seed * 31L + trustLevel;
        seed = seed * 31L + (currentTick / 20L);
        return seed;
    }

    private String normalizeSituation(String situationCode) {
        return situationCode == null ? "" : situationCode.trim().toLowerCase();
    }

    public enum HumorCategory {
        WORDPLAY("wordplay"),
        SITUATIONAL("situational"),
        SELF_DEPRECATING("self_deprecating"),
        CALLBACK("callback"),
        TEASING("teasing");

        private final String code;

        HumorCategory(String suffix) {
            this.code = CATEGORY_PREFIX + suffix;
        }

        public String code() {
            return this.code;
        }
    }

    private record HumorSelection(String code, String text) {
    }
}
