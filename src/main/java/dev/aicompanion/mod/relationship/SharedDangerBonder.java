package dev.aicompanion.mod.relationship;

public final class SharedDangerBonder {
    static final double SHARED_COMBAT_TRUST_BONUS = 3.0D;
    static final double SHARED_COMBAT_COOPERATION_BONUS = 5.0D;
    static final double BOSS_FIGHT_MULTIPLIER = 2.0D;
    static final double NEAR_DEATH_THRESHOLD = 0.15D;
    static final double NEAR_DEATH_TRUST_BONUS = 5.0D;

    public void onSharedCombat(RelationshipState state, int enemyCount, double combinedDamageDealt) {
        if (state == null || enemyCount <= 0) {
            return;
        }
        double multiplier = enemyCount >= 8 || combinedDamageDealt >= 40.0D ? BOSS_FIGHT_MULTIPLIER : 1.0D;
        state.changeTrust(SHARED_COMBAT_TRUST_BONUS * multiplier);
        state.changeCooperation(SHARED_COMBAT_COOPERATION_BONUS * multiplier);
    }

    public void onNearDeathSurvival(RelationshipState state, double lowestHealthPct) {
        if (state == null || lowestHealthPct > NEAR_DEATH_THRESHOLD) {
            return;
        }
        state.changeTrust(NEAR_DEATH_TRUST_BONUS);
    }
}
