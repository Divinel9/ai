package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.HashMap;
import java.util.Map;

public final class DialogueCooldownManager {
    public static final long DEFAULT_COOLDOWN_TICKS = 100L;
    public static final long GREETING_COOLDOWN_TICKS = 1200L;
    public static final long STATUS_COOLDOWN_TICKS = 400L;
    public static final ProactiveReportTrigger.ReportPriority COOLDOWN_OVERRIDE_PRIORITY = ProactiveReportTrigger.ReportPriority.CRITICAL;
    public static final double EXCITED_COOLDOWN_MULT = 0.6D;
    public static final double TIRED_COOLDOWN_MULT = 1.5D;
    public static final double BORED_COOLDOWN_MULT = 0.8D;

    private final Map<String, Long> lastSpokenTickByType = new HashMap<>();

    public boolean canSpeak(String responseType, long currentTick) {
        long cooldown = cooldownFor(responseType);
        long lastTick = this.lastSpokenTickByType.getOrDefault(responseType, -cooldown);
        boolean allowed = currentTick - lastTick >= cooldown;
        if (allowed) {
            this.lastSpokenTickByType.put(responseType, currentTick);
        }
        return allowed;
    }

    public boolean overrideCooldown(String responseType, ProactiveReportTrigger.ReportPriority priority) {
        if (priority == COOLDOWN_OVERRIDE_PRIORITY) {
            this.lastSpokenTickByType.remove(responseType);
            return true;
        }
        return false;
    }

    public long adjustCooldownForEmotion(long baseCooldown, EmotionState emotion) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        double multiplier = switch (resolved) {
            case EXCITED -> EXCITED_COOLDOWN_MULT;
            case TIRED -> TIRED_COOLDOWN_MULT;
            case BORED -> BORED_COOLDOWN_MULT;
            default -> 1.0D;
        };
        return Math.max(1L, Math.round(baseCooldown * multiplier));
    }

    public long adjustCooldownForStyle(long baseCooldown, SocialStyle style) {
        SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
        double multiplier = resolved.dialogueFrequencyMultiplier();
        if (multiplier <= 0.0D) {
            return Long.MAX_VALUE;
        }
        return Math.max(1L, Math.round(baseCooldown / multiplier));
    }

    public boolean canSpeak(String responseType, long currentTick, EmotionState emotion, SocialStyle style) {
        long cooldown = adjustCooldownForStyle(adjustCooldownForEmotion(cooldownFor(responseType), emotion), style);
        long lastTick = this.lastSpokenTickByType.getOrDefault(responseType, -cooldown);
        boolean allowed = currentTick - lastTick >= cooldown;
        if (allowed) {
            this.lastSpokenTickByType.put(responseType, currentTick);
        }
        return allowed;
    }

    private long cooldownFor(String responseType) {
        String normalized = responseType == null ? "" : responseType;
        if (normalized.contains("greeting")) {
            return GREETING_COOLDOWN_TICKS;
        }
        if (normalized.contains("status")) {
            return STATUS_COOLDOWN_TICKS;
        }
        return DEFAULT_COOLDOWN_TICKS;
    }
}
