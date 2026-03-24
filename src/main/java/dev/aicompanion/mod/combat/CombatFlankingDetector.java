package dev.aicompanion.mod.combat;

public final class CombatFlankingDetector {
    public FlankState detect(double attackerAngle, double allyAngle, double targetFacingAngle) {
        double attackerOffset = normalize(attackerAngle - targetFacingAngle);
        double allyOffset = normalize(allyAngle - targetFacingAngle);
        boolean flank = Math.abs(attackerOffset) >= 60.0D && Math.abs(attackerOffset) <= 140.0D;
        boolean surround = flank && Math.abs(allyOffset) >= 60.0D && Math.signum(attackerOffset) != Math.signum(allyOffset);
        String side = attackerOffset < 0.0D ? "left" : "right";
        return new FlankState(flank, surround, side);
    }

    private double normalize(double angle) {
        double normalized = angle % 360.0D;
        if (normalized > 180.0D) {
            normalized -= 360.0D;
        } else if (normalized < -180.0D) {
            normalized += 360.0D;
        }
        return normalized;
    }

    public record FlankState(boolean flankOpportunity, boolean surroundOpportunity, String side) {
    }
}
