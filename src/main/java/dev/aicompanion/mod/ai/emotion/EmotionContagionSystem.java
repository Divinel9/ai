package dev.aicompanion.mod.ai.emotion;

public final class EmotionContagionSystem {
    static final int COMBAT_CONTAGION_ALERT_THRESHOLD = 1;
    static final int COMBAT_CONTAGION_EXCITED_KILLS = 3;
    static final int MINING_ACTIVE_THRESHOLD = 10;
    static final EmotionState MINING_CONTAGION_EMOTION = EmotionState.EXCITED;

    public EmotionState onPlayerCombatActivity(boolean playerInCombat, int playerKills) {
        if (!playerInCombat) {
            return EmotionState.CALM;
        }
        if (playerKills >= COMBAT_CONTAGION_EXCITED_KILLS) {
            return EmotionState.EXCITED;
        }
        return COMBAT_CONTAGION_ALERT_THRESHOLD <= 1 ? EmotionState.ALERT : EmotionState.CALM;
    }

    public EmotionState onPlayerMiningActivity(int blocksMinedRecently) {
        return blocksMinedRecently >= MINING_ACTIVE_THRESHOLD ? MINING_CONTAGION_EMOTION : EmotionState.CALM;
    }
}
