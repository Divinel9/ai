package dev.aicompanion.mod.relationship;

public final class RelationshipAutonomyAdapter {
    static final double AUTONOMY_LEVEL_0_TRUST = 0.0D;
    static final double AUTONOMY_LEVEL_1_TRUST = 20.0D;
    static final double AUTONOMY_LEVEL_2_TRUST = 50.0D;
    static final double AUTONOMY_LEVEL_3_TRUST = 80.0D;

    public int getAutonomyLevel(double trustLevel) {
        if (trustLevel >= AUTONOMY_LEVEL_3_TRUST) {
            return 3;
        }
        if (trustLevel >= AUTONOMY_LEVEL_2_TRUST) {
            return 2;
        }
        if (trustLevel >= AUTONOMY_LEVEL_1_TRUST) {
            return 1;
        }
        return 0;
    }
}
