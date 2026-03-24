package dev.aicompanion.mod.relationship;

public final class RelationshipDecayPreventer {
    private final RelationshipDecayController decayController = new RelationshipDecayController();

    public PreventerPlan plan(RelationshipState state, long idleTicks, boolean recentInteraction) {
        boolean decayRisk = state != null && idleTicks >= RelationshipDecayController.IDLE_DECAY_START_TICKS
            && !this.decayController.isDecayExempt(state.trust(), state.totalInteractions());
        String action = recentInteraction ? "maintain" : decayRisk ? "reconnect" : "steady";
        return new PreventerPlan(decayRisk, action, Math.max(0L, idleTicks));
    }

    public record PreventerPlan(boolean decayRisk, String action, long idleTicks) {
    }
}
