package dev.aicompanion.mod.multiplayer;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Broadcasts companion-related events to relevant players in multiplayer.
 * Handles notifications for companion death, task completion, and danger alerts.
 */
public final class MultiplayerEventBroadcaster {
    private static final Logger LOGGER = LoggerFactory.getLogger("ai-companion/events");
    private static final double NEARBY_RANGE = 48.0;

    private final MultiplayerCompanionManager companionManager;

    public MultiplayerEventBroadcaster(MultiplayerCompanionManager companionManager) {
        this.companionManager = companionManager;
    }

    /**
     * Broadcast a companion death event to the owner.
     */
    public void broadcastCompanionDeath(CompanionEntity companion, MinecraftServer server) {
        if (companion == null || server == null) {
            return;
        }

        Optional<UUID> ownerUuid = companionManager.findOwner(companion);
        if (ownerUuid.isEmpty()) {
            LOGGER.debug("No owner found for dead companion, skipping death broadcast");
            return;
        }

        ServerPlayerEntity owner = server.getPlayerManager().getPlayer(ownerUuid.get());
        if (owner != null) {
            String message = String.format("[AI Companion] Your companion has been defeated!");
            owner.sendMessage(Text.literal(message), false);
            LOGGER.info("Notified player {} of companion death", owner.getName().getString());
        }

        companionManager.unregisterCompanion(ownerUuid.get());
    }

    /**
     * Broadcast a task completion event to the owner.
     */
    public void broadcastTaskCompletion(CompanionEntity companion, String taskDescription, MinecraftServer server) {
        if (companion == null || server == null) {
            return;
        }

        Optional<UUID> ownerUuid = companionManager.findOwner(companion);
        if (ownerUuid.isEmpty()) {
            return;
        }

        ServerPlayerEntity owner = server.getPlayerManager().getPlayer(ownerUuid.get());
        if (owner != null) {
            String message = String.format("[AI Companion] Task completed: %s",
                taskDescription == null ? "unknown task" : taskDescription);
            owner.sendMessage(Text.literal(message), true);
        }
    }

    /**
     * Broadcast a danger alert to the owner and nearby players.
     */
    public void broadcastDangerAlert(CompanionEntity companion, String dangerDescription, MinecraftServer server) {
        if (companion == null || server == null) {
            return;
        }

        Optional<UUID> ownerUuid = companionManager.findOwner(companion);
        String alertMessage = String.format("[AI Companion] Danger: %s",
            dangerDescription == null ? "unknown threat" : dangerDescription);
        Text alertText = Text.literal(alertMessage);

        // Notify the owner
        if (ownerUuid.isPresent()) {
            ServerPlayerEntity owner = server.getPlayerManager().getPlayer(ownerUuid.get());
            if (owner != null) {
                owner.sendMessage(alertText, false);
            }
        }

        // Also notify nearby players
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (ownerUuid.isPresent() && player.getUuid().equals(ownerUuid.get())) {
                continue; // Already notified
            }
            if (isNearCompanion(player, companion)) {
                player.sendMessage(alertText, false);
            }
        }
    }

    /**
     * Broadcast a status update to the companion's owner.
     */
    public void broadcastStatusUpdate(CompanionEntity companion, String statusMessage, MinecraftServer server) {
        if (companion == null || server == null || statusMessage == null) {
            return;
        }

        Optional<UUID> ownerUuid = companionManager.findOwner(companion);
        if (ownerUuid.isEmpty()) {
            return;
        }

        ServerPlayerEntity owner = server.getPlayerManager().getPlayer(ownerUuid.get());
        if (owner != null) {
            owner.sendMessage(Text.literal("[AI Companion] " + statusMessage), true);
        }
    }

    /**
     * Send a message to a specific player about their companion.
     */
    public void notifyPlayer(UUID playerUuid, String message, MinecraftServer server) {
        if (playerUuid == null || message == null || server == null) {
            return;
        }

        ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerUuid);
        if (player != null) {
            player.sendMessage(Text.literal("[AI Companion] " + message), false);
        }
    }

    private boolean isNearCompanion(ServerPlayerEntity player, CompanionEntity companion) {
        if (player.getWorld() != companion.getWorld()) {
            return false;
        }
        return player.squaredDistanceTo(companion) <= NEARBY_RANGE * NEARBY_RANGE;
    }
}
