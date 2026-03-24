package dev.aicompanion.mod.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.util.math.BlockPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Hook into player events.
 * Detects movement, actions, deaths, and respawns.
 */
public final class PlayerIntegrationHook implements ModIntegrationManager.IntegrationHook {
    private static final Logger LOGGER = LoggerFactory.getLogger("PlayerIntegrationHook");

    private boolean enabled;
    private final List<BiConsumer<String, BlockPos>> movementListeners = new ArrayList<>();
    private final List<BiConsumer<String, String>> actionListeners = new ArrayList<>();
    private final List<Consumer<String>> deathListeners = new ArrayList<>();
    private final List<BiConsumer<String, BlockPos>> respawnListeners = new ArrayList<>();

    @Override
    public void enable() {
        this.enabled = true;
        LOGGER.info("Player integration hook enabled");
    }

    @Override
    public void disable() {
        this.enabled = false;
        this.movementListeners.clear();
        this.actionListeners.clear();
        this.deathListeners.clear();
        this.respawnListeners.clear();
    }

    @Override
    public boolean isEnabled() {
        return this.enabled;
    }

    /**
     * Register a movement listener (playerName, newPosition).
     * Returns 0 on success.
     */
    public int onMovement(BiConsumer<String, BlockPos> listener) {
        try {
            this.movementListeners.add(listener);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register movement listener: {}", ex.getMessage());
            return -1;
        }
    }

    /**
     * Register an action listener (playerName, actionType).
     * Returns 0 on success.
     */
    public int onAction(BiConsumer<String, String> listener) {
        try {
            this.actionListeners.add(listener);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register action listener: {}", ex.getMessage());
            return -1;
        }
    }

    /**
     * Register a death listener (playerName).
     * Returns 0 on success.
     */
    public int onDeath(Consumer<String> listener) {
        try {
            this.deathListeners.add(listener);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register death listener: {}", ex.getMessage());
            return -1;
        }
    }

    /**
     * Register a respawn listener (playerName, respawnPosition).
     * Returns 0 on success.
     */
    public int onRespawn(BiConsumer<String, BlockPos> listener) {
        try {
            this.respawnListeners.add(listener);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register respawn listener: {}", ex.getMessage());
            return -1;
        }
    }

    /** Fire movement event. */
    public void fireMovement(String playerName, BlockPos newPos) {
        if (!this.enabled) return;
        for (BiConsumer<String, BlockPos> listener : this.movementListeners) {
            try {
                listener.accept(playerName, newPos);
            } catch (Exception ex) {
                LOGGER.error("Error in movement listener: {}", ex.getMessage());
            }
        }
    }

    /** Fire action event. */
    public void fireAction(String playerName, String actionType) {
        if (!this.enabled) return;
        for (BiConsumer<String, String> listener : this.actionListeners) {
            try {
                listener.accept(playerName, actionType);
            } catch (Exception ex) {
                LOGGER.error("Error in action listener: {}", ex.getMessage());
            }
        }
    }

    /** Fire death event. */
    public void fireDeath(String playerName) {
        if (!this.enabled) return;
        for (Consumer<String> listener : this.deathListeners) {
            try {
                listener.accept(playerName);
            } catch (Exception ex) {
                LOGGER.error("Error in death listener: {}", ex.getMessage());
            }
        }
    }

    /** Fire respawn event. */
    public void fireRespawn(String playerName, BlockPos respawnPos) {
        if (!this.enabled) return;
        for (BiConsumer<String, BlockPos> listener : this.respawnListeners) {
            try {
                listener.accept(playerName, respawnPos);
            } catch (Exception ex) {
                LOGGER.error("Error in respawn listener: {}", ex.getMessage());
            }
        }
    }
}
