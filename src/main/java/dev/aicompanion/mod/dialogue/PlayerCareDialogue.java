package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;

public final class PlayerCareDialogue {
    static final double PLAYER_LOW_HEALTH = 0.3D;
    static final double PLAYER_RECOVERY_THRESHOLD = 0.8D;
    static final String STATUS_CARE_LOW_HEALTH = "dialogue:care:low_health";
    static final String STATUS_CARE_RELIEF = "dialogue:care:relief";
    static final String STATUS_CARE_WARNING = "dialogue:care:warning";

    public String checkPlayerHealth(double healthPercent) {
        return healthPercent < PLAYER_LOW_HEALTH ? STATUS_CARE_LOW_HEALTH : "";
    }

    public String checkPlayerRecovery(double prev, double current) {
        return prev < PLAYER_LOW_HEALTH && current >= PLAYER_RECOVERY_THRESHOLD ? STATUS_CARE_RELIEF : "";
    }

    public String careStatus(double previousHealth, double currentHealth) {
        String recovery = checkPlayerRecovery(previousHealth, currentHealth);
        if (!recovery.isBlank()) {
            return recovery;
        }
        String lowHealth = checkPlayerHealth(currentHealth);
        return lowHealth.isBlank() ? STATUS_CARE_WARNING : lowHealth;
    }

    public String getCareDialogue(String careType, EmotionState emotion, int trust) {
        String normalized = careType == null ? "" : careType.trim().toLowerCase();
        String key = normalized.contains("health")
            ? "care.low_health"
            : normalized.contains("hunger")
                ? "care.hunger"
                : "care.danger";
        String fallbackKey = normalized.contains("health")
            ? "care_dialogue.low_health"
            : normalized.contains("hunger")
                ? "care_dialogue.hunger"
                : "care_dialogue.warning";
        String base = ResponseTemplateLoader.get(key, ResponseTemplateLoader.get(fallbackKey, ""));
        if (emotion == EmotionState.AFRAID || emotion == EmotionState.ALERT) {
            return joinNonBlank(base, ResponseTemplateLoader.get("care_dialogue.urgent", ""));
        }
        if (trust >= 70) {
            return joinNonBlank(base, ResponseTemplateLoader.get("care_dialogue.close", ""));
        }
        return base;
    }

    public String adjustCareForStyle(String careCode, SocialStyle style) {
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        String fallback = careCode == null ? "" : careCode;
        return ResponseTemplateLoader.getWithStyle(fallback, fallback, resolvedStyle);
    }

    private String joinNonBlank(String... parts) {
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part == null || part.isBlank()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(' ');
            }
            builder.append(part.trim());
        }
        return builder.toString();
    }
}
