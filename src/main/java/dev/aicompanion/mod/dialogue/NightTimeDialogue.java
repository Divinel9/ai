package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.List;
import java.util.Random;

/**
 * 밤 시간 전용 대화 생성기.
 * 경계/두려움 표현, 대피 제안, 달/별 코멘트, 몹 경고, 위로 등.
 */
public final class NightTimeDialogue {
    public static final String STATUS_NIGHT = "dialogue:night";
    public static final long NIGHT_DIALOGUE_COOLDOWN_TICKS = 800L;
    private static final String TEMPLATE_NIGHT_CAUTION = "night.caution";
    private static final String TEMPLATE_NIGHT_SHELTER = "night.shelter";
    private static final String TEMPLATE_NIGHT_SKY = "night.sky";
    private static final String TEMPLATE_NIGHT_MOB = "night.mob_alert";
    private static final String TEMPLATE_NIGHT_COMFORT = "night.comfort";

    private static final List<String> CAUTION_LINES = List.of(
        "밤이야... 조심해야 해.", "어두워서 무서워...",
        "밤은 위험해.", "적이 나올 시간이야...", "소리 들려..."
    );
    private static final List<String> SHELTER_LINES = List.of(
        "안에 들어가자.", "집에 가야 해.", "여기 위험해, 대피하자.",
        "문 닫고 안에 있자.", "지붕 아래로 가자."
    );
    private static final List<String> SKY_LINES = List.of(
        "달이 예쁘다.", "별이 많이 보여.", "보름달이네.",
        "하늘이 맑아서 별이 잘 보여.", "밤하늘 볼 때가 좋아."
    );
    private static final List<String> MOB_ALERT_LINES = List.of(
        "근처에 몹이 있어!", "좀비 소리가 들려!", "스켈레톤이다!",
        "뒤에 뭔가 있어!", "적 접근!"
    );
    private static final List<String> COMFORT_LINES = List.of(
        "괜찮아, 내가 지켜줄게.", "걱정 마, 같이 있잖아.",
        "무서워? 괜찮아.", "내가 옆에 있으니까 안심해.",
        "같이 있으면 안전해."
    );

    private long lastNightDialogueTick = Long.MIN_VALUE;
    private final Random random = new Random();

    public boolean canSpeak(long currentTick) {
        if (this.lastNightDialogueTick == Long.MIN_VALUE) {
            return true;
        }
        return currentTick - this.lastNightDialogueTick >= NIGHT_DIALOGUE_COOLDOWN_TICKS;
    }

    public String expressCaution(EmotionState emotion, SocialStyle style) {
        try {
            String template = ResponseTemplateLoader.get(TEMPLATE_NIGHT_CAUTION, "");
            String base = template.isBlank() ? selectRandom(CAUTION_LINES) : template;
            return applyEmotionAndStyle(base, emotion, style);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("NightTimeDialogue: expressCaution failed", e);
            return STATUS_NIGHT + ":caution:error";
        }
    }

    public String suggestShelter(SocialStyle style) {
        try {
            String template = ResponseTemplateLoader.get(TEMPLATE_NIGHT_SHELTER, "");
            return template.isBlank() ? selectRandom(SHELTER_LINES) : template;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("NightTimeDialogue: suggestShelter failed", e);
            return STATUS_NIGHT + ":shelter:error";
        }
    }

    public String commentSky(SocialStyle style) {
        try {
            String template = ResponseTemplateLoader.get(TEMPLATE_NIGHT_SKY, "");
            String base = template.isBlank() ? selectRandom(SKY_LINES) : template;
            return applyStyle(base, style);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("NightTimeDialogue: commentSky failed", e);
            return STATUS_NIGHT + ":sky:error";
        }
    }

    public String alertNearbyMobs(String mobType, SocialStyle style) {
        try {
            String template = ResponseTemplateLoader.get(TEMPLATE_NIGHT_MOB, "");
            String base = template.isBlank() ? selectRandom(MOB_ALERT_LINES) : template;
            String mobRef = mobType == null || mobType.isBlank() ? "" : " (" + mobType + ")";
            return base + mobRef;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("NightTimeDialogue: alertNearbyMobs failed", e);
            return STATUS_NIGHT + ":mob:error";
        }
    }

    public String comfortPlayer(SocialStyle style) {
        try {
            String template = ResponseTemplateLoader.get(TEMPLATE_NIGHT_COMFORT, "");
            String base = template.isBlank() ? selectRandom(COMFORT_LINES) : template;
            return applyStyle(base, style);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("NightTimeDialogue: comfortPlayer failed", e);
            return STATUS_NIGHT + ":comfort:error";
        }
    }

    public String generateNightDialogue(long currentTick, EmotionState emotion, SocialStyle style,
                                        boolean hasMobsNearby, boolean isIndoors) {
        try {
            if (!canSpeak(currentTick)) {
                return "";
            }
            SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
            if (resolvedStyle == SocialStyle.QUIET) {
                return "";
            }

            String result;
            if (hasMobsNearby) {
                result = alertNearbyMobs(null, resolvedStyle);
            } else if (!isIndoors) {
                result = suggestShelter(resolvedStyle);
            } else if (emotion == EmotionState.AFRAID || emotion == EmotionState.ALERT) {
                result = expressCaution(emotion, resolvedStyle);
            } else {
                int choice = this.random.nextInt(2);
                result = choice == 0 ? commentSky(resolvedStyle) : comfortPlayer(resolvedStyle);
            }

            if (!result.isBlank()) {
                this.lastNightDialogueTick = currentTick;
            }
            return result;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("NightTimeDialogue: generateNightDialogue failed", e);
            return STATUS_NIGHT + ":error";
        }
    }

    public void recordSpeak(long currentTick) {
        this.lastNightDialogueTick = currentTick;
    }

    public NightReport generateNightReport(
        long currentTick,
        EmotionState emotion,
        SocialStyle style,
        boolean hasMobsNearby,
        boolean isIndoors
    ) {
        String message = generateNightDialogue(currentTick, emotion, style, hasMobsNearby, isIndoors);
        String focus = hasMobsNearby ? "threat" : isIndoors ? "comfort" : "shelter";
        boolean caution = hasMobsNearby || !isIndoors || emotion == EmotionState.AFRAID || emotion == EmotionState.ALERT;
        return new NightReport(message, focus, caution);
    }

    private String applyEmotionAndStyle(String text, EmotionState emotion, SocialStyle style) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        if (resolved == EmotionState.AFRAID) {
            text = text + "...";
        }
        return applyStyle(text, style);
    }

    private String applyStyle(String text, SocialStyle style) {
        SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
        return switch (resolved) {
            case PLAYFUL -> text + " 으으 무서워~";
            case FAITHFUL -> text;
            case FREEBIRD -> text + " 밤도 나쁘지 않지.";
            default -> text;
        };
    }

    private String selectRandom(List<String> options) {
        return options.get(this.random.nextInt(options.size()));
    }

    public record NightReport(String message, String focus, boolean caution) {
    }
}
