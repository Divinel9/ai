package dev.aicompanion.mod.integration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Hook into configuration changes.
 * Supports hot-reload notification and validation of config values.
 */
public final class ConfigIntegrationHook implements ModIntegrationManager.IntegrationHook {
    private static final Logger LOGGER = LoggerFactory.getLogger("ConfigIntegrationHook");

    private boolean enabled;
    private final List<BiConsumer<String, Object>> changeListeners = new ArrayList<>();
    private final Map<String, Predicate<Object>> validators = new HashMap<>();

    @Override
    public void enable() {
        this.enabled = true;
        LOGGER.info("Config integration hook enabled");
    }

    @Override
    public void disable() {
        this.enabled = false;
        this.changeListeners.clear();
        this.validators.clear();
    }

    @Override
    public boolean isEnabled() {
        return this.enabled;
    }

    /**
     * Register a listener for config changes (key, newValue).
     * Returns 0 on success.
     */
    public int onConfigChange(BiConsumer<String, Object> listener) {
        try {
            this.changeListeners.add(listener);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register config listener: {}", ex.getMessage());
            return -1;
        }
    }

    /**
     * Register a validator for a specific config key.
     * Returns 0 on success, -1 if a validator already exists for that key.
     */
    public int registerValidator(String key, Predicate<Object> validator) {
        if (this.validators.containsKey(key)) {
            LOGGER.warn("Validator already registered for key: {}", key);
            return -1;
        }
        try {
            this.validators.put(key, validator);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register validator for {}: {}", key, ex.getMessage());
            return -1;
        }
    }

    /**
     * Validate a config value against the registered validator.
     * Returns true if valid or no validator is registered.
     */
    public boolean validate(String key, Object value) {
        Predicate<Object> validator = this.validators.get(key);
        if (validator == null) {
            return true;
        }
        try {
            return validator.test(value);
        } catch (Exception ex) {
            LOGGER.error("Error validating config key {}: {}", key, ex.getMessage());
            return false;
        }
    }

    /**
     * Fire a config change event. Validates first, then notifies listeners.
     * Returns 0 on success, -1 if validation fails.
     */
    public int fireConfigChange(String key, Object newValue) {
        if (!this.enabled) return 0;

        if (!validate(key, newValue)) {
            LOGGER.warn("Config change rejected for key {}: validation failed", key);
            return -1;
        }

        for (BiConsumer<String, Object> listener : this.changeListeners) {
            try {
                listener.accept(key, newValue);
            } catch (Exception ex) {
                LOGGER.error("Error in config change listener for {}: {}", key, ex.getMessage());
            }
        }
        return 0;
    }
}
