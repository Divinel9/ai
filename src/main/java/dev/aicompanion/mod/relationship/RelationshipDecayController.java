package dev.aicompanion.mod.relationship;

public final class RelationshipDecayController {
    private static final long DECAY_INTERVAL_TICKS = 72000L;
    private static final int MIN_TRUST = 5;
    private static final int MIN_FAMILIARITY = 0;
    private static final int MIN_COOPERATION = 0;
    static final long IDLE_DECAY_START_TICKS = 24000L;
    static final double DECAY_RATE_PER_DAY = 0.5D;
    static final double MIN_TRUST_AFTER_DECAY = 5.0D;
    static final double DECAY_EXEMPT_TRUST = 90.0D;
    static final double DECAY_EXEMPT_INTERACTIONS = 500.0D;
    static final long NEGLECT_THRESHOLD_TICKS = 72000L;
    static final double NEGLECT_PENALTY_RATE = 1.0D;

    private long lastDecayTick;

    public boolean shouldDecay(long currentTick) {
        return currentTick - this.lastDecayTick >= DECAY_INTERVAL_TICKS;
    }

    public void applyDecay(RelationshipState state, long currentTick) {
        if (!shouldDecay(currentTick) || state == null) return;
        this.lastDecayTick = currentTick;
        if (state.trust() > MIN_TRUST) {
            state.onPlayerCriticism(); // trust -1
        }
        if (state.familiarity() > MIN_FAMILIARITY) {
            state.onLongAbsence(1200L); // familiarity -1
        }
    }

    public long getLastDecayTick() {
        return this.lastDecayTick;
    }

    public void setLastDecayTick(long tick) {
        this.lastDecayTick = tick;
    }

    public void applyIdleDecay(RelationshipState state, long idleTicks) {
        if (state == null || idleTicks < IDLE_DECAY_START_TICKS || isDecayExempt(state.trust(), state.totalInteractions())) {
            return;
        }
        double daysIdle = idleTicks / 24000.0D;
        double decay = Math.max(0.0D, daysIdle * DECAY_RATE_PER_DAY);
        double targetTrust = Math.max(MIN_TRUST_AFTER_DECAY, state.trust() - decay);
        state.changeTrust(targetTrust - state.trust());
    }

    public boolean isDecayExempt(double trustLevel, long totalInteractions) {
        return trustLevel >= DECAY_EXEMPT_TRUST || totalInteractions >= DECAY_EXEMPT_INTERACTIONS;
    }

    public void applyNeglectPenalty(RelationshipState state, long noInteractionTicks) {
        if (state == null || noInteractionTicks < NEGLECT_THRESHOLD_TICKS) {
            return;
        }
        double periods = (noInteractionTicks - NEGLECT_THRESHOLD_TICKS) / 24000.0D;
        double penalty = Math.max(NEGLECT_PENALTY_RATE, periods * NEGLECT_PENALTY_RATE);
        state.changeTrust(-penalty);
        state.changeFamiliarity(-penalty);
        if (state.cooperation() > MIN_COOPERATION) {
            state.changeCooperation(-(penalty * 0.5D));
        }
    }
}
