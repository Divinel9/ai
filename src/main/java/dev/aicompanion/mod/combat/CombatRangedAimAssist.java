package dev.aicompanion.mod.combat;

public final class CombatRangedAimAssist {
    public AimSolution assist(double distance, double targetLateralSpeed, double gravityDrop) {
        double yawLead = Math.max(-15.0D, Math.min(15.0D, targetLateralSpeed * distance * 0.08D));
        double pitchOffset = Math.max(-20.0D, Math.min(20.0D, gravityDrop + distance * 0.02D));
        double confidence = Math.max(0.1D, 1.0D - Math.abs(targetLateralSpeed) * 0.1D);
        return new AimSolution(yawLead, pitchOffset, confidence);
    }

    public record AimSolution(double yawLeadDegrees, double pitchOffsetDegrees, double confidence) {
    }
}
