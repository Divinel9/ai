package dev.aicompanion.mod.config;

import dev.aicompanion.mod.AiCompanionMod;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Watches the config file for external changes and triggers a reload.
 * Debounces rapid changes to avoid excessive reloads.
 */
public final class CompanionConfigWatcher {

    private static final long DEBOUNCE_MS = 500;
    private static final String CONFIG_FILE_NAME = "ai-companion.json";

    private final Path configDir;
    private final List<Consumer<CompanionConfig>> listeners = new ArrayList<>();
    private final AtomicBoolean running = new AtomicBoolean(false);
    private Thread watchThread;
    private long lastReloadTime;

    public CompanionConfigWatcher(Path configDir) {
        this.configDir = configDir;
    }

    /**
     * Registers a listener that will be called whenever the config file changes.
     */
    public void addListener(Consumer<CompanionConfig> listener) {
        if (listener != null) {
            this.listeners.add(listener);
        }
    }

    /**
     * Removes a previously registered listener.
     */
    public void removeListener(Consumer<CompanionConfig> listener) {
        this.listeners.remove(listener);
    }

    /**
     * Starts watching the config directory for changes in a background daemon thread.
     */
    public void start() {
        if (running.getAndSet(true)) {
            return;
        }
        if (!Files.isDirectory(configDir)) {
            AiCompanionMod.LOGGER.warn("Config directory does not exist: {}", configDir);
            running.set(false);
            return;
        }

        watchThread = new Thread(this::watchLoop, "AI-Companion-ConfigWatcher");
        watchThread.setDaemon(true);
        watchThread.start();
        AiCompanionMod.LOGGER.info("Config watcher started for {}", configDir);
    }

    /**
     * Stops the watcher thread.
     */
    public void stop() {
        running.set(false);
        if (watchThread != null) {
            watchThread.interrupt();
            watchThread = null;
        }
        AiCompanionMod.LOGGER.info("Config watcher stopped");
    }

    /**
     * Returns true if the watcher is currently running.
     */
    public boolean isRunning() {
        return running.get();
    }

    private void watchLoop() {
        try (WatchService watchService = FileSystems.getDefault().newWatchService()) {
            configDir.register(watchService,
                    StandardWatchEventKinds.ENTRY_MODIFY,
                    StandardWatchEventKinds.ENTRY_CREATE);

            while (running.get()) {
                WatchKey key;
                try {
                    key = watchService.take();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }

                boolean configChanged = false;
                for (WatchEvent<?> event : key.pollEvents()) {
                    WatchEvent.Kind<?> kind = event.kind();
                    if (kind == StandardWatchEventKinds.OVERFLOW) {
                        continue;
                    }
                    Path changed = (Path) event.context();
                    if (changed != null && CONFIG_FILE_NAME.equals(changed.getFileName().toString())) {
                        configChanged = true;
                    }
                }

                if (configChanged) {
                    long now = System.currentTimeMillis();
                    if (now - lastReloadTime >= DEBOUNCE_MS) {
                        lastReloadTime = now;
                        handleConfigChange();
                    }
                }

                boolean valid = key.reset();
                if (!valid) {
                    AiCompanionMod.LOGGER.warn("Config watch key is no longer valid");
                    break;
                }
            }
        } catch (IOException e) {
            AiCompanionMod.LOGGER.error("Config watcher encountered an error", e);
        } finally {
            running.set(false);
        }
    }

    private void handleConfigChange() {
        try {
            CompanionConfig reloaded = CompanionConfig.reload();
            AiCompanionMod.LOGGER.info("Config file changed — reloaded configuration");
            for (Consumer<CompanionConfig> listener : listeners) {
                try {
                    listener.accept(reloaded);
                } catch (Exception e) {
                    AiCompanionMod.LOGGER.warn("Config change listener threw an exception", e);
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.error("Failed to reload config after file change", e);
        }
    }
}
