package dev.aicompanion.mod.ai.emotion;

public final class EmotionSocialInfluence {
    private final EmotionContagionSystem contagionSystem = new EmotionContagionSystem();

    public SocialEffect evaluate(
        boolean playerInCombat,
        int playerKills,
        int blocksMinedRecently,
        int nearbyAllies,
        int nearbyHostiles
    ) {
        EmotionState combatEmotion = this.contagionSystem.onPlayerCombatActivity(playerInCombat, playerKills);
        EmotionState miningEmotion = this.contagionSystem.onPlayerMiningActivity(blocksMinedRecently);
        EmotionState dominant = nearbyHostiles > nearbyAllies
            ? EmotionState.ALERT
            : combatEmotion.priority() >= miningEmotion.priority() ? combatEmotion : miningEmotion;
        double weight = Math.min(1.0D, (nearbyAllies + nearbyHostiles + playerKills) / 10.0D);
        return new SocialEffect(dominant, weight, nearbyAllies >= nearbyHostiles ? "ally_stable" : "hostile_pressure");
    }

    public record SocialEffect(EmotionState emotion, double weight, String reason) {
    }
}
