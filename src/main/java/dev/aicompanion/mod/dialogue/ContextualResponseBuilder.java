package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;

/**
 * 컨텍스트 기반 응답 빌더.
 * 시간대, 현재 활동, 관계 수준, 최근 이벤트를 고려하여
 * 풍부한 컨텍스트를 가진 응답을 조합합니다.
 */
public final class ContextualResponseBuilder {
    public static final String STATUS_CONTEXTUAL = "dialogue:contextual";

    public String build(String baseResponse, ResponseContext context) {
        try {
            String base = baseResponse == null ? "" : baseResponse.trim();
            if (base.isBlank()) {
                return STATUS_CONTEXTUAL + ":empty";
            }
            ResponseContext ctx = context == null ? ResponseContext.empty() : context;

            StringBuilder result = new StringBuilder();

            String timePrefix = getTimePrefix(ctx.timeOfDay());
            if (!timePrefix.isBlank()) {
                result.append(timePrefix).append(" ");
            }

            result.append(base);

            String activitySuffix = getActivitySuffix(ctx.currentActivity());
            if (!activitySuffix.isBlank()) {
                result.append(" ").append(activitySuffix);
            }

            String relationSuffix = getRelationSuffix(ctx.trustLevel());
            if (!relationSuffix.isBlank()) {
                result.append(" ").append(relationSuffix);
            }

            String recentRef = getRecentEventReference(ctx.recentEvent());
            if (!recentRef.isBlank()) {
                result.append(" ").append(recentRef);
            }

            return result.toString().trim();
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("ContextualResponseBuilder: build failed", e);
            return baseResponse == null ? STATUS_CONTEXTUAL + ":error" : baseResponse;
        }
    }

    public String buildWithEmotion(String baseResponse, ResponseContext context, EmotionState emotion) {
        try {
            String built = build(baseResponse, context);
            EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
            return new EmotionToneApplier().apply(built, resolved);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("ContextualResponseBuilder: buildWithEmotion failed", e);
            return baseResponse == null ? STATUS_CONTEXTUAL + ":error" : baseResponse;
        }
    }

    public String buildWithStyle(String baseResponse, ResponseContext context, SocialStyle style) {
        try {
            String built = build(baseResponse, context);
            SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
            return applyStyle(built, resolved);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("ContextualResponseBuilder: buildWithStyle failed", e);
            return baseResponse == null ? STATUS_CONTEXTUAL + ":error" : baseResponse;
        }
    }

    private String getTimePrefix(long timeOfDay) {
        if (timeOfDay < 0) return "";
        if (timeOfDay < 3000) return "(아침)";
        if (timeOfDay < 12000) return "";
        if (timeOfDay < 14000) return "(저녁)";
        return "(밤)";
    }

    private String getActivitySuffix(String activity) {
        if (activity == null || activity.isBlank()) return "";
        return switch (activity.toLowerCase()) {
            case "mining" -> "[채굴 중]";
            case "combat" -> "[전투 중]";
            case "building" -> "[건축 중]";
            case "exploring" -> "[탐험 중]";
            case "farming" -> "[농사 중]";
            case "idle" -> "";
            default -> "";
        };
    }

    private String getRelationSuffix(int trustLevel) {
        if (trustLevel >= 80) return "";
        if (trustLevel >= 50) return "";
        if (trustLevel >= 20) return "";
        return "";
    }

    private String getRecentEventReference(String recentEvent) {
        if (recentEvent == null || recentEvent.isBlank()) return "";
        if (recentEvent.contains("combat")) return "(방금 전투가 있었어)";
        if (recentEvent.contains("death")) return "(아까 위험했어)";
        if (recentEvent.contains("discovery")) return "(새로운 걸 발견했어)";
        return "";
    }

    private String applyStyle(String text, SocialStyle style) {
        return switch (style) {
            case PLAYFUL -> text + " ㅎㅎ";
            case FAITHFUL -> text;
            case QUIET -> text.length() > 30 ? text.substring(0, 30) + "..." : text;
            case FREEBIRD -> text + "~";
            case ADAPTIVE -> text;
        };
    }

    public record ResponseContext(long timeOfDay, String currentActivity, int trustLevel, String recentEvent) {
        public static ResponseContext empty() {
            return new ResponseContext(-1L, "", 50, "");
        }
    }
}
