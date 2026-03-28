package dev.aicompanion.mod.relationship;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.AiCompanionMod;

public final class RelationshipSystemIntegrator {
    static final int RELATIONSHIP_TICK_INTERVAL = 20;

    private final RelationshipDecayController decayController = new RelationshipDecayController();
    private final RelationshipMilestoneTracker milestoneTracker = new RelationshipMilestoneTracker();
    private final RelationshipNotificationEmitter notificationEmitter = new RelationshipNotificationEmitter();
    private final RelationshipSubsystemIntegrator relationshipSubsystemIntegrator = new RelationshipSubsystemIntegrator();

    public String tickRelationshipSystem(CompanionEntity companion, long gameTick) {
        if (companion == null || gameTick % RELATIONSHIP_TICK_INTERVAL != 0L) {
            return "relationship.tick.skip";
        }
        try {
            this.relationshipSubsystemIntegrator.tick(companion);
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[RelationshipSystemIntegrator] Swallowed exception", ignored);
        }
        RelationshipState state = companion.getRelationshipState();
        decayController.applyIdleDecay(state, gameTick);
        decayController.applyNeglectPenalty(state, gameTick);
        String milestone = this.milestoneTracker.checkMilestone(state.trust());
        return this.notificationEmitter.emitNotification(milestone.contains("milestone") ? "milestone" : "decay", state.trust());
    }
}
