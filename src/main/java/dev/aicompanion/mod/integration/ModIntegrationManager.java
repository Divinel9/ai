package dev.aicompanion.mod.integration;

import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Manages integrations with other mods.
 * Registers hooks, checks mod presence, and coordinates initialization.
 */
public final class ModIntegrationManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("ModIntegrationManager");
    private static final ModIntegrationManager INSTANCE = new ModIntegrationManager();

    private final Map<String, IntegrationHook> hooks = new LinkedHashMap<>();
    private boolean initialized;

    private ModIntegrationManager() {
    }

    public static ModIntegrationManager getInstance() {
        return INSTANCE;
    }

    /**
     * Register an integration hook under a unique id.
     * Returns 0 on success, -1 if id is already registered.
     */
    public int registerHook(String id, IntegrationHook hook) {
        if (this.hooks.containsKey(id)) {
            LOGGER.warn("Hook already registered: {}", id);
            return -1;
        }
        this.hooks.put(id, hook);
        LOGGER.info("Registered integration hook: {}", id);
        return 0;
    }

    /**
     * Unregister a hook by id. Returns 0 on success, -1 if not found.
     */
    public int unregisterHook(String id) {
        IntegrationHook removed = this.hooks.remove(id);
        if (removed == null) {
            return -1;
        }
        try {
            removed.disable();
        } catch (Exception ex) {
            LOGGER.error("Error disabling hook {}: {}", id, ex.getMessage());
        }
        return 0;
    }

    /**
     * Check if a mod with the given mod id is loaded.
     */
    public boolean isModPresent(String modId) {
        try {
            return FabricLoader.getInstance().isModLoaded(modId);
        } catch (Exception ex) {
            LOGGER.error("Error checking mod presence for {}: {}", modId, ex.getMessage());
            return false;
        }
    }

    /**
     * Initialize all registered hooks. Safe to call multiple times; only runs once.
     * Returns the number of successfully enabled hooks.
     */
    public int initializeAll() {
        if (this.initialized) {
            return 0;
        }
        this.initialized = true;
        int count = 0;
        for (Map.Entry<String, IntegrationHook> entry : this.hooks.entrySet()) {
            try {
                entry.getValue().enable();
                count++;
            } catch (Exception ex) {
                LOGGER.error("Failed to initialize hook {}: {}", entry.getKey(), ex.getMessage());
            }
        }
        LOGGER.info("Initialized {} integration hooks", count);
        return count;
    }

    /**
     * Disable all hooks and clear registrations.
     */
    public void shutdown() {
        for (Map.Entry<String, IntegrationHook> entry : this.hooks.entrySet()) {
            try {
                entry.getValue().disable();
            } catch (Exception ex) {
                LOGGER.error("Error shutting down hook {}: {}", entry.getKey(), ex.getMessage());
            }
        }
        this.hooks.clear();
        this.initialized = false;
    }

    public IntegrationHook getHook(String id) {
        return this.hooks.get(id);
    }

    public int hookCount() {
        return this.hooks.size();
    }

    /**
     * Common interface for all integration hooks.
     */
    public interface IntegrationHook {
        void enable();
        void disable();
        boolean isEnabled();
    }
}
