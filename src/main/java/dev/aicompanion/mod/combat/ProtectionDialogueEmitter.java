package dev.aicompanion.mod.combat;

public final class ProtectionDialogueEmitter {
    static final double PROTECTION_RANGE = 8.0D;
    static final int PROTECTION_EMIT_COOLDOWN_TICKS = 200;
    static final String PROTECT_ALERT_CODE = "combat.protect_alert";
    static final String PROTECT_URGENT_CODE = "combat.protect_urgent";
    static final String PROTECT_DESPERATE_CODE = "combat.protect_desperate";
    static final double PROTECT_ALERT_HP = 0.5D;
    static final double PROTECT_URGENT_HP = 0.25D;
    private static final int HIGH_THREAT_COUNT = 4;
    private static final String PROTECT_SHIELDING_CODE = "combat.protect_shielding";
    private long lastEmitTick = Long.MIN_VALUE;

    public boolean shouldEmitProtection(CombatMode mode, double distToPlayer, boolean hostileNearPlayer) {
        return mode == CombatMode.DEFENSIVE && distToPlayer <= PROTECTION_RANGE && hostileNearPlayer;
    }

    public String emitProtectionCode() {
        return "combat:dialogue:protecting";
    }

    public boolean isOnCooldown(long currentTick) {
        return currentTick - this.lastEmitTick < PROTECTION_EMIT_COOLDOWN_TICKS;
    }

    public void recordEmit(long currentTick) {
        this.lastEmitTick = currentTick;
    }

    public String emitProtectiveUrgency(double playerHealthPct) {
        if (playerHealthPct <= PROTECT_URGENT_HP) {
            return PROTECT_DESPERATE_CODE;
        }
        if (playerHealthPct <= PROTECT_ALERT_HP) {
            return PROTECT_URGENT_CODE;
        }
        return PROTECT_ALERT_CODE;
    }

    public String emitProtection(float playerHealth, int threatCount, boolean isShielding) {
        if (isShielding && threatCount >= HIGH_THREAT_COUNT) {
            return PROTECT_SHIELDING_CODE;
        }
        return emitProtectiveUrgency(playerHealth);
    }
}
