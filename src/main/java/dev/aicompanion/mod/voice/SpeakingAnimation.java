package dev.aicompanion.mod.voice;

public final class SpeakingAnimation {
    static final double NOD_PITCH_DEGREES = 5.0D;
    static final int NOD_INTERVAL_TICKS = 10;

    public float nodHead(long currentTick) {
        double phase = (currentTick % NOD_INTERVAL_TICKS) / (double) NOD_INTERVAL_TICKS;
        return (float) (Math.sin(phase * Math.PI * 2.0D) * NOD_PITCH_DEGREES);
    }

    public float nodHead(dev.aicompanion.mod.entity.CompanionEntity entity) {
        if (entity == null) {
            return 0.0F;
        }
        float pitch = nodHead(entity.age);
        entity.setPitch(pitch);
        return pitch;
    }

    public float speakingIntensity(long currentTick, boolean emphasized) {
        float base = Math.abs(nodHead(currentTick));
        return emphasized ? base * 1.25F : base;
    }
}
