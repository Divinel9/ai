package dev.aicompanion.mod.ai.emotion;

public final class EmotionExpression {
    public ExpressionPlan plan(EmotionState emotion, boolean allowParticles, boolean allowSound) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        EmotionParticleConfig.ParticleEntry particleEntry = EmotionParticleConfig.getConfig(resolved);
        boolean spawnParticles = allowParticles && particleEntry.count() > 0;
        boolean playSound = allowSound && resolved != EmotionState.CALM;
        String gesture = switch (resolved) {
            case HAPPY -> "wave";
            case EXCITED -> "jump";
            case ALERT -> "point";
            case AFRAID -> "flinch";
            case SAD -> "slump";
            case TIRED -> "slow_blink";
            case BORED -> "idle_shift";
            case CALM -> "steady";
        };
        return new ExpressionPlan(spawnParticles, playSound, gesture, particleEntry.count());
    }

    public record ExpressionPlan(boolean spawnParticles, boolean playSound, String gesture, int particleCount) {
    }
}
