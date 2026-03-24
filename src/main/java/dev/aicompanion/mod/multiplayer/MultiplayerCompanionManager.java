package dev.aicompanion.mod.multiplayer;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Manages companion entities per player in multiplayer.
 * Each player is allowed at most one active companion.
 */
public final class MultiplayerCompanionManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("ai-companion/multiplayer");
    private static final int MAX_COMPANIONS_PER_PLAYER = 1;

    private final Map<UUID, CompanionEntity> playerCompanionMap = new ConcurrentHashMap<>();

    /**
     * Register a companion for a player. Returns false if the player already has one.
     */
    public boolean registerCompanion(UUID playerUuid, CompanionEntity companion) {
        if (playerUuid == null || companion == null) {
            return false;
        }
        CompanionEntity existing = playerCompanionMap.get(playerUuid);
        if (existing != null && existing.isAlive()) {
            LOGGER.debug("Player {} already has an active companion, rejecting registration", playerUuid);
            return false;
        }
        playerCompanionMap.put(playerUuid, companion);
        LOGGER.info("Registered companion for player {}", playerUuid);
        return true;
    }

    /**
     * Unregister the companion for a player.
     */
    public void unregisterCompanion(UUID playerUuid) {
        if (playerUuid == null) {
            return;
        }
        CompanionEntity removed = playerCompanionMap.remove(playerUuid);
        if (removed != null) {
            LOGGER.info("Unregistered companion for player {}", playerUuid);
        }
    }

    /**
     * Get the companion entity for a player.
     */
    public Optional<CompanionEntity> getCompanion(UUID playerUuid) {
        if (playerUuid == null) {
            return Optional.empty();
        }
        CompanionEntity companion = playerCompanionMap.get(playerUuid);
        if (companion != null && !companion.isAlive()) {
            playerCompanionMap.remove(playerUuid);
            return Optional.empty();
        }
        return Optional.ofNullable(companion);
    }

    /**
     * Check if a player has an active companion.
     */
    public boolean hasCompanion(UUID playerUuid) {
        return getCompanion(playerUuid).isPresent();
    }

    /**
     * Handle a player joining the server. Clean up stale references.
     */
    public void onPlayerJoin(ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        UUID uuid = player.getUuid();
        CompanionEntity existing = playerCompanionMap.get(uuid);
        if (existing != null && !existing.isAlive()) {
            playerCompanionMap.remove(uuid);
            LOGGER.info("Cleaned up dead companion reference for joining player {}", uuid);
        }
    }

    /**
     * Handle a player leaving the server. The companion persists but is noted.
     */
    public void onPlayerLeave(ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        UUID uuid = player.getUuid();
        CompanionEntity companion = playerCompanionMap.get(uuid);
        if (companion != null && companion.isAlive()) {
            LOGGER.info("Player {} left; companion remains in world", uuid);
        }
    }

    /**
     * Get the number of active companions.
     */
    public int activeCompanionCount() {
        playerCompanionMap.entrySet().removeIf(entry -> !entry.getValue().isAlive());
        return playerCompanionMap.size();
    }

    /**
     * Find the owner UUID for a given companion entity.
     */
    public Optional<UUID> findOwner(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        for (Map.Entry<UUID, CompanionEntity> entry : playerCompanionMap.entrySet()) {
            if (entry.getValue() == companion) {
                return Optional.of(entry.getKey());
            }
        }
        return Optional.empty();
    }

    /**
     * Clear all companion registrations. Used on server shutdown.
     */
    public void clearAll() {
        playerCompanionMap.clear();
        LOGGER.info("Cleared all companion registrations");
    }
}
