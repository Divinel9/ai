package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import net.minecraft.nbt.NbtCompound;

public final class MonologueGenerator {
    static final String STATUS_MONOLOGUE_PREFIX = "dialogue:monologue:";
    static final int MONOLOGUE_VARIANTS = 10;
    static final double PROGRESS_START = 0.1D;
    static final double PROGRESS_MID = 0.5D;
    static final double PROGRESS_NEAR_END = 0.9D;
    private static final String STATUS_MONOLOGUE_DISCOVERY = "dialogue:monologue:discovery";
    private static final String STATUS_MONOLOGUE_IDLE = "dialogue:monologue:idle";
    private static final String TEMPLATE_NIGHT_MONOLOGUE_CALM = "monologue.night.calm";
    private static final String TEMPLATE_NIGHT_MONOLOGUE_TIRED = "monologue.night.tired";
    private static final String TEMPLATE_EMOTION_HAPPY = "banter_emotion_happy";
    private static final String TEMPLATE_EMOTION_BORED = "banter_emotion_bored";
    private static final String TEMPLATE_EMOTION_AFRAID = "monologue.night.afraid";
    private static final String TEMPLATE_WORK_START = "monologue.work.start";
    private static final String TEMPLATE_WORK_MID = "monologue.work.mid";
    private static final String TEMPLATE_WORK_NEAR_END = "monologue.work.near_end";
    private static final String TEMPLATE_IDLE = "banter_idle";
    private static final String NBT_LAST_MONOLOGUE_TICK = "dialogue_last_monologue_tick";
    private long lastMonologueTick = Long.MIN_VALUE;

    public String getIdleMonologue(int seed) {
        return STATUS_MONOLOGUE_PREFIX + (Math.floorMod(seed, MONOLOGUE_VARIANTS) + 1);
    }

    public String getContextualMonologue(boolean discoveredSomething, int seed) {
        if (discoveredSomething) {
            return STATUS_MONOLOGUE_DISCOVERY + ":" + (Math.floorMod(seed, 3) + 1);
        }
        return STATUS_MONOLOGUE_IDLE + ":" + (Math.floorMod(seed, MONOLOGUE_VARIANTS) + 1);
    }

    public String generateMonologue(EmotionState emotion, SocialStyle style, String situationCode) {
        String normalized = situationCode == null ? "" : situationCode.trim().toLowerCase();
        if (normalized.contains("night")) {
            return generateNightMonologue(emotion);
        }
        if (normalized.contains("work") || normalized.contains("mine") || normalized.contains("build") || normalized.contains("gather")) {
            return generateWorkMonologue(normalized, PROGRESS_MID);
        }
        String emotionDriven = emotionMonologue(emotion);
        if (!emotionDriven.isBlank()) {
            return emotionDriven;
        }
        return ResponseTemplateLoader.getWithStyle(TEMPLATE_IDLE, getIdleMonologue(normalized.hashCode()), style == null ? SocialStyle.ADAPTIVE : style);
    }

    public String generateNightMonologue(EmotionState emotion) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        if (resolved == EmotionState.AFRAID || resolved == EmotionState.ALERT) {
            return ResponseTemplateLoader.get(TEMPLATE_EMOTION_AFRAID, getContextualMonologue(false, resolved.ordinal()));
        }
        if (resolved == EmotionState.TIRED) {
            return ResponseTemplateLoader.get(TEMPLATE_NIGHT_MONOLOGUE_TIRED, getContextualMonologue(false, resolved.ordinal()));
        }
        return ResponseTemplateLoader.get(TEMPLATE_NIGHT_MONOLOGUE_CALM, getContextualMonologue(true, resolved.ordinal()));
    }

    public String generateWorkMonologue(String taskType, double progress) {
        String normalizedTask = taskType == null ? "" : taskType.trim().toLowerCase();
        if (progress >= PROGRESS_NEAR_END) {
            return ResponseTemplateLoader.get(TEMPLATE_WORK_NEAR_END, getContextualMonologue(true, normalizedTask.hashCode()));
        }
        if (progress >= PROGRESS_MID) {
            return ResponseTemplateLoader.get(TEMPLATE_WORK_MID, getContextualMonologue(false, normalizedTask.hashCode()));
        }
        if (progress >= PROGRESS_START) {
            return ResponseTemplateLoader.get(TEMPLATE_WORK_START, getIdleMonologue(normalizedTask.hashCode()));
        }
        return getContextualMonologue(false, normalizedTask.hashCode());
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putLong(NBT_LAST_MONOLOGUE_TICK, this.lastMonologueTick);
    }

    public void readNbt(NbtCompound nbt) {
        this.lastMonologueTick = nbt == null || !nbt.contains(NBT_LAST_MONOLOGUE_TICK)
            ? Long.MIN_VALUE
            : nbt.getLong(NBT_LAST_MONOLOGUE_TICK);
    }

    private String emotionMonologue(EmotionState emotion) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        return switch (resolved) {
            case HAPPY, EXCITED -> ResponseTemplateLoader.get(TEMPLATE_EMOTION_HAPPY, "");
            case BORED -> ResponseTemplateLoader.get(TEMPLATE_EMOTION_BORED, "");
            case AFRAID, ALERT -> ResponseTemplateLoader.get(TEMPLATE_EMOTION_AFRAID, "");
            default -> "";
        };
    }
}
