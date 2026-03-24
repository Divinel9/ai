package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;
import net.minecraft.nbt.NbtCompound;

public final class BanterSystem {
    public static final long BANTER_COOLDOWN_TICKS = 4800L;
    public static final double BANTER_CHANCE = 0.05D;
    public static final int MAX_RECENT_BANTER = 8;
    private static final String NBT_LAST_BANTER_TICK = "dialogue_banter_last_tick";
    private static final String TEMPLATE_BANTER_MINING = "banter_mining";
    private static final String TEMPLATE_BANTER_COMBAT = "banter_combat";
    private static final String TEMPLATE_BANTER_EXPLORATION = "banter_exploration";
    private static final String TEMPLATE_BANTER_WEATHER = "banter_weather";
    private static final String TEMPLATE_BANTER_IDLE = "banter_idle";
    private static final String TEMPLATE_BANTER_HAPPY = "banter_emotion_happy";
    private static final String TEMPLATE_BANTER_BORED = "banter_emotion_bored";
    private static final String TEMPLATE_BANTER_AFRAID = "banter_emotion_afraid";
    private static final String TEMPLATE_BANTER_NIGHT = "banter_night";
    private static final String SITUATION_MINING = "mining";
    private static final String SITUATION_BUILDING = "building";
    private static final String SITUATION_GATHER = "gather";
    private static final String SITUATION_EXPLORE = "explore";
    private static final String SITUATION_COMBAT = "combat";
    private long lastBanterTick = Long.MIN_VALUE;
    private double externalBanterChance = Double.NaN;
    private final Deque<String> recentBanterCodes = new ArrayDeque<>();

    public Optional<String> tick(CompanionEntity companion, long currentTick) {
        if (companion == null || !canTrigger(currentTick)) {
            return Optional.empty();
        }
        SocialStyle style = companion.getBehaviorSettings().getSocialStyle();
        EmotionState emotion = companion.getEmotionController().getCurrent();
        String weather = companion.getPerceptionSnapshot() == null ? "" : companion.getPerceptionSnapshot().weather();
        String taskSummary = companion.getBehaviorSettings().getLastWorkCycleSummary();
        boolean night = companion.getPerceptionSnapshot() != null && companion.getPerceptionSnapshot().isNight();
        String generated = composeContextualBanter(
            emotion,
            style,
            taskSummary,
            weather,
            companion.isInCombat(),
            night,
            currentTick,
            currentTick
        );
        if (generated.isBlank()) {
            return Optional.empty();
        }
        remember(generated, currentTick);
        return Optional.of(generated);
    }

    public Optional<String> checkMiningBanter(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        String taskSummary = companion.getBehaviorSettings().getLastWorkCycleSummary();
        if (!normalize(taskSummary).contains(SITUATION_MINING) && !normalize(taskSummary).contains(SITUATION_GATHER)) {
            return Optional.empty();
        }
        return Optional.of(ResponseTemplateLoader.get(TEMPLATE_BANTER_MINING, ""))
            .filter(value -> !value.isBlank());
    }

    public Optional<String> checkCombatBanter(CompanionEntity companion) {
        if (companion == null || !companion.isInCombat()) {
            return Optional.empty();
        }
        return Optional.of(ResponseTemplateLoader.get(TEMPLATE_BANTER_COMBAT, ""))
            .filter(value -> !value.isBlank());
    }

    public Optional<String> checkExplorationBanter(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        String taskSummary = companion.getBehaviorSettings().getLastWorkCycleSummary();
        if (!normalize(taskSummary).contains(SITUATION_EXPLORE) && !normalize(taskSummary).contains("discovery")) {
            return Optional.empty();
        }
        return Optional.of(ResponseTemplateLoader.get(TEMPLATE_BANTER_EXPLORATION, ""))
            .filter(value -> !value.isBlank());
    }

    public Optional<String> checkWeatherBanter(CompanionEntity companion) {
        if (companion == null || companion.getPerceptionSnapshot() == null) {
            return Optional.empty();
        }
        String weather = normalize(companion.getPerceptionSnapshot().weather());
        if (weather.isBlank() || "clear".equals(weather)) {
            return Optional.empty();
        }
        return Optional.of(ResponseTemplateLoader.get(TEMPLATE_BANTER_WEATHER, ""))
            .filter(value -> !value.isBlank());
    }

    public Optional<String> checkIdleBanter(CompanionEntity companion) {
        if (companion == null || !companion.isIdle()) {
            return Optional.empty();
        }
        return Optional.of(ResponseTemplateLoader.get(TEMPLATE_BANTER_IDLE, ""))
            .filter(value -> !value.isBlank());
    }

    public Optional<String> checkEmotionBanter(EmotionState emotion) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        String key = switch (resolved) {
            case HAPPY, EXCITED -> TEMPLATE_BANTER_HAPPY;
            case BORED -> TEMPLATE_BANTER_BORED;
            case AFRAID, ALERT -> TEMPLATE_BANTER_AFRAID;
            default -> "";
        };
        if (key.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(ResponseTemplateLoader.get(key, ""))
            .filter(value -> !value.isBlank());
    }

    public double adjustBanterChance(double baseChance, SocialStyle style) {
        double resolved = Double.isNaN(this.externalBanterChance)
            ? Math.max(0.0D, baseChance)
            : Math.max(0.0D, this.externalBanterChance);
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        return switch (resolvedStyle) {
            case QUIET -> 0.0D;
            case PLAYFUL -> resolved * 2.5D;
            case FAITHFUL -> resolved * 0.7D;
            case FREEBIRD -> resolved * 2.0D;
            case ADAPTIVE -> resolved;
        };
    }

    public void applyDialogueBehavior(SocialStyleDialogueIntegrator.DialogueBehavior behavior) {
        this.externalBanterChance = behavior == null ? Double.NaN : Math.max(0.0D, behavior.banterChance());
    }

    public String composeContextualBanter(
        EmotionState emotion,
        SocialStyle style,
        String activityHint,
        String weatherHint,
        boolean recentCombat,
        boolean night,
        long currentTick,
        long seedSource
    ) {
        if (!canTrigger(currentTick)) {
            return "";
        }
        double chance = adjustBanterChance(BANTER_CHANCE, style);
        Random random = new Random(seedSource * 31L + normalize(activityHint).hashCode());
        if (chance <= 0.0D || random.nextDouble() >= chance) {
            return "";
        }

        String candidate = "";
        String normalizedActivity = normalize(activityHint);
        if (recentCombat || normalizedActivity.contains(SITUATION_COMBAT)) {
            candidate = ResponseTemplateLoader.get(TEMPLATE_BANTER_COMBAT, "");
        } else if (normalizedActivity.contains(SITUATION_MINING) || normalizedActivity.contains(SITUATION_GATHER) || normalizedActivity.contains(SITUATION_BUILDING)) {
            candidate = ResponseTemplateLoader.get(TEMPLATE_BANTER_MINING, "");
        } else if (normalizedActivity.contains(SITUATION_EXPLORE)) {
            candidate = ResponseTemplateLoader.get(TEMPLATE_BANTER_EXPLORATION, "");
        } else if (weatherHint != null && !weatherHint.isBlank() && !"clear".equalsIgnoreCase(weatherHint)) {
            candidate = ResponseTemplateLoader.get(TEMPLATE_BANTER_WEATHER, "");
        } else if (night) {
            candidate = ResponseTemplateLoader.get(TEMPLATE_BANTER_NIGHT, "");
        } else {
            candidate = checkEmotionBanter(emotion).orElse(ResponseTemplateLoader.get(TEMPLATE_BANTER_IDLE, ""));
        }
        if (candidate.isBlank() || isRecent(candidate)) {
            return "";
        }
        remember(candidate, currentTick);
        return candidate;
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putLong(NBT_LAST_BANTER_TICK, this.lastBanterTick);
    }

    public void readNbt(NbtCompound nbt) {
        this.lastBanterTick = nbt == null || !nbt.contains(NBT_LAST_BANTER_TICK)
            ? Long.MIN_VALUE
            : nbt.getLong(NBT_LAST_BANTER_TICK);
        this.recentBanterCodes.clear();
    }

    private boolean canTrigger(long currentTick) {
        return this.lastBanterTick == Long.MIN_VALUE || currentTick - this.lastBanterTick >= BANTER_COOLDOWN_TICKS;
    }

    private boolean isRecent(String code) {
        return this.recentBanterCodes.contains(code);
    }

    private void remember(String code, long currentTick) {
        this.lastBanterTick = currentTick;
        this.recentBanterCodes.remove(code);
        this.recentBanterCodes.addLast(code);
        while (this.recentBanterCodes.size() > MAX_RECENT_BANTER) {
            this.recentBanterCodes.removeFirst();
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
