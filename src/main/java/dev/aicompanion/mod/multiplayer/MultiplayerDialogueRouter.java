package dev.aicompanion.mod.multiplayer;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Routes chat messages to the correct companion in multiplayer.
 * Ensures each player's messages only reach their own companion,
 * and handles nearby-companion detection for proximity-based interaction.
 */
public final class MultiplayerDialogueRouter {
    private static final Logger LOGGER = LoggerFactory.getLogger("ai-companion/dialogue-router");
    private static final double MAX_DIALOGUE_DISTANCE = 32.0;

    private final MultiplayerCompanionManager companionManager;
    private final CompanionOwnershipValidator ownershipValidator;

    public MultiplayerDialogueRouter(
        MultiplayerCompanionManager companionManager,
        CompanionOwnershipValidator ownershipValidator
    ) {
        this.companionManager = companionManager;
        this.ownershipValidator = ownershipValidator;
    }

    /**
     * Route a chat message from a player to their companion.
     *
     * @param player  the player sending the message
     * @param message the chat message text
     * @return the companion that should receive the message, or empty if none
     */
    public Optional<CompanionEntity> routeMessage(ServerPlayerEntity player, String message) {
        if (player == null || message == null || message.isBlank()) {
            return Optional.empty();
        }

        UUID playerUuid = player.getUuid();
        Optional<CompanionEntity> ownCompanion = companionManager.getCompanion(playerUuid);

        if (ownCompanion.isPresent()) {
            CompanionEntity companion = ownCompanion.get();
            if (isWithinDialogueRange(player, companion)) {
                LOGGER.debug("Routing message from {} to their companion", player.getName().getString());
                return ownCompanion;
            }
            LOGGER.debug("Player {}'s companion is out of dialogue range ({} blocks)",
                player.getName().getString(), MAX_DIALOGUE_DISTANCE);
        }

        return Optional.empty();
    }

    /**
     * Detect the nearest companion that the player can interact with.
     * In shared mode, this may return a companion owned by another player.
     */
    public Optional<CompanionEntity> findNearbyCompanion(ServerPlayerEntity player) {
        if (player == null) {
            return Optional.empty();
        }

        // First, check the player's own companion
        Optional<CompanionEntity> ownCompanion = companionManager.getCompanion(player.getUuid());
        if (ownCompanion.isPresent() && isWithinDialogueRange(player, ownCompanion.get())) {
            return ownCompanion;
        }

        // In shared mode, search for any nearby companion the player can command
        if (ownershipValidator.isSharedModeEnabled()) {
            return findNearestAccessibleCompanion(player);
        }

        return Optional.empty();
    }

    /**
     * Check if the player is the intended recipient of a companion's response.
     */
    public boolean isIntendedRecipient(ServerPlayerEntity player, CompanionEntity companion) {
        if (player == null || companion == null) {
            return false;
        }
        return ownershipValidator.canCommand(player, companion);
    }

    private boolean isWithinDialogueRange(ServerPlayerEntity player, CompanionEntity companion) {
        if (player.getWorld() != companion.getWorld()) {
            return false;
        }
        return player.squaredDistanceTo(companion) <= MAX_DIALOGUE_DISTANCE * MAX_DIALOGUE_DISTANCE;
    }

    private Optional<CompanionEntity> findNearestAccessibleCompanion(ServerPlayerEntity player) {
        // Search entities near the player for any CompanionEntity the player can command
        var nearbyEntities = player.getWorld().getEntitiesByClass(
            CompanionEntity.class,
            player.getBoundingBox().expand(MAX_DIALOGUE_DISTANCE),
            entity -> entity.isAlive() && ownershipValidator.canCommand(player, entity)
        );

        return nearbyEntities.stream()
            .min((a, b) -> Double.compare(
                player.squaredDistanceTo(a),
                player.squaredDistanceTo(b)
            ));
    }
}
