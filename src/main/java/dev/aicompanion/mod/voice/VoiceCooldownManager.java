package dev.aicompanion.mod.voice;

import java.util.HashMap;
import java.util.Map;

public final class VoiceCooldownManager {
    static final int COMBAT_COOLDOWN = 20;
    static final int NORMAL_COOLDOWN = 60;
    static final int MUMBLE_COOLDOWN = 200;
    static final long DEFAULT_VOICE_COOLDOWN_TICKS = 40L;
    static final long COMBAT_VOICE_COOLDOWN_TICKS = 20L;
    static final long IDLE_VOICE_COOLDOWN_TICKS = 200L;

    private final Map<String, Long> cooldownUntilByType = new HashMap<>();
    private long currentTick;

    public int getCooldownTicks(VoiceQueueManager.VoiceCategory category) {
        return switch (category == null ? VoiceQueueManager.VoiceCategory.NORMAL : category) {
            case COMBAT -> COMBAT_COOLDOWN;
            case ALERT, NORMAL -> NORMAL_COOLDOWN;
            case MUMBLE -> MUMBLE_COOLDOWN;
        };
    }

    public void setCurrentTick(long currentTick) {
        this.currentTick = currentTick;
    }

    public void startCooldown(String utteranceType) {
        String type = utteranceType == null ? "normal" : utteranceType;
        this.cooldownUntilByType.put(type, this.currentTick + resolveCooldown(type));
    }

    public boolean isCooldownActive(String utteranceType) {
        String type = utteranceType == null ? "normal" : utteranceType;
        return this.cooldownUntilByType.getOrDefault(type, Long.MIN_VALUE) > this.currentTick;
    }

    public long remainingCooldown(String utteranceType) {
        String type = utteranceType == null ? "normal" : utteranceType;
        return Math.max(0L, this.cooldownUntilByType.getOrDefault(type, this.currentTick) - this.currentTick);
    }

    private long resolveCooldown(String utteranceType) {
        if (utteranceType.contains("combat") || utteranceType.contains("danger")) {
            return COMBAT_VOICE_COOLDOWN_TICKS;
        }
        if (utteranceType.contains("idle") || utteranceType.contains("mumble")) {
            return IDLE_VOICE_COOLDOWN_TICKS;
        }
        return DEFAULT_VOICE_COOLDOWN_TICKS;
    }
}
