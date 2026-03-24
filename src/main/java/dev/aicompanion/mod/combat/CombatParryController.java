package dev.aicompanion.mod.combat;

public final class CombatParryController {
    private static final long PARRY_WINDOW_TICKS = 6L;

    public ParryResult evaluate(long shieldRaiseTick, long impactTick, boolean shieldRaised) {
        long delta = Math.max(0L, impactTick - shieldRaiseTick);
        boolean success = shieldRaised && delta <= PARRY_WINDOW_TICKS;
        long counterWindow = success ? 10L : 0L;
        return new ParryResult(success, counterWindow, success ? "counter_ready" : "late_block");
    }

    public record ParryResult(boolean success, long counterWindowTicks, String reason) {
    }
}
