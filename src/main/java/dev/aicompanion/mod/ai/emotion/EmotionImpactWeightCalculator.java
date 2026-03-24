package dev.aicompanion.mod.ai.emotion;

public final class EmotionImpactWeightCalculator {
    static final double IMPACT_COMBAT_START = 8.0D;
    static final double IMPACT_PLAYER_HURT = 6.0D;
    static final double IMPACT_RARE_FIND = 5.0D;
    static final double IMPACT_TASK_COMPLETE = 3.0D;

    public double calculateImpact(String eventType, double currentStress, double stabilityIndex) {
        double base = switch (eventType == null ? "" : eventType) {
            case "combat.start" -> IMPACT_COMBAT_START;
            case "player.hurt" -> IMPACT_PLAYER_HURT;
            case "find.rare" -> IMPACT_RARE_FIND;
            case "task.complete" -> IMPACT_TASK_COMPLETE;
            default -> 1.0D;
        };
        double stressModifier = 1.0D + Math.max(0.0D, Math.min(1.0D, currentStress / 100.0D));
        double stabilityModifier = 1.0D - Math.max(0.0D, Math.min(1.0D, stabilityIndex)) * 0.3D;
        return base * stressModifier * stabilityModifier;
    }
}
