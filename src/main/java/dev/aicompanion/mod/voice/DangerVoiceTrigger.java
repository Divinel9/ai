package dev.aicompanion.mod.voice;

public final class DangerVoiceTrigger {
    static final double DANGER_LOW_THRESHOLD = 0.3D;
    static final double DANGER_HIGH_THRESHOLD = 0.7D;
    static final int DANGER_VOICE_PRIORITY = 100;
    static final String DANGER_TYPES_CREEPER = "danger.creeper";
    static final String DANGER_TYPES_LAVA = "danger.lava";

    public DangerLevel getDangerLevel(double dangerScore) {
        if (dangerScore < DANGER_LOW_THRESHOLD) {
            return DangerLevel.LOW;
        }
        if (dangerScore < DANGER_HIGH_THRESHOLD) {
            return DangerLevel.MEDIUM;
        }
        return DangerLevel.HIGH;
    }

    public DangerAlert triggerDangerAlert(String dangerType) {
        String resolvedType = dangerType == null || dangerType.isBlank() ? DANGER_TYPES_LAVA : dangerType;
        return new DangerAlert(resolvedType, DANGER_VOICE_PRIORITY, true);
    }

    public DangerAlert trigger(String dangerType, double dangerScore, boolean playerNearby) {
        DangerLevel level = getDangerLevel(dangerScore);
        int priority = level == DangerLevel.HIGH ? DANGER_VOICE_PRIORITY : DANGER_VOICE_PRIORITY / 2;
        boolean bypassCooldown = playerNearby || level == DangerLevel.HIGH;
        String resolvedType = dangerType == null || dangerType.isBlank() ? DANGER_TYPES_LAVA : dangerType;
        return new DangerAlert(resolvedType, priority, bypassCooldown);
    }

    public enum DangerLevel {
        LOW,
        MEDIUM,
        HIGH
    }

    public record DangerAlert(String dangerType, int priority, boolean bypassCooldown) {
    }
}
