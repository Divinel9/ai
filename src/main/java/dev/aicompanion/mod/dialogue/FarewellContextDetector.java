package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.relationship.RelationshipDialogue;
import java.util.Locale;

public final class FarewellContextDetector {
    public static final double FAREWELL_DISTANCE_THRESHOLD = 20.0D;
    public static final String FAREWELL_KEYWORDS_CODE = "farewell.keywords";
    public static final String FAREWELL_NIGHT = "farewell.night";
    public static final String FAREWELL_DANGER = "farewell.danger";
    public static final String FAREWELL_CASUAL = "farewell.casual";
    public static final String FAREWELL_CLOSE_FRIEND = "farewell.close_friend";
    private static final String FAREWELL_TEMPLATE_KEY = "farewell";
    private static final String EMOTION_TEMPLATE_PREFIX = "emotion_";
    private static final int CLOSE_FRIEND_TRUST = 80;
    private static final String JOINER = " ";
    private static final String NICKNAME_PREFIX = "{nickname}, ";

    private final EmotionDialogueToneMapper toneMapper = new EmotionDialogueToneMapper();
    private final RelationshipDialogue relationshipDialogue = new RelationshipDialogue();

    public boolean detectFarewell(String playerMessage, double playerDistance, boolean playerMovingAway) {
        String normalized = playerMessage == null ? "" : playerMessage;
        return playerDistance >= FAREWELL_DISTANCE_THRESHOLD
            || playerMovingAway
            || RegistryLexicon.matchesFarewell(normalized);
    }

    public String classifyFarewell(boolean isNight, boolean isDangerous, double trustLevel) {
        if (isDangerous) {
            return FAREWELL_DANGER;
        }
        if (isNight) {
            return FAREWELL_NIGHT;
        }
        if (trustLevel >= 80.0D) {
            return FAREWELL_CLOSE_FRIEND;
        }
        return FAREWELL_CASUAL;
    }

    public String buildFarewellReply(
        boolean isNight,
        boolean isDangerous,
        int trustLevel,
        EmotionState emotion,
        SocialStyle style,
        String nickname
    ) {
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        String farewell = ResponseTemplateLoader.getWithStyle(
            FAREWELL_TEMPLATE_KEY,
            ResponseTemplateLoader.get(FAREWELL_TEMPLATE_KEY, FAREWELL_TEMPLATE_KEY),
            resolvedStyle
        );
        farewell = ResponseTemplateLoader.getWithRelation(FAREWELL_TEMPLATE_KEY, farewell, trustLevel);
        farewell = ResponseTemplateLoader.getWithEmotion(FAREWELL_TEMPLATE_KEY, farewell, resolvedEmotion);
        String contextual = selectContextualFragment(isNight, isDangerous, trustLevel);
        String emotionFragment = selectEmotionFragment(resolvedEmotion, isDangerous);
        String combined = joinNonBlank(farewell, contextual, emotionFragment);
        EmotionDialogueToneMapper.ToneContext tone = this.toneMapper.buildToneContext(
            resolvedEmotion,
            isDangerous ? 0.75D : 0.3D,
            resolvedStyle
        );
        tone = this.toneMapper.adjustToneForRelationship(tone, trustLevel);
        tone = this.toneMapper.adjustToneForDanger(tone, isDangerous ? 0.85D : 0.15D);
        String toned = this.toneMapper.applyToneToResponse(combined, tone);
        if (trustLevel < CLOSE_FRIEND_TRUST || nickname == null || nickname.isBlank()) {
            return toned;
        }
        return this.relationshipDialogue.insertNickname(NICKNAME_PREFIX + toned, nickname);
    }

    private String selectContextualFragment(boolean isNight, boolean isDangerous, int trustLevel) {
        String classification = classifyFarewell(isNight, isDangerous, trustLevel);
        return switch (classification) {
            case FAREWELL_DANGER -> ResponseTemplateLoader.get(FAREWELL_DANGER, ResponseTemplateLoader.get("night_safe", ""));
            case FAREWELL_NIGHT -> ResponseTemplateLoader.get(FAREWELL_NIGHT, ResponseTemplateLoader.get("night_safe", ""));
            case FAREWELL_CLOSE_FRIEND -> ResponseTemplateLoader.get("farewell.friendly", "");
            default -> ResponseTemplateLoader.get("farewell.formal", "");
        };
    }

    private String selectEmotionFragment(EmotionState emotion, boolean dangerous) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        if (!dangerous && resolved != EmotionState.SAD && resolved != EmotionState.TIRED) {
            if (resolved == EmotionState.HAPPY || resolved == EmotionState.EXCITED) {
                return ResponseTemplateLoader.get("farewell.happy", "");
            }
            return "";
        }
        String key = FAREWELL_TEMPLATE_KEY + "." + resolved.name().toLowerCase(Locale.ROOT);
        return ResponseTemplateLoader.get(key, ResponseTemplateLoader.get(EMOTION_TEMPLATE_PREFIX + resolved.name().toLowerCase(Locale.ROOT), ""));
    }

    private String joinNonBlank(String... parts) {
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part == null || part.isBlank()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(JOINER);
            }
            builder.append(part.trim());
        }
        return builder.toString();
    }
}
