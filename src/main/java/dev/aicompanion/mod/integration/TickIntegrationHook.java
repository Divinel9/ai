package dev.aicompanion.mod.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.LongConsumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Hook into the server tick cycle.
 * Provides performance monitoring and system scheduling capabilities.
 */
public final class TickIntegrationHook implements ModIntegrationManager.IntegrationHook {
    private static final Logger LOGGER = LoggerFactory.getLogger("TickIntegrationHook");
    private static final int PERF_WINDOW = 100;

    private boolean enabled;
    private final List<LongConsumer> tickListeners = new ArrayList<>();
    private final List<Consumer<Double>> perfListeners = new ArrayList<>();
    private long tickCount;
    private long lastTickNano;
    private double avgTickMs;

    @Override
    public void enable() {
        this.enabled = true;
        this.tickCount = 0;
        this.lastTickNano = System.nanoTime();
        LOGGER.info("Tick integration hook enabled");
    }

    @Override
    public void disable() {
        this.enabled = false;
        this.tickListeners.clear();
        this.perfListeners.clear();
    }

    @Override
    public boolean isEnabled() {
        return this.enabled;
    }

    /**
     * Register a listener called every server tick (receives tick count).
     * Returns 0 on success.
     */
    public int onTick(LongConsumer listener) {
        try {
            this.tickListeners.add(listener);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register tick listener: {}", ex.getMessage());
            return -1;
        }
    }

    /**
     * Register a performance monitor (receives average tick ms every PERF_WINDOW ticks).
     * Returns 0 on success.
     */
    public int onPerformanceReport(Consumer<Double> listener) {
        try {
            this.perfListeners.add(listener);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register perf listener: {}", ex.getMessage());
            return -1;
        }
    }

    /**
     * Called each server tick to fire listeners and track performance.
     */
    public void fireTick() {
        if (!this.enabled) return;

        long now = System.nanoTime();
        double tickMs = (now - this.lastTickNano) / 1_000_000.0D;
        this.lastTickNano = now;
        this.tickCount++;

        this.avgTickMs = this.avgTickMs * 0.95D + tickMs * 0.05D;

        for (LongConsumer listener : this.tickListeners) {
            try {
                listener.accept(this.tickCount);
            } catch (Exception ex) {
                LOGGER.error("Error in tick listener: {}", ex.getMessage());
            }
        }

        if (this.tickCount % PERF_WINDOW == 0) {
            for (Consumer<Double> listener : this.perfListeners) {
                try {
                    listener.accept(this.avgTickMs);
                } catch (Exception ex) {
                    LOGGER.error("Error in perf listener: {}", ex.getMessage());
                }
            }
        }
    }

    public long getTickCount() {
        return this.tickCount;
    }

    public double getAverageTickMs() {
        return this.avgTickMs;
    }
}
