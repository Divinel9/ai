package dev.aicompanion.mod.event;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Central event bus for companion mod events.
 * Supports priority ordering, synchronous and asynchronous dispatch.
 */
public final class CompanionEventBus {
    private static final Logger LOGGER = LoggerFactory.getLogger("CompanionEventBus");
    private static final CompanionEventBus INSTANCE = new CompanionEventBus();

    private final Map<Class<? extends CompanionEvent>, CopyOnWriteArrayList<ListenerEntry<?>>> listeners =
            new ConcurrentHashMap<>();
    private final ExecutorService asyncExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "CompanionEventBus-Async");
        t.setDaemon(true);
        return t;
    });

    private CompanionEventBus() {
    }

    public static CompanionEventBus getInstance() {
        return INSTANCE;
    }

    /**
     * Register a listener for a specific event type with default priority 0.
     */
    public <T extends CompanionEvent> void register(Class<T> eventType, Consumer<T> listener) {
        register(eventType, listener, 0);
    }

    /**
     * Register a listener with a priority. Higher priority listeners run first.
     */
    public <T extends CompanionEvent> void register(Class<T> eventType, Consumer<T> listener, int priority) {
        CopyOnWriteArrayList<ListenerEntry<?>> entries =
                this.listeners.computeIfAbsent(eventType, k -> new CopyOnWriteArrayList<>());
        entries.add(new ListenerEntry<>(listener, priority));
        List<ListenerEntry<?>> sorted = new ArrayList<>(entries);
        sorted.sort(Comparator.comparingInt((ListenerEntry<?> e) -> e.priority).reversed());
        entries.clear();
        entries.addAll(sorted);
    }

    /**
     * Unregister a specific listener.
     */
    public <T extends CompanionEvent> void unregister(Class<T> eventType, Consumer<T> listener) {
        CopyOnWriteArrayList<ListenerEntry<?>> entries = this.listeners.get(eventType);
        if (entries != null) {
            entries.removeIf(e -> e.listener == listener);
        }
    }

    /**
     * Fire an event synchronously. Returns the event (which may be cancelled).
     */
    @SuppressWarnings("unchecked")
    public <T extends CompanionEvent> T fire(T event) {
        CopyOnWriteArrayList<ListenerEntry<?>> entries = this.listeners.get(event.getClass());
        if (entries == null || entries.isEmpty()) {
            return event;
        }
        for (ListenerEntry<?> entry : entries) {
            if (event.isCancelled()) {
                break;
            }
            try {
                ((Consumer<T>) entry.listener).accept(event);
            } catch (Exception ex) {
                LOGGER.error("Error in event listener for {}: {}", event.getType(), ex.getMessage());
            }
        }
        return event;
    }

    /**
     * Fire an event asynchronously. The event is dispatched on a background thread.
     */
    public <T extends CompanionEvent> void fireAsync(T event) {
        this.asyncExecutor.submit(() -> fire(event));
    }

    /**
     * Remove all listeners for a specific event type.
     */
    public void clearListeners(Class<? extends CompanionEvent> eventType) {
        this.listeners.remove(eventType);
    }

    /**
     * Remove all registered listeners.
     */
    public void clearAll() {
        this.listeners.clear();
    }

    /**
     * Returns the number of registered listeners for a given event type.
     */
    public int listenerCount(Class<? extends CompanionEvent> eventType) {
        CopyOnWriteArrayList<ListenerEntry<?>> entries = this.listeners.get(eventType);
        return entries == null ? 0 : entries.size();
    }

    private record ListenerEntry<T extends CompanionEvent>(Consumer<T> listener, int priority) {
    }
}
