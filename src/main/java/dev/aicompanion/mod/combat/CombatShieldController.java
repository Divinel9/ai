package dev.aicompanion.mod.combat;

public final class CombatShieldController {
    private static final double SHIELD_RAISE_DISTANCE = 5.0D;
    private static final double SHIELD_RELEASE_DISTANCE = 7.0D;
    private static final int MIN_BLOCK_TICKS = 8;

    public ShieldPlan plan(
        String hostileType,
        double distance,
        boolean incomingProjectile,
        boolean sonicCharging,
        boolean hasShield,
        int cooldownTicks,
        int currentBlockTicks,
        boolean bossPressure
    ) {
        if (!hasShield || cooldownTicks > 0) {
            return new ShieldPlan(false, false, "combat:shield:cooldown");
        }
        String normalized = hostileType == null ? "" : hostileType.toLowerCase();
        boolean raiseForProjectile = incomingProjectile || normalized.contains("skeleton") || normalized.contains("pillager") || normalized.contains("witch");
        boolean raiseForBoss = bossPressure && distance <= SHIELD_RELEASE_DISTANCE;
        boolean raiseForSonic = sonicCharging && distance <= 16.0D;
        boolean shouldRaise = (raiseForProjectile || raiseForBoss || raiseForSonic) && distance <= SHIELD_RELEASE_DISTANCE;
        boolean shouldHold = currentBlockTicks > 0 && distance <= SHIELD_RELEASE_DISTANCE && currentBlockTicks < MIN_BLOCK_TICKS;
        boolean shouldRelease = !shouldRaise && !shouldHold && distance > SHIELD_RAISE_DISTANCE;
        if (shouldRaise || shouldHold) {
            return new ShieldPlan(true, false, raiseForSonic ? "combat:shield:sonic" : "combat:shield:raised");
        }
        if (shouldRelease) {
            return new ShieldPlan(false, true, "combat:shield:release");
        }
        return new ShieldPlan(false, false, "combat:shield:idle");
    }

    public record ShieldPlan(boolean shouldRaise, boolean shouldRelease, String summaryCode) {
    }
}
