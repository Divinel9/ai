package dev.aicompanion.mod.relationship;

public final class RelationshipCombatModifier {
    public int getProtectionPriority(double relationshipScore) {
        return (int) Math.round(50.0D + relationshipScore / 2.0D);
    }
}
