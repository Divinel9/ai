package dev.aicompanion.mod.relationship;

public final class BetrayalDetector {
    static final double BETRAYAL_TRUST_PENALTY = 20.0D;
    static final double BETRAYAL_COOPERATION_PENALTY = 15.0D;
    static final int ESCALATION_WARN_COUNT = 1;
    static final int ESCALATION_SAD_COUNT = 3;
    static final int ESCALATION_FLEE_COUNT = 5;
    static final int ESCALATION_HOSTILE_COUNT = 10;

    public void onPlayerAttackCompanion(double damage, RelationshipState state) {
        if (state == null || damage <= 0.0D) {
            return;
        }
        state.changeTrust(-BETRAYAL_TRUST_PENALTY);
        state.changeCooperation(-BETRAYAL_COOPERATION_PENALTY);
        state.incrementBetrayalCount();
    }

    public String escalateBetrayalResponse(int attackCount) {
        if (attackCount >= ESCALATION_HOSTILE_COUNT) {
            return "rel.betrayal.hostile";
        }
        if (attackCount >= ESCALATION_FLEE_COUNT) {
            return "rel.betrayal.flee";
        }
        if (attackCount >= ESCALATION_SAD_COUNT) {
            return "rel.betrayal.sad";
        }
        if (attackCount >= ESCALATION_WARN_COUNT) {
            return "rel.betrayal.warn";
        }
        return "rel.betrayal.none";
    }
}
