package dev.aicompanion.mod.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Hook into network communication.
 * Handles client-server sync and custom packet registration.
 */
public final class NetworkIntegrationHook implements ModIntegrationManager.IntegrationHook {
    private static final Logger LOGGER = LoggerFactory.getLogger("NetworkIntegrationHook");

    private boolean enabled;
    private final Map<Identifier, List<Consumer<byte[]>>> packetHandlers = new ConcurrentHashMap<>();
    private final List<BiConsumer<Identifier, byte[]>> globalListeners = new CopyOnWriteArrayList<>();

    @Override
    public void enable() {
        this.enabled = true;
        LOGGER.info("Network integration hook enabled");
    }

    @Override
    public void disable() {
        this.enabled = false;
        this.packetHandlers.clear();
        this.globalListeners.clear();
    }

    @Override
    public boolean isEnabled() {
        return this.enabled;
    }

    /**
     * Register a handler for a specific custom packet channel.
     * Returns 0 on success.
     */
    public int registerPacketHandler(Identifier channel, Consumer<byte[]> handler) {
        try {
            this.packetHandlers.computeIfAbsent(channel, k -> new ArrayList<>()).add(handler);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register packet handler for {}: {}", channel, ex.getMessage());
            return -1;
        }
    }

    /**
     * Register a global listener that receives all custom packets.
     * Returns 0 on success.
     */
    public int registerGlobalListener(BiConsumer<Identifier, byte[]> listener) {
        try {
            this.globalListeners.add(listener);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register global network listener: {}", ex.getMessage());
            return -1;
        }
    }

    /**
     * Fire a received packet to channel-specific and global listeners.
     */
    public void firePacketReceived(Identifier channel, byte[] data) {
        if (!this.enabled) return;

        List<Consumer<byte[]>> handlers = this.packetHandlers.get(channel);
        if (handlers != null) {
            for (Consumer<byte[]> handler : handlers) {
                try {
                    handler.accept(data);
                } catch (Exception ex) {
                    LOGGER.error("Error in packet handler for {}: {}", channel, ex.getMessage());
                }
            }
        }

        for (BiConsumer<Identifier, byte[]> listener : this.globalListeners) {
            try {
                listener.accept(channel, data);
            } catch (Exception ex) {
                LOGGER.error("Error in global network listener: {}", ex.getMessage());
            }
        }
    }

    /**
     * Returns the number of registered channels.
     */
    public int channelCount() {
        return this.packetHandlers.size();
    }
}
