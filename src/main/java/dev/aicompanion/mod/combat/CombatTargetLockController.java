package dev.aicompanion.mod.combat;

public final class CombatTargetLockController {
    private String lockedTarget = "";
    private int lockStrength;

    public TargetLock update(String targetId, boolean lineOfSight, boolean takingDamage) {
        String resolved = targetId == null ? "" : targetId;
        if (!resolved.equals(this.lockedTarget)) {
            this.lockedTarget = resolved;
            this.lockStrength = 1;
        } else if (lineOfSight) {
            this.lockStrength = Math.min(5, this.lockStrength + 1);
        } else if (takingDamage) {
            this.lockStrength = Math.max(1, this.lockStrength - 1);
        }
        return new TargetLock(this.lockedTarget, this.lockStrength, this.lockStrength >= 3);
    }

    public record TargetLock(String targetId, int lockStrength, boolean hardLock) {
    }
}
