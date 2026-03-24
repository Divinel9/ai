package dev.aicompanion.mod.voice;

import java.util.Optional;

public final class HeadNodController {
    static final float NOD_AMPLITUDE = 5.0F;
    static final int NOD_PERIOD = 10;

    public Optional<Float> tick(boolean isSpeaking, long currentTick) {
        if (!isSpeaking) {
            return Optional.empty();
        }
        return Optional.of(calculatePitch(currentTick % NOD_PERIOD));
    }

    public float calculatePitch(long tickInCycle) {
        return (float) (Math.sin((tickInCycle / (double) NOD_PERIOD) * Math.PI * 2.0D) * NOD_AMPLITUDE);
    }

    public boolean shouldNod(boolean isSpeaking, boolean hasVoiceOutput) {
        return isSpeaking && hasVoiceOutput;
    }
}
