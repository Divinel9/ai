package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.List;
import java.util.Random;

/**
 * 긴급 메시지 생성기.
 * 크리퍼 접근, 낮은 체력, 용암, 밤 위험 등 짧고 긴박한 메시지를 생성합니다.
 */
public final class EmergencyDialogue {
    public static final String STATUS_EMERGENCY = "dialogue:emergency";
    private static final String TEMPLATE_CREEPER = "emergency.creeper";
    private static final String TEMPLATE_LOW_HEALTH = "emergency.low_health";
    private static final String TEMPLATE_LAVA = "emergency.lava";
    private static final String TEMPLATE_NIGHT_MOB = "emergency.night_mob";

    private static final List<String> CREEPER_ALERTS = List.of(
        "크리퍼! 조심해!", "크리퍼다! 뒤로!", "폭발한다! 피해!",
        "크리퍼 접근!", "위험! 크리퍼!"
    );
    private static final List<String> LOW_HEALTH_ALERTS = List.of(
        "위험해! 뒤로!", "체력이 너무 낮아!", "지금 빠져!",
        "죽겠어! 치료해!", "위험! 포션!"
    );
    private static final List<String> LAVA_ALERTS = List.of(
        "용암이야!", "용암 조심!", "불이야! 뒤로!",
        "용암에 빠지지 마!", "위험! 용암!"
    );
    private static final List<String> NIGHT_MOB_ALERTS = List.of(
        "밖에 몹이 많아!", "몹이 온다!", "좀비다!",
        "밤이라 위험해!", "적이 접근 중!"
    );
    private static final List<String> FALL_ALERTS = List.of(
        "절벽이야! 조심!", "낭떠러지!", "떨어진다!",
        "앞에 절벽!", "밑이 깊어!"
    );

    private final Random random = new Random();

    public String alertCreeper(SocialStyle style) {
        try {
            String template = ResponseTemplateLoader.get(TEMPLATE_CREEPER, "");
            String base = template.isBlank() ? selectRandom(CREEPER_ALERTS) : template;
            return applyUrgency(base, style);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("EmergencyDialogue: alertCreeper failed", e);
            return STATUS_EMERGENCY + ":creeper:error";
        }
    }

    public String alertLowHealth(float healthRatio, SocialStyle style) {
        try {
            if (healthRatio >= 0.2F) {
                return "";
            }
            String template = ResponseTemplateLoader.get(TEMPLATE_LOW_HEALTH, "");
            String base = template.isBlank() ? selectRandom(LOW_HEALTH_ALERTS) : template;
            return applyUrgency(base, style);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("EmergencyDialogue: alertLowHealth failed", e);
            return STATUS_EMERGENCY + ":health:error";
        }
    }

    public String alertLava(SocialStyle style) {
        try {
            String template = ResponseTemplateLoader.get(TEMPLATE_LAVA, "");
            String base = template.isBlank() ? selectRandom(LAVA_ALERTS) : template;
            return applyUrgency(base, style);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("EmergencyDialogue: alertLava failed", e);
            return STATUS_EMERGENCY + ":lava:error";
        }
    }

    public String alertNightMobs(SocialStyle style) {
        try {
            String template = ResponseTemplateLoader.get(TEMPLATE_NIGHT_MOB, "");
            String base = template.isBlank() ? selectRandom(NIGHT_MOB_ALERTS) : template;
            return applyUrgency(base, style);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("EmergencyDialogue: alertNightMobs failed", e);
            return STATUS_EMERGENCY + ":night:error";
        }
    }

    public String alertFall(SocialStyle style) {
        try {
            return applyUrgency(selectRandom(FALL_ALERTS), style);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("EmergencyDialogue: alertFall failed", e);
            return STATUS_EMERGENCY + ":fall:error";
        }
    }

    public String alert(EmergencyType type, SocialStyle style) {
        try {
            EmergencyType resolvedType = type == null ? EmergencyType.GENERAL : type;
            return switch (resolvedType) {
                case CREEPER -> alertCreeper(style);
                case LOW_HEALTH -> alertLowHealth(0.1F, style);
                case LAVA -> alertLava(style);
                case NIGHT_MOB -> alertNightMobs(style);
                case FALL -> alertFall(style);
                case GENERAL -> applyUrgency("위험해! 조심!", style);
            };
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("EmergencyDialogue: alert failed", e);
            return STATUS_EMERGENCY + ":error";
        }
    }

    public AlertLine composeAlert(EmergencyType type, float healthRatio, SocialStyle style) {
        EmergencyType resolvedType = type == null ? EmergencyType.GENERAL : type;
        String message = switch (resolvedType) {
            case CREEPER -> alertCreeper(style);
            case LOW_HEALTH -> alertLowHealth(healthRatio, style);
            case LAVA -> alertLava(style);
            case NIGHT_MOB -> alertNightMobs(style);
            case FALL -> alertFall(style);
            case GENERAL -> alert(EmergencyType.GENERAL, style);
        };
        int severity = resolveSeverity(resolvedType, healthRatio);
        String suggestedAction = resolveAction(resolvedType);
        return new AlertLine(message, severity, suggestedAction, severity >= 4);
    }

    private String applyUrgency(String text, SocialStyle style) {
        SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
        return switch (resolved) {
            case PLAYFUL -> text + " 으악!";
            case FAITHFUL -> text;
            case QUIET -> text.split("[!]")[0] + "!";
            case FREEBIRD -> text + " 빨리!";
            case ADAPTIVE -> text;
        };
    }

    private String selectRandom(List<String> options) {
        return options.get(this.random.nextInt(options.size()));
    }

    private int resolveSeverity(EmergencyType type, float healthRatio) {
        return switch (type) {
            case CREEPER, LAVA -> 5;
            case LOW_HEALTH -> healthRatio <= 0.1F ? 5 : 4;
            case FALL, NIGHT_MOB -> 4;
            case GENERAL -> 3;
        };
    }

    private String resolveAction(EmergencyType type) {
        return switch (type) {
            case CREEPER -> "evade";
            case LOW_HEALTH -> "heal";
            case LAVA -> "retreat";
            case NIGHT_MOB -> "secure";
            case FALL -> "stop";
            case GENERAL -> "assess";
        };
    }

    public enum EmergencyType {
        CREEPER,
        LOW_HEALTH,
        LAVA,
        NIGHT_MOB,
        FALL,
        GENERAL
    }

    public record AlertLine(String message, int severity, String suggestedAction, boolean shouldInterrupt) {
    }
}
