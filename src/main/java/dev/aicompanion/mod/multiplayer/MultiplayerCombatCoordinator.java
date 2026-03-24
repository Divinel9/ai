package dev.aicompanion.mod.multiplayer;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.entity.LivingEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Coordinates combat actions among multiple companions in multiplayer.
 * Prevents multiple companions from piling onto the same target
 * and enables simple team formation.
 */
public final class MultiplayerCombatCoordinator {
    private static final Logger LOGGER = LoggerFactory.getLogger("ai-companion/combat-coord");
    private static final int MAX_COMPANIONS_PER_TARGET = 2;

    /** Maps target entity UUID -> list of companion UUIDs attacking it. */
    private final Map<UUID, List<UUID>> targetAssignments = new ConcurrentHashMap<>();

    /**
     * Request permission for a companion to attack a target.
     * Returns true if the companion is allowed, false if the target
     * already has the maximum number of companions assigned.
     *
     * @param companion the companion requesting to attack
     * @param target    the target entity
     * @return true if the attack assignment is granted
     */
    public boolean requestAttack(CompanionEntity companion, LivingEntity target) {
        if (companion == null || target == null) {
            return false;
        }

        UUID targetUuid = target.getUuid();
        UUID companionUuid = companion.getUuid();

        List<UUID> assignees = targetAssignments.computeIfAbsent(targetUuid, k -> new ArrayList<>());

        // Already assigned to this target
        if (assignees.contains(companionUuid)) {
            return true;
        }

        // Clean up dead assignments
        assignees.removeIf(uuid -> !isCompanionAlive(uuid, companion));

        if (assignees.size() >= MAX_COMPANIONS_PER_TARGET) {
            LOGGER.debug("Target {} already has {} companions assigned, rejecting {}",
                targetUuid, assignees.size(), companionUuid);
            return false;
        }

        assignees.add(companionUuid);
        LOGGER.debug("Assigned companion {} to target {}", companionUuid, targetUuid);
        return true;
    }

    /**
     * Release a companion's assignment from a target.
     */
    public void releaseTarget(CompanionEntity companion, LivingEntity target) {
        if (companion == null || target == null) {
            return;
        }

        UUID targetUuid = target.getUuid();
        UUID companionUuid = companion.getUuid();

        List<UUID> assignees = targetAssignments.get(targetUuid);
        if (assignees != null) {
            assignees.remove(companionUuid);
            if (assignees.isEmpty()) {
                targetAssignments.remove(targetUuid);
            }
        }
    }

    /**
     * Release all target assignments for a companion (e.g., on death or dismissal).
     */
    public void releaseAllTargets(CompanionEntity companion) {
        if (companion == null) {
            return;
        }

        UUID companionUuid = companion.getUuid();
        targetAssignments.values().forEach(list -> list.remove(companionUuid));
        targetAssignments.entrySet().removeIf(entry -> entry.getValue().isEmpty());
    }

    /**
     * Suggest an alternative target for a companion when their preferred
     * target is already saturated.
     *
     * @param companion      the companion looking for a target
     * @param nearbyHostiles list of nearby hostile entities
     * @return a suggested target, or null if all are saturated
     */
    public LivingEntity suggestAlternativeTarget(
        CompanionEntity companion,
        List<LivingEntity> nearbyHostiles
    ) {
        if (companion == null || nearbyHostiles == null || nearbyHostiles.isEmpty()) {
            return null;
        }

        for (LivingEntity hostile : nearbyHostiles) {
            UUID targetUuid = hostile.getUuid();
            List<UUID> assignees = targetAssignments.getOrDefault(targetUuid, List.of());
            if (assignees.size() < MAX_COMPANIONS_PER_TARGET) {
                return hostile;
            }
        }

        return null;
    }

    /**
     * Get the number of companions currently attacking a specific target.
     */
    public int getAssignmentCount(LivingEntity target) {
        if (target == null) {
            return 0;
        }
        List<UUID> assignees = targetAssignments.get(target.getUuid());
        return assignees == null ? 0 : assignees.size();
    }

    /**
     * Clean up all assignments (e.g., on server tick or world unload).
     */
    public void cleanupStaleAssignments() {
        targetAssignments.entrySet().removeIf(entry -> entry.getValue().isEmpty());
    }

    private boolean isCompanionAlive(UUID companionUuid, CompanionEntity referenceCompanion) {
        // In a full implementation, this would look up the entity in the world.
        // For now, we only validate non-null UUIDs.
        return companionUuid != null;
    }
}
