package dev.aicompanion.mod.combat;

public enum CombatMode {
    AGGRESSIVE(4.25D, 0.85D, 0.18D),
    BALANCED(3.5D, 1.0D, 0.30D),
    DEFENSIVE(3.0D, 1.25D, 0.45D);

    private final double attackRange;
    private final double defenseMultiplier;
    private final double retreatHealthThreshold;

    CombatMode(double attackRange, double defenseMultiplier, double retreatHealthThreshold) {
        this.attackRange = attackRange;
        this.defenseMultiplier = defenseMultiplier;
        this.retreatHealthThreshold = retreatHealthThreshold;
    }

    public double getAttackRange() {
        return this.attackRange;
    }

    public double getDefenseMultiplier() {
        return this.defenseMultiplier;
    }

    public boolean shouldRetreat(float healthPercent) {
        return healthPercent <= this.retreatHealthThreshold;
    }
}
