package dev.aicompanion.mod.voice;

public final class VoiceSpeedContextAdapter {
    private final VoiceContextualSpeed contextualSpeed = new VoiceContextualSpeed();

    public SpeedProfile adapt(TtsPriorityContext context, int textLength, boolean urgent, boolean peaceful) {
        VoiceContextualSpeed.SpeedPlan plan = this.contextualSpeed.resolve(context, textLength, urgent, peaceful);
        return new SpeedProfile(plan.speed(), plan.context(), plan.lowLatencyPreferred());
    }

    public record SpeedProfile(double speed, TtsPriorityContext context, boolean lowLatencyPreferred) {
    }
}
