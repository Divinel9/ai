package dev.aicompanion.mod.ai.emotion;

public final class EmotionDreamSystem {
    public DreamOutcome process(EmotionState prior, boolean safeSleep, boolean nightmareTrigger, long sleepTicks) {
        EmotionState next = nightmareTrigger ? EmotionState.AFRAID : safeSleep ? EmotionState.HAPPY : EmotionState.TIRED;
        String theme = nightmareTrigger ? "nightmare" : safeSleep ? "restful" : "uneasy";
        double recovery = Math.min(1.0D, Math.max(0.0D, sleepTicks / 12000.0D)) * (safeSleep ? 1.0D : 0.5D);
        return new DreamOutcome(prior == null ? EmotionState.CALM : prior, next, theme, recovery);
    }

    public record DreamOutcome(EmotionState prior, EmotionState next, String theme, double recovery) {
    }
}
