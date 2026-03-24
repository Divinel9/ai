package dev.aicompanion.mod.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Hook into inventory changes.
 * Detects item pickup, item drop, and equipment changes on the companion.
 */
public final class InventoryIntegrationHook implements ModIntegrationManager.IntegrationHook {
    private static final Logger LOGGER = LoggerFactory.getLogger("InventoryIntegrationHook");

    private boolean enabled;
    private final List<BiConsumer<String, Integer>> pickupListeners = new ArrayList<>();
    private final List<BiConsumer<String, Integer>> dropListeners = new ArrayList<>();
    private final List<BiConsumer<String, String>> equipmentChangeListeners = new ArrayList<>();

    @Override
    public void enable() {
        this.enabled = true;
        LOGGER.info("Inventory integration hook enabled");
    }

    @Override
    public void disable() {
        this.enabled = false;
        this.pickupListeners.clear();
        this.dropListeners.clear();
        this.equipmentChangeListeners.clear();
    }

    @Override
    public boolean isEnabled() {
        return this.enabled;
    }

    /**
     * Register a listener for item pickup events (itemId, count).
     * Returns 0 on success.
     */
    public int onItemPickup(BiConsumer<String, Integer> listener) {
        try {
            this.pickupListeners.add(listener);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register pickup listener: {}", ex.getMessage());
            return -1;
        }
    }

    /**
     * Register a listener for item drop events (itemId, count).
     * Returns 0 on success.
     */
    public int onItemDrop(BiConsumer<String, Integer> listener) {
        try {
            this.dropListeners.add(listener);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register drop listener: {}", ex.getMessage());
            return -1;
        }
    }

    /**
     * Register a listener for equipment changes (slot, newItemId).
     * Returns 0 on success.
     */
    public int onEquipmentChange(BiConsumer<String, String> listener) {
        try {
            this.equipmentChangeListeners.add(listener);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register equipment listener: {}", ex.getMessage());
            return -1;
        }
    }

    /** Fire item pickup event to all listeners. */
    public void firePickup(String itemId, int count) {
        if (!this.enabled) return;
        for (BiConsumer<String, Integer> listener : this.pickupListeners) {
            try {
                listener.accept(itemId, count);
            } catch (Exception ex) {
                LOGGER.error("Error in pickup listener: {}", ex.getMessage());
            }
        }
    }

    /** Fire item drop event to all listeners. */
    public void fireDrop(String itemId, int count) {
        if (!this.enabled) return;
        for (BiConsumer<String, Integer> listener : this.dropListeners) {
            try {
                listener.accept(itemId, count);
            } catch (Exception ex) {
                LOGGER.error("Error in drop listener: {}", ex.getMessage());
            }
        }
    }

    /** Fire equipment change event to all listeners. */
    public void fireEquipmentChange(String slot, String newItemId) {
        if (!this.enabled) return;
        for (BiConsumer<String, String> listener : this.equipmentChangeListeners) {
            try {
                listener.accept(slot, newItemId);
            } catch (Exception ex) {
                LOGGER.error("Error in equipment listener: {}", ex.getMessage());
            }
        }
    }
}
