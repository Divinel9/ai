package dev.aicompanion.mod.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Hook into combat events.
 * Detects damage dealt/taken, kill events, and health changes.
 */
public final class CombatIntegrationHook implements ModIntegrationManager.IntegrationHook {
    private static final Logger LOGGER = LoggerFactory.getLogger("CombatIntegrationHook");

    private boolean enabled;
    private final List<BiConsumer<String, Float>> damageListeners = new ArrayList<>();
    private final List<Consumer<String>> killListeners = new ArrayList<>();
    private final List<BiConsumer<Float, Float>> healthChangeListeners = new ArrayList<>();

    @Override
    public void enable() {
        this.enabled = true;
        LOGGER.info("Combat integration hook enabled");
    }

    @Override
    public void disable() {
        this.enabled = false;
        this.damageListeners.clear();
        this.killListeners.clear();
        this.healthChangeListeners.clear();
    }

    @Override
    public boolean isEnabled() {
        return this.enabled;
    }

    /**
     * Register a listener for damage events (sourceEntity, amount).
     * Returns 0 on success.
     */
    public int onDamage(BiConsumer<String, Float> listener) {
        try {
            this.damageListeners.add(listener);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register damage listener: {}", ex.getMessage());
            return -1;
        }
    }

    /**
     * Register a listener for kill events (killedEntityType).
     * Returns 0 on success.
     */
    public int onKill(Consumer<String> listener) {
        try {
            this.killListeners.add(listener);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register kill listener: {}", ex.getMessage());
            return -1;
        }
    }

    /**
     * Register a listener for health changes (oldHealth, newHealth).
     * Returns 0 on success.
     */
    public int onHealthChange(BiConsumer<Float, Float> listener) {
        try {
            this.healthChangeListeners.add(listener);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register health listener: {}", ex.getMessage());
            return -1;
        }
    }

    /** Fire damage event. */
    public void fireDamage(String sourceEntity, float amount) {
        if (!this.enabled) return;
        for (BiConsumer<String, Float> listener : this.damageListeners) {
            try {
                listener.accept(sourceEntity, amount);
            } catch (Exception ex) {
                LOGGER.error("Error in damage listener: {}", ex.getMessage());
            }
        }
    }

    /** Fire kill event. */
    public void fireKill(String killedEntityType) {
        if (!this.enabled) return;
        for (Consumer<String> listener : this.killListeners) {
            try {
                listener.accept(killedEntityType);
            } catch (Exception ex) {
                LOGGER.error("Error in kill listener: {}", ex.getMessage());
            }
        }
    }

    /** Fire health change event. */
    public void fireHealthChange(float oldHealth, float newHealth) {
        if (!this.enabled) return;
        for (BiConsumer<Float, Float> listener : this.healthChangeListeners) {
            try {
                listener.accept(oldHealth, newHealth);
            } catch (Exception ex) {
                LOGGER.error("Error in health listener: {}", ex.getMessage());
            }
        }
    }
}
