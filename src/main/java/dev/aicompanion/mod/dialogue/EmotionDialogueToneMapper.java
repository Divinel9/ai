package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;

public final class EmotionDialogueToneMapper {
    public static final int BASE_RESPONSE_LENGTH = 100;
    public static final long NIGHT_START = 13000L;
    public static final long NIGHT_END = 23000L;
    public static final double NIGHT_TIRED_BOOST = 0.15D;
    public static final double COMBAT_MIN_SPEED = 1.2D;
    public static final double COMBAT_MAX_LENGTH = 0.6D;
    public static final double HIGH_DANGER_THRESHOLD = 0.7D;
    public static final double LOW_DANGER_THRESHOLD = 0.3D;
    public static final double TRUST_EXCLAMATION_BONUS = 0.1D;
    public static final double TRUST_EXCLAMATION_PENALTY = -0.05D;
    private static final String INTENSE_PREFIX = "dialogue:exclaim:strong|";
    private static final int NIGHT_CALM_END = 2000;
    private static final int HIGH_TRUST_LEVEL = 80;
    private static final int LOW_TRUST_LEVEL = 30;

    public record ToneContext(
        String toneCode,
        double lengthMult,
        double speedMult,
        double exclamationRate,
        String llmInstruction,
        int toneLevel
    ) {
    }

    public ToneContext buildToneContext(EmotionState emotion, double intensity, SocialStyle style) {
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        String toneCode = EmotionToneMapper.adjustToneForStyle(resolvedEmotion, style);
        return new ToneContext(
            toneCode,
            EmotionToneMapper.getResponseLengthMultiplier(resolvedEmotion),
            EmotionToneMapper.getSpeechSpeedMultiplier(resolvedEmotion),
            EmotionToneMapper.getExclamationRate(resolvedEmotion),
            EmotionToneMapper.getLlmToneInstruction(resolvedEmotion),
            EmotionToneMapper.getToneLevel(resolvedEmotion, intensity)
        );
    }

    public String applyToneToResponse(String rawResponse, ToneContext tone) {
        if (rawResponse == null || rawResponse.isBlank()) {
            return "";
        }
        ToneContext resolved = tone == null
            ? new ToneContext("dialogue:tone:calm", 1.0D, 1.0D, 0.1D, "", 1)
            : tone;
        int maxLength = Math.max(12, (int) Math.round(BASE_RESPONSE_LENGTH * resolved.lengthMult()));
        String trimmed = rawResponse.length() <= maxLength ? rawResponse : rawResponse.substring(0, maxLength).trim();
        if (resolved.toneLevel() >= 3) {
            return INTENSE_PREFIX + trimmed;
        }
        return trimmed;
    }

    public ToneContext adjustToneForTimeOfDay(ToneContext base, long gameTime) {
        ToneContext resolved = resolve(base);
        long timeOfDay = Math.floorMod(gameTime, 24000L);
        if (timeOfDay >= NIGHT_START && timeOfDay <= NIGHT_END) {
            return new ToneContext(
                resolved.toneCode(),
                Math.max(0.4D, resolved.lengthMult() - NIGHT_TIRED_BOOST),
                Math.max(0.6D, resolved.speedMult() - (NIGHT_TIRED_BOOST * 0.5D)),
                resolved.exclamationRate(),
                resolved.llmInstruction(),
                resolved.toneLevel()
            );
        }
        if (timeOfDay >= 0L && timeOfDay <= NIGHT_CALM_END) {
            return new ToneContext(
                "dialogue:tone:calm",
                resolved.lengthMult(),
                Math.min(1.0D, resolved.speedMult()),
                Math.max(0.0D, resolved.exclamationRate() - 0.05D),
                resolved.llmInstruction(),
                resolved.toneLevel()
            );
        }
        return resolved;
    }

    public ToneContext overrideToneForCombat(ToneContext base, boolean inCombat) {
        ToneContext resolved = resolve(base);
        if (!inCombat) {
            return resolved;
        }
        return new ToneContext(
            "dialogue:tone:urgent",
            Math.min(COMBAT_MAX_LENGTH, resolved.lengthMult()),
            Math.max(COMBAT_MIN_SPEED, resolved.speedMult()),
            resolved.exclamationRate(),
            resolved.llmInstruction(),
            Math.max(2, resolved.toneLevel())
        );
    }

    public ToneContext adjustToneForDanger(ToneContext base, double dangerLevel) {
        ToneContext resolved = resolve(base);
        double normalized = Math.max(0.0D, Math.min(1.0D, dangerLevel));
        if (normalized >= HIGH_DANGER_THRESHOLD) {
            return new ToneContext(
                "dialogue:tone:urgent",
                Math.min(0.7D, resolved.lengthMult()),
                Math.max(1.2D, resolved.speedMult()),
                resolved.exclamationRate(),
                resolved.llmInstruction(),
                Math.max(2, resolved.toneLevel())
            );
        }
        if (normalized <= LOW_DANGER_THRESHOLD) {
            return new ToneContext(
                "dialogue:tone:relaxed",
                Math.max(0.8D, resolved.lengthMult()),
                Math.min(1.0D, resolved.speedMult()),
                Math.max(0.0D, resolved.exclamationRate() - 0.05D),
                resolved.llmInstruction(),
                resolved.toneLevel()
            );
        }
        return resolved;
    }

    public ToneContext adjustToneForRelationship(ToneContext base, int trustLevel) {
        ToneContext resolved = resolve(base);
        double delta = trustLevel >= HIGH_TRUST_LEVEL
            ? TRUST_EXCLAMATION_BONUS
            : trustLevel < LOW_TRUST_LEVEL ? TRUST_EXCLAMATION_PENALTY : 0.0D;
        return new ToneContext(
            resolved.toneCode(),
            resolved.lengthMult(),
            resolved.speedMult(),
            Math.max(0.0D, Math.min(1.0D, resolved.exclamationRate() + delta)),
            resolved.llmInstruction(),
            resolved.toneLevel()
        );
    }

    private ToneContext resolve(ToneContext base) {
        return base == null
            ? new ToneContext("dialogue:tone:calm", 1.0D, 1.0D, 0.1D, "", 1)
            : base;
    }
}
