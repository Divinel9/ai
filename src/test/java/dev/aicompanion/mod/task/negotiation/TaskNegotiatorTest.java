package dev.aicompanion.mod.task.negotiation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.TaskPriority;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

final class TaskNegotiatorTest {
    private final TaskNegotiator negotiator = new TaskNegotiator();

    @Test
    void playerRequestWinsWhenSafe() {
        assertEquals("mine", negotiator.negotiate("mine", "flee", 0.8D));
    }

    @Test
    void survivalOverridesWhenCritical() {
        assertEquals("flee", negotiator.negotiate("mine", "flee", 0.1D));
    }

    @Test
    void autoTaskIsUsedWhenPlayerRequestMissing() {
        assertEquals("flee", negotiator.negotiate(null, "flee", 0.8D));
    }

    @Test
    void sharedModePrioritizesOwnerAndStrongerRequest() {
        UUID owner = UUID.randomUUID();
        UUID collaborator = UUID.randomUUID();
        UUID outsider = UUID.randomUUID();

        Map<UUID, Double> weights = negotiator.prioritizePlayers(owner, Set.of(collaborator), java.util.List.of(owner, collaborator, outsider));
        assertTrue(weights.get(owner) > weights.get(collaborator));
        assertTrue(weights.get(collaborator) > weights.get(outsider));

        TaskNegotiator.OptionalDecision decision = negotiator.decideSharedCommand(
            owner,
            Set.of(collaborator),
            Map.of(
                owner, TaskPriority.NORMAL,
                collaborator, TaskPriority.CRITICAL,
                outsider, TaskPriority.CRITICAL
            )
        );
        assertEquals(collaborator, decision.playerId());
    }

    @Test
    void broadcastAndDelegationStayBounded() {
        UUID companionId = UUID.randomUUID();
        UUID owner = UUID.randomUUID();
        UUID requester = UUID.randomUUID();

        assertTrue(negotiator.broadcastSignal(companionId, "hazard", "lava", 10L, 16.0D));
        assertEquals(1, negotiator.recentSignals(20L).size());
        assertTrue(negotiator.requestDelegation(owner, requester, companionId, "build_wall", 30L));
        assertTrue(negotiator.approveDelegation(owner, companionId, "build_wall", 40L));
        assertEquals(List.of("build_wall"), negotiator.activeDelegations(companionId, 50L).stream().map(TaskNegotiator.DelegationRequest::taskId).toList());
    }
}
