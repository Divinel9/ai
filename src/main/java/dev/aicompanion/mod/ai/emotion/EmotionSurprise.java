package dev.aicompanion.mod.ai.emotion;

public final class EmotionSurprise {
    public SurpriseState evaluate(boolean unseenThreat, boolean rareReward, double deltaMagnitude) {
        String cause = unseenThreat ? "threat" : rareReward ? "reward" : "shift";
        double intensity = Math.min(1.0D, Math.max(0.0D, deltaMagnitude) + (unseenThreat || rareReward ? 0.3D : 0.0D));
        return new SurpriseState(cause, intensity, intensity >= 0.7D);
    }

    public record SurpriseState(String cause, double intensity, boolean gasp) {
    }
}
