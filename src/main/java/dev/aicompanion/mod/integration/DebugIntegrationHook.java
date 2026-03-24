package dev.aicompanion.mod.integration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Debug hooks for the companion mod.
 * Provides logging, state inspection, and performance profiling.
 */
public final class DebugIntegrationHook implements ModIntegrationManager.IntegrationHook {
    private static final Logger LOGGER = LoggerFactory.getLogger("DebugIntegrationHook");
    private static final int MAX_LOG_ENTRIES = 500;

    private boolean enabled;
    private final List<String> logBuffer = new ArrayList<>();
    private final Map<String, Supplier<String>> stateInspectors = new LinkedHashMap<>();
    private final Map<String, Long> profilingTimers = new LinkedHashMap<>();
    private final List<Consumer<String>> logListeners = new ArrayList<>();

    @Override
    public void enable() {
        this.enabled = true;
        LOGGER.info("Debug integration hook enabled");
    }

    @Override
    public void disable() {
        this.enabled = false;
        this.logBuffer.clear();
        this.stateInspectors.clear();
        this.profilingTimers.clear();
        this.logListeners.clear();
    }

    @Override
    public boolean isEnabled() {
        return this.enabled;
    }

    /**
     * Log a debug message. Also notifies log listeners.
     * Returns 0 on success.
     */
    public int log(String message) {
        if (!this.enabled) return 0;
        try {
            String entry = System.currentTimeMillis() + " | " + message;
            if (this.logBuffer.size() >= MAX_LOG_ENTRIES) {
                this.logBuffer.remove(0);
            }
            this.logBuffer.add(entry);
            for (Consumer<String> listener : this.logListeners) {
                try {
                    listener.accept(entry);
                } catch (Exception ex) {
                    LOGGER.error("Error in log listener: {}", ex.getMessage());
                }
            }
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Error logging debug message: {}", ex.getMessage());
            return -1;
        }
    }

    /**
     * Register a log listener.
     * Returns 0 on success.
     */
    public int onLog(Consumer<String> listener) {
        try {
            this.logListeners.add(listener);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register log listener: {}", ex.getMessage());
            return -1;
        }
    }

    /**
     * Register a state inspector that provides the current state of a named component.
     * Returns 0 on success.
     */
    public int registerStateInspector(String name, Supplier<String> inspector) {
        try {
            this.stateInspectors.put(name, inspector);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register state inspector {}: {}", name, ex.getMessage());
            return -1;
        }
    }

    /**
     * Inspect the state of a named component.
     * Returns the state string, or null if not found.
     */
    public String inspectState(String name) {
        Supplier<String> inspector = this.stateInspectors.get(name);
        if (inspector == null) {
            return null;
        }
        try {
            return inspector.get();
        } catch (Exception ex) {
            LOGGER.error("Error inspecting state {}: {}", name, ex.getMessage());
            return "ERROR: " + ex.getMessage();
        }
    }

    /**
     * Inspect all registered states.
     */
    public Map<String, String> inspectAllStates() {
        Map<String, String> result = new LinkedHashMap<>();
        for (Map.Entry<String, Supplier<String>> entry : this.stateInspectors.entrySet()) {
            result.put(entry.getKey(), inspectState(entry.getKey()));
        }
        return result;
    }

    /**
     * Start a profiling timer with the given label.
     */
    public void startProfile(String label) {
        if (!this.enabled) return;
        this.profilingTimers.put(label, System.nanoTime());
    }

    /**
     * End a profiling timer and return elapsed milliseconds. Returns -1 if no timer found.
     */
    public double endProfile(String label) {
        if (!this.enabled) return -1;
        Long start = this.profilingTimers.remove(label);
        if (start == null) {
            return -1;
        }
        double elapsed = (System.nanoTime() - start) / 1_000_000.0D;
        log("PROFILE [" + label + "] " + String.format("%.3f", elapsed) + "ms");
        return elapsed;
    }

    /**
     * Get the recent log entries.
     */
    public List<String> getRecentLogs(int count) {
        int size = this.logBuffer.size();
        int start = Math.max(0, size - count);
        return new ArrayList<>(this.logBuffer.subList(start, size));
    }

    /**
     * Clear the log buffer.
     */
    public void clearLogs() {
        this.logBuffer.clear();
    }
}
