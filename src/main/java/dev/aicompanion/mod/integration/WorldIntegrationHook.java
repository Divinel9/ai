package dev.aicompanion.mod.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.util.math.BlockPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Hook into world events.
 * Detects block changes, entity spawns, and weather changes.
 */
public final class WorldIntegrationHook implements ModIntegrationManager.IntegrationHook {
    private static final Logger LOGGER = LoggerFactory.getLogger("WorldIntegrationHook");

    private boolean enabled;
    private final List<BiConsumer<BlockPos, String>> blockChangeListeners = new ArrayList<>();
    private final List<BiConsumer<String, BlockPos>> entitySpawnListeners = new ArrayList<>();
    private final List<Consumer<String>> weatherChangeListeners = new ArrayList<>();

    @Override
    public void enable() {
        this.enabled = true;
        LOGGER.info("World integration hook enabled");
    }

    @Override
    public void disable() {
        this.enabled = false;
        this.blockChangeListeners.clear();
        this.entitySpawnListeners.clear();
        this.weatherChangeListeners.clear();
    }

    @Override
    public boolean isEnabled() {
        return this.enabled;
    }

    /**
     * Register a listener for block changes (position, newBlockId).
     * Returns 0 on success.
     */
    public int onBlockChange(BiConsumer<BlockPos, String> listener) {
        try {
            this.blockChangeListeners.add(listener);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register block change listener: {}", ex.getMessage());
            return -1;
        }
    }

    /**
     * Register a listener for entity spawns (entityType, position).
     * Returns 0 on success.
     */
    public int onEntitySpawn(BiConsumer<String, BlockPos> listener) {
        try {
            this.entitySpawnListeners.add(listener);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register entity spawn listener: {}", ex.getMessage());
            return -1;
        }
    }

    /**
     * Register a listener for weather changes (weatherType: clear/rain/thunder).
     * Returns 0 on success.
     */
    public int onWeatherChange(Consumer<String> listener) {
        try {
            this.weatherChangeListeners.add(listener);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register weather listener: {}", ex.getMessage());
            return -1;
        }
    }

    /** Fire block change event. */
    public void fireBlockChange(BlockPos pos, String newBlockId) {
        if (!this.enabled) return;
        for (BiConsumer<BlockPos, String> listener : this.blockChangeListeners) {
            try {
                listener.accept(pos, newBlockId);
            } catch (Exception ex) {
                LOGGER.error("Error in block change listener: {}", ex.getMessage());
            }
        }
    }

    /** Fire entity spawn event. */
    public void fireEntitySpawn(String entityType, BlockPos pos) {
        if (!this.enabled) return;
        for (BiConsumer<String, BlockPos> listener : this.entitySpawnListeners) {
            try {
                listener.accept(entityType, pos);
            } catch (Exception ex) {
                LOGGER.error("Error in entity spawn listener: {}", ex.getMessage());
            }
        }
    }

    /** Fire weather change event. */
    public void fireWeatherChange(String weatherType) {
        if (!this.enabled) return;
        for (Consumer<String> listener : this.weatherChangeListeners) {
            try {
                listener.accept(weatherType);
            } catch (Exception ex) {
                LOGGER.error("Error in weather listener: {}", ex.getMessage());
            }
        }
    }
}
