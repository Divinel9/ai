package dev.aicompanion.mod.voice;

public final class VoiceContextualSpeed {
    public SpeedPlan resolve(TtsPriorityContext context, int textLength, boolean danger, boolean peaceful) {
        TtsPriorityContext resolvedContext = context == null
            ? danger ? TtsPriorityContext.ALERT : peaceful ? TtsPriorityContext.CASUAL : TtsPriorityContext.NORMAL
            : context;
        double speed = TtsSpeedAdjuster.adjustForLength(resolvedContext, textLength);
        if (danger) {
            speed = Math.max(speed, TtsSpeedAdjuster.getSpeed(TtsPriorityContext.ALERT));
        }
        if (peaceful) {
            speed = Math.min(speed, TtsSpeedAdjuster.getSpeed(TtsPriorityContext.CASUAL));
        }
        return new SpeedPlan(speed, resolvedContext, resolvedContext.forcesLowLatency());
    }

    public record SpeedPlan(double speed, TtsPriorityContext context, boolean lowLatencyPreferred) {
    }
}
