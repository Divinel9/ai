package dev.aicompanion.mod.ai.emotion;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.curriculum.AutoCurriculumEngine;
import dev.aicompanion.mod.task.curriculum.CurriculumGoal;
import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public final class EmotionLearningModifier {
    public static final double HAPPY_MULTIPLIER = 1.5D;
    public static final double NEUTRAL_MULTIPLIER = 1.0D;
    public static final double SAD_MULTIPLIER = 0.5D;
    public static final double AFRAID_MULTIPLIER = 0.3D;
    public static final double EXCITED_MULTIPLIER = 2.0D;
    public static final double ANGRY_COMBAT_MULTIPLIER = 1.3D;
    public static final double ANGRY_DIALOGUE_MULTIPLIER = 0.5D;
    public static final int SUCCESS_STREAK_FOR_HAPPY = 3;
    public static final int FAIL_STREAK_FOR_SAD = 3;
    public static final int BORED_LEARNING_TRIGGER_TICKS = 600;
    public static final int EXTREME_EMOTION_THRESHOLD = 5;

    private static final String NBT_SUCCESS_STREAK = "SuccessStreak";
    private static final String NBT_FAILURE_STREAK = "FailureStreak";
    private static final String NBT_LAST_MULTIPLIER = "LastMultiplier";
    private static final String NBT_LAST_DOMAIN = "LastDomain";
    private static final String NBT_LAST_MOOD_CODE = "LastMoodCode";
    private static final String NBT_LAST_BORED_TRIGGER = "LastBoredTriggerTick";
    private static final String NBT_LAST_OUTCOME = "LastOutcome";
    private static final String NBT_LAST_STATUS = "LastStatus";
    private static final String NBT_EXTREME_COUNTS = "ExtremeEmotionCounts";

    private final Map<EmotionState, Integer> extremeEmotionCounts = new EnumMap<>(EmotionState.class);
    private int successStreak;
    private int failureStreak;
    private double lastMultiplier = NEUTRAL_MULTIPLIER;
    private String lastDomain = "general";
    private String lastMoodCode = "emotion.learning.calm";
    private long lastBoredTriggerTick = Long.MIN_VALUE;
    private String lastOutcome = "emotion.learning.outcome:none";
    private String lastStatus = "emotion.learning:idle";

    public EmotionLearningModifier() {
        for (EmotionState state : EmotionState.values()) {
            this.extremeEmotionCounts.put(state, 0);
        }
    }

    public double curriculumSpeedMultiplier(EmotionState emotion) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        return switch (resolved) {
            case HAPPY -> HAPPY_MULTIPLIER;
            case SAD -> SAD_MULTIPLIER;
            case AFRAID -> AFRAID_MULTIPLIER;
            case EXCITED -> EXCITED_MULTIPLIER;
            case TIRED -> 0.0D;
            default -> NEUTRAL_MULTIPLIER;
        };
    }

    public double learningMultiplierForDomain(EmotionState emotion, String domain) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        String normalizedDomain = normalize(domain);
        double multiplier = curriculumSpeedMultiplier(resolved);
        if ("combat".equals(normalizedDomain) && isAngryLearningState(resolved)) {
            multiplier *= ANGRY_COMBAT_MULTIPLIER;
        }
        if ("dialogue".equals(normalizedDomain) && isAngryLearningState(resolved)) {
            multiplier *= ANGRY_DIALOGUE_MULTIPLIER;
        }
        this.lastMultiplier = clampMultiplier(multiplier);
        this.lastDomain = normalizedDomain.isBlank() ? "general" : normalizedDomain;
        this.lastStatus = "emotion.learning:multiplier=" + formatDouble(this.lastMultiplier) + ":domain=" + this.lastDomain;
        return this.lastMultiplier;
    }

    public boolean canCreateNewGoal(EmotionState emotion) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        return resolved != EmotionState.TIRED;
    }

    public boolean shouldStartAutonomousLearning(CompanionEntity companion, boolean hasPendingWork, long gameTick) {
        if (companion == null) {
            return false;
        }
        EmotionState emotion = companion.getEmotionController().getCurrent();
        if (emotion != EmotionState.BORED || hasPendingWork) {
            return false;
        }
        long lastPlayerCommand = companion.getBehaviorSettings().getLastPlayerCommandTick();
        if (lastPlayerCommand > 0L && gameTick - lastPlayerCommand < BORED_LEARNING_TRIGGER_TICKS) {
            return false;
        }
        if (this.lastBoredTriggerTick != Long.MIN_VALUE && gameTick - this.lastBoredTriggerTick < BORED_LEARNING_TRIGGER_TICKS) {
            return false;
        }
        this.lastBoredTriggerTick = gameTick;
        this.lastMoodCode = "emotion.learning.bored_autostart";
        this.lastStatus = "emotion.learning:bored:goal_request";
        return true;
    }

    public String applyCurriculumInfluence(CompanionEntity companion, AutoCurriculumEngine curriculum) {
        if (companion == null || curriculum == null) {
            return "emotion.learning:missing_context";
        }
        EmotionState emotion = companion.getEmotionController().getCurrent();
        CurriculumGoal currentGoal = curriculum.currentGoal();
        String domain = currentGoal == null ? "general" : categoryDomain(currentGoal.category());
        double multiplier = learningMultiplierForDomain(emotion, domain);
        if (emotion == EmotionState.TIRED) {
            this.lastMoodCode = "emotion.learning.tired_pause";
            this.lastStatus = "emotion.learning:paused:tired";
            return this.lastStatus;
        }
        if (shouldStartAutonomousLearning(companion, currentGoal != null, companion.getWorld().getTime()) && currentGoal == null) {
            curriculum.selectNextGoal();
            companion.getEmotionController().requestTransition(EmotionState.EXCITED, "emotion.learning.bored_goal", companion.getWorld().getTime());
            this.lastStatus = "emotion.learning:autonomous_goal_started";
            return this.lastStatus;
        }
        if (currentGoal != null && multiplier < 0.6D) {
            curriculum.requestDifficultyDown("emotion.learning.slow:" + sanitizeEmotion(emotion));
        }
        this.lastStatus = "emotion.learning:active:domain=" + domain + ":multiplier=" + formatDouble(multiplier);
        return this.lastStatus;
    }

    public void recordLearningOutcome(CompanionEntity companion, String domain, boolean success, long gameTick) {
        this.lastDomain = normalize(domain).isBlank() ? "general" : normalize(domain);
        this.lastOutcome = "emotion.learning.outcome:" + (success ? "success" : "failure") + ":domain=" + this.lastDomain;
        if (success) {
            this.successStreak++;
            this.failureStreak = 0;
            if (this.successStreak >= SUCCESS_STREAK_FOR_HAPPY * 2) {
                transition(companion, EmotionState.EXCITED, "emotion.learning.success_streak", gameTick);
                this.lastMoodCode = "emotion.learning.excited";
            } else if (this.successStreak >= SUCCESS_STREAK_FOR_HAPPY) {
                transition(companion, EmotionState.HAPPY, "emotion.learning.success", gameTick);
                this.lastMoodCode = "emotion.learning.happy";
            }
        } else {
            this.failureStreak++;
            this.successStreak = 0;
            if (this.failureStreak >= FAIL_STREAK_FOR_SAD) {
                transition(companion, EmotionState.SAD, "emotion.learning.failure", gameTick);
                this.lastMoodCode = "emotion.learning.frustrated";
            }
        }
        updateExtremeEmotionFocus(companion);
        this.lastStatus = this.lastOutcome + ":mood=" + this.lastMoodCode;
    }

    public String stabilizationFocus() {
        int afraidCount = this.extremeEmotionCounts.getOrDefault(EmotionState.AFRAID, 0);
        int alertCount = this.extremeEmotionCounts.getOrDefault(EmotionState.ALERT, 0);
        int sadCount = this.extremeEmotionCounts.getOrDefault(EmotionState.SAD, 0);
        if (afraidCount >= EXTREME_EMOTION_THRESHOLD) {
            return "survival";
        }
        if (alertCount >= EXTREME_EMOTION_THRESHOLD) {
            return "dialogue_regulation";
        }
        if (sadCount >= EXTREME_EMOTION_THRESHOLD) {
            return "easy_recovery";
        }
        return "balanced";
    }

    public Map<String, String> snapshot() {
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("emotion_learning_multiplier", formatDouble(this.lastMultiplier));
        snapshot.put("emotion_learning_domain", this.lastDomain);
        snapshot.put("emotion_learning_mood", this.lastMoodCode);
        snapshot.put("emotion_learning_success_streak", String.valueOf(this.successStreak));
        snapshot.put("emotion_learning_failure_streak", String.valueOf(this.failureStreak));
        snapshot.put("emotion_learning_focus", stabilizationFocus());
        snapshot.put("emotion_learning_status", this.lastStatus);
        snapshot.put("emotion_learning_outcome", this.lastOutcome);
        return snapshot;
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putInt(NBT_SUCCESS_STREAK, this.successStreak);
        nbt.putInt(NBT_FAILURE_STREAK, this.failureStreak);
        nbt.putDouble(NBT_LAST_MULTIPLIER, this.lastMultiplier);
        nbt.putString(NBT_LAST_DOMAIN, this.lastDomain);
        nbt.putString(NBT_LAST_MOOD_CODE, this.lastMoodCode);
        nbt.putLong(NBT_LAST_BORED_TRIGGER, this.lastBoredTriggerTick);
        nbt.putString(NBT_LAST_OUTCOME, this.lastOutcome);
        nbt.putString(NBT_LAST_STATUS, this.lastStatus);
        NbtCompound extreme = new NbtCompound();
        this.extremeEmotionCounts.forEach((state, count) -> extreme.putInt(state.name(), count));
        nbt.put(NBT_EXTREME_COUNTS, extreme);
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        this.successStreak = nbt.contains(NBT_SUCCESS_STREAK) ? Math.max(0, nbt.getInt(NBT_SUCCESS_STREAK)) : 0;
        this.failureStreak = nbt.contains(NBT_FAILURE_STREAK) ? Math.max(0, nbt.getInt(NBT_FAILURE_STREAK)) : 0;
        this.lastMultiplier = nbt.contains(NBT_LAST_MULTIPLIER) ? clampMultiplier(nbt.getDouble(NBT_LAST_MULTIPLIER)) : NEUTRAL_MULTIPLIER;
        this.lastDomain = nbt.contains(NBT_LAST_DOMAIN) ? normalize(nbt.getString(NBT_LAST_DOMAIN)) : "general";
        this.lastMoodCode = nbt.contains(NBT_LAST_MOOD_CODE) ? normalize(nbt.getString(NBT_LAST_MOOD_CODE)) : "emotion.learning.calm";
        this.lastBoredTriggerTick = nbt.contains(NBT_LAST_BORED_TRIGGER) ? nbt.getLong(NBT_LAST_BORED_TRIGGER) : Long.MIN_VALUE;
        this.lastOutcome = nbt.contains(NBT_LAST_OUTCOME) ? normalize(nbt.getString(NBT_LAST_OUTCOME)) : "emotion.learning.outcome:none";
        this.lastStatus = nbt.contains(NBT_LAST_STATUS) ? normalize(nbt.getString(NBT_LAST_STATUS)) : "emotion.learning:idle";
        this.extremeEmotionCounts.clear();
        for (EmotionState state : EmotionState.values()) {
            this.extremeEmotionCounts.put(state, 0);
        }
        if (nbt.contains(NBT_EXTREME_COUNTS)) {
            NbtCompound extreme = nbt.getCompound(NBT_EXTREME_COUNTS);
            for (EmotionState state : EmotionState.values()) {
                if (extreme.contains(state.name())) {
                    this.extremeEmotionCounts.put(state, Math.max(0, extreme.getInt(state.name())));
                }
            }
        }
    }

    private void updateExtremeEmotionFocus(CompanionEntity companion) {
        EmotionState emotion = companion == null ? EmotionState.CALM : companion.getEmotionController().getCurrent();
        if (emotion == EmotionState.AFRAID || emotion == EmotionState.ALERT || emotion == EmotionState.SAD) {
            this.extremeEmotionCounts.merge(emotion, 1, Integer::sum);
        }
        if (emotion == EmotionState.AFRAID && this.extremeEmotionCounts.getOrDefault(EmotionState.AFRAID, 0) >= EXTREME_EMOTION_THRESHOLD) {
            this.lastMoodCode = "emotion.learning.stabilize.survival";
        } else if (emotion == EmotionState.ALERT && this.extremeEmotionCounts.getOrDefault(EmotionState.ALERT, 0) >= EXTREME_EMOTION_THRESHOLD) {
            this.lastMoodCode = "emotion.learning.stabilize.dialogue";
        }
    }

    private static void transition(CompanionEntity companion, EmotionState target, String trigger, long gameTick) {
        if (companion == null) {
            return;
        }
        companion.getEmotionController().requestTransition(target, trigger, gameTick);
    }

    private static boolean isAngryLearningState(EmotionState emotion) {
        return emotion == EmotionState.ALERT || emotion == EmotionState.EXCITED;
    }

    private static String categoryDomain(SkillRegistry.SkillCategory category) {
        SkillRegistry.SkillCategory resolved = category == null ? SkillRegistry.SkillCategory.UTILITY : category;
        return switch (resolved) {
            case COMBAT -> "combat";
            case FARMING -> "farming";
            case TRADING -> "trade";
            case CRAFTING, BUILDING, MOVEMENT, MINING, UTILITY -> "dialogue".equals(resolved.name().toLowerCase(Locale.ROOT)) ? "dialogue" : resolved.name().toLowerCase(Locale.ROOT);
        };
    }

    private static double clampMultiplier(double value) {
        return Math.max(0.0D, Math.min(3.0D, value));
    }

    private static String sanitizeEmotion(EmotionState emotion) {
        return (emotion == null ? EmotionState.CALM : emotion).name().toLowerCase(Locale.ROOT);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String formatDouble(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
