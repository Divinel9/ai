package dev.aicompanion.mod.ai.emotion;

public final class EmotionAnticipation {
    public AnticipationState evaluate(long ticksUntilEvent, boolean rewardExpected, boolean dangerExpected) {
        String focus = rewardExpected ? "reward" : dangerExpected ? "danger" : "unknown";
        double urgency = ticksUntilEvent <= 200L ? 0.9D : ticksUntilEvent <= 1200L ? 0.6D : 0.3D;
        return new AnticipationState(focus, urgency, ticksUntilEvent <= 1200L);
    }

    public record AnticipationState(String focus, double urgency, boolean imminent) {
    }
}
