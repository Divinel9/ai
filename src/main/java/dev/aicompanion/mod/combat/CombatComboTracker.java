package dev.aicompanion.mod.combat;

public final class CombatComboTracker {
    private static final long COMBO_TIMEOUT_TICKS = 30L;

    private int comboCount;
    private long lastHitTick = Long.MIN_VALUE;

    public ComboState recordHit(long gameTick) {
        if (this.lastHitTick == Long.MIN_VALUE || gameTick - this.lastHitTick > COMBO_TIMEOUT_TICKS) {
            this.comboCount = 1;
        } else {
            this.comboCount++;
        }
        this.lastHitTick = gameTick;
        double bonus = this.comboCount >= 3 ? 1.25D : this.comboCount == 2 ? 1.1D : 1.0D;
        return new ComboState(this.comboCount, bonus, this.comboCount > 1);
    }

    public record ComboState(int comboCount, double bonusMultiplier, boolean active) {
    }
}
