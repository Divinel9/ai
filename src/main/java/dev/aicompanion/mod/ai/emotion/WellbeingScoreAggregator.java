package dev.aicompanion.mod.ai.emotion;

public final class WellbeingScoreAggregator {
    static final double WELLBEING_EMOTION_WEIGHT = 0.3D;
    static final double WELLBEING_STRESS_WEIGHT = 0.25D;
    static final double WELLBEING_HEALTH_WEIGHT = 0.25D;
    static final double WELLBEING_TRUST_WEIGHT = 0.2D;
    static final double WELLBEING_HIGH = 0.7D;
    static final double WELLBEING_LOW = 0.3D;

    public double calculateWellbeing(EmotionState emotion, double stress, double healthPct, double trustLevel) {
        double emotionScore = switch (emotion == null ? EmotionState.CALM : emotion) {
            case HAPPY, EXCITED -> 1.0D;
            case CALM -> 0.8D;
            case TIRED, BORED -> 0.5D;
            case SAD -> 0.3D;
            case AFRAID, ALERT -> 0.4D;
        };
        double normalizedStress = 1.0D - Math.max(0.0D, Math.min(1.0D, stress / 100.0D));
        double normalizedHealth = Math.max(0.0D, Math.min(1.0D, healthPct));
        double normalizedTrust = Math.max(0.0D, Math.min(1.0D, trustLevel / 100.0D));
        return (emotionScore * WELLBEING_EMOTION_WEIGHT)
            + (normalizedStress * WELLBEING_STRESS_WEIGHT)
            + (normalizedHealth * WELLBEING_HEALTH_WEIGHT)
            + (normalizedTrust * WELLBEING_TRUST_WEIGHT);
    }

    public String getBehaviorFromWellbeing(double wellbeingScore) {
        if (wellbeingScore >= WELLBEING_HIGH) {
            return "emotion.wellbeing.high";
        }
        if (wellbeingScore <= WELLBEING_LOW) {
            return "emotion.wellbeing.low";
        }
        return "emotion.wellbeing.mid";
    }
}
