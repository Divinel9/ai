package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import java.util.Random;
public final class WanderVarianceController {
    private static final Random RANDOM = new Random();
    public static double computeWanderSpeed(EmotionState emotion) {
        return switch (emotion == null ? EmotionState.CALM : emotion) {
            case EXCITED -> 0.8 + RANDOM.nextDouble() * 0.2;
            case TIRED -> 0.4 + RANDOM.nextDouble() * 0.1;
            case AFRAID -> 1.0 + RANDOM.nextDouble() * 0.3;
            case BORED -> 0.3 + RANDOM.nextDouble() * 0.2;
            default -> 0.6 + RANDOM.nextDouble() * 0.2;
        };
    }
    public static double computeWanderRadius(EmotionState emotion) {
        return switch (emotion == null ? EmotionState.CALM : emotion) {
            case EXCITED -> 10.0;
            case AFRAID -> 3.0;
            case TIRED, BORED -> 4.0;
            default -> 6.0;
        };
    }
}
