package dev.aicompanion.mod.multiplayer;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.UUID;
import net.minecraft.entity.player.PlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Validates that only the owning player can command a companion in multiplayer.
 * Provides shared-companion mode support for future cooperative play.
 */
public final class CompanionOwnershipValidator {
    private static final Logger LOGGER = LoggerFactory.getLogger("ai-companion/ownership");

    private final MultiplayerCompanionManager companionManager;
    private boolean sharedModeEnabled = false;

    public CompanionOwnershipValidator(MultiplayerCompanionManager companionManager) {
        this.companionManager = companionManager;
    }

    /**
     * Check whether the given player is allowed to command the given companion.
     *
     * @param player    the player attempting to command
     * @param companion the target companion entity
     * @return true if the player is authorized
     */
    public boolean canCommand(PlayerEntity player, CompanionEntity companion) {
        if (player == null || companion == null) {
            return false;
        }
        UUID playerUuid = player.getUuid();
        UUID ownerUuid = companion.getOwnerUuid();

        if (ownerUuid == null) {
            // Unowned companion — allow the first player to claim
            LOGGER.debug("Companion has no owner; allowing command from {}", playerUuid);
            return true;
        }

        if (ownerUuid.equals(playerUuid)) {
            return true;
        }

        if (sharedModeEnabled) {
            LOGGER.debug("Shared mode: allowing {} to command companion owned by {}", playerUuid, ownerUuid);
            return true;
        }

        LOGGER.debug("Player {} denied command to companion owned by {}", playerUuid, ownerUuid);
        return false;
    }

    /**
     * Check if a player is the owner of the given companion.
     */
    public boolean isOwner(PlayerEntity player, CompanionEntity companion) {
        if (player == null || companion == null) {
            return false;
        }
        UUID ownerUuid = companion.getOwnerUuid();
        return ownerUuid != null && ownerUuid.equals(player.getUuid());
    }

    /**
     * Enable or disable shared companion mode.
     * When enabled, any player can command any companion.
     */
    public void setSharedModeEnabled(boolean enabled) {
        this.sharedModeEnabled = enabled;
        LOGGER.info("Shared companion mode {}", enabled ? "enabled" : "disabled");
    }

    /**
     * Check if shared companion mode is enabled.
     */
    public boolean isSharedModeEnabled() {
        return sharedModeEnabled;
    }
}
