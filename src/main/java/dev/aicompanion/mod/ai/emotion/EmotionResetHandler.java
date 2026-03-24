package dev.aicompanion.mod.ai.emotion;

public final class EmotionResetHandler {
    static final double REST_STRESS_REDUCTION = 50.0D;
    static final long REST_EMOTION_RESET_DELAY_TICKS = 100L;

    public void onRest(EmotionController controller) {
        if (controller == null) {
            return;
        }
        controller.forceEmotion(EmotionState.CALM, (int) REST_EMOTION_RESET_DELAY_TICKS, controller.getEmotionStartTick());
        controller.getStressAccumulator().setStress(Math.max(0.0D, controller.getStressAccumulator().getStress() - REST_STRESS_REDUCTION));
    }
}
