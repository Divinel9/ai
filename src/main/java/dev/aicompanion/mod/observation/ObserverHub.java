package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Central hub that manages all {@link EnvironmentObserver} instances.
 * <p>
 * Features:
 * <ul>
 *   <li>Staggered scheduling — each observer has its own nextRunTick with an initial offset</li>
 *   <li>Per-observer budget — observers are skipped when the frame budget is exhausted</li>
 *   <li>Top-k caching — each observer's latest results are cached and trimmed to its topK</li>
 * </ul>
 * <p>
 * NOT using {@code worldTick % interval == 0}. Each slot tracks its own next-run tick.
 */
public final class ObserverHub {

    // ── ObserverSlot ────────────────────────────────────────────────────────

    private static final class ObserverSlot {
        final EnvironmentObserver observer;
        long nextRunTick;
        ObservationBundle latest;

        ObserverSlot(EnvironmentObserver observer, long initialOffset) {
            this.observer = observer;
            this.nextRunTick = initialOffset;
            this.latest = new ObservationBundle(observer.id(), 0, List.of());
        }
    }

    // ── State ───────────────────────────────────────────────────────────────

    private final List<ObserverSlot> slots = new ArrayList<>();

    // ── Registration ────────────────────────────────────────────────────────

    /**
     * Registers an observer with a staggered initial offset.
     * Call this during companion initialization.
     *
     * @param observer      the observer to register
     * @param initialOffset the tick offset for the first run (stagger)
     */
    public void register(EnvironmentObserver observer, long initialOffset) {
        slots.add(new ObserverSlot(observer, initialOffset));
    }

    /**
     * Creates and registers the default set of 6 observers with staggered offsets.
     */
    public void registerDefaults() {
        register(new ThreatObserverImpl(), 0);
        register(new ResourceObserverImpl(), 5);
        register(new StructureObserverImpl(), 10);
        register(new AnimalObserverImpl(), 15);
        register(new LightObserverImpl(), 20);
        register(new PortalObserverImpl(), 25);
    }

    // ── Tick ────────────────────────────────────────────────────────────────

    /**
     * Runs due observers within the given frame budget.
     * Observers that exceed the budget are deferred to the next eligible tick.
     *
     * @param companion         the companion to observe from
     * @param worldTick         current world tick
     * @param frameBudgetMicros maximum microseconds to spend this tick
     */
    public void tickBudgeted(CompanionEntity companion, long worldTick, int frameBudgetMicros) {
        int consumed = 0;
        for (ObserverSlot slot : slots) {
            if (worldTick < slot.nextRunTick) {
                continue;
            }
            if (consumed >= frameBudgetMicros) {
                break;
            }

            long startNanos = System.nanoTime();
            List<ObservationResult> results;
            try {
                results = slot.observer.observe(companion);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.warn("[ObserverHub] {} threw: {}", slot.observer.id(), e.getMessage());
                results = List.of();
            }
            long elapsedMicros = (System.nanoTime() - startNanos) / 1000L;
            consumed += (int) elapsedMicros;

            // Sort by priority descending, limit to topK
            int topK = slot.observer.topK();
            List<ObservationResult> trimmed = results.stream()
                .sorted(Comparator.comparingInt(ObservationResult::priority).reversed())
                .limit(topK)
                .toList();

            slot.latest = new ObservationBundle(slot.observer.id(), worldTick, trimmed);
            slot.nextRunTick = worldTick + slot.observer.intervalTicks();
        }
    }

    // ── Query ───────────────────────────────────────────────────────────────

    /**
     * Returns the top-k threat observations across all observers.
     * Threats are results with type containing "hostile", "creeper", or "threat".
     */
    public List<ObservationResult> getTopThreats(int k) {
        List<ObservationResult> threats = new ArrayList<>();
        for (ObserverSlot slot : slots) {
            if (slot.latest == null) continue;
            for (ObservationResult r : slot.latest.results()) {
                String type = r.type().toLowerCase(java.util.Locale.ROOT);
                if (type.contains("hostile") || type.contains("creeper") || type.contains("threat")) {
                    threats.add(r);
                }
            }
        }
        threats.sort(Comparator.comparingInt(ObservationResult::priority).reversed());
        return threats.size() <= k ? threats : threats.subList(0, k);
    }

    /**
     * Returns the top-k resource observations across all observers.
     * Resources are results with type containing "ore", "crop", "container", or "resource".
     */
    public List<ObservationResult> getTopResources(int k) {
        List<ObservationResult> resources = new ArrayList<>();
        for (ObserverSlot slot : slots) {
            if (slot.latest == null) continue;
            for (ObservationResult r : slot.latest.results()) {
                String type = r.type().toLowerCase(java.util.Locale.ROOT);
                if (type.contains("ore") || type.contains("crop") || type.contains("container")
                    || type.contains("resource")) {
                    resources.add(r);
                }
            }
        }
        resources.sort(Comparator.comparingInt(ObservationResult::priority).reversed());
        return resources.size() <= k ? resources : resources.subList(0, k);
    }

    /**
     * Returns all active (non-empty) observation bundles.
     */
    public List<ObservationBundle> getAllActive() {
        List<ObservationBundle> active = new ArrayList<>();
        for (ObserverSlot slot : slots) {
            if (slot.latest != null && !slot.latest.results().isEmpty()) {
                active.add(slot.latest);
            }
        }
        return Collections.unmodifiableList(active);
    }

    /**
     * Returns the latest bundle for a specific observer, or null if not found.
     */
    public ObservationBundle getBundle(String observerId) {
        for (ObserverSlot slot : slots) {
            if (slot.observer.id().equals(observerId)) {
                return slot.latest;
            }
        }
        return null;
    }

    /**
     * Clears all transient observation data. Used during lifecycle reset.
     */
    public void clearTransient() {
        for (ObserverSlot slot : slots) {
            slot.latest = new ObservationBundle(slot.observer.id(), 0, List.of());
            slot.nextRunTick = 0;
        }
    }

    /**
     * Creates a fresh snapshot of all current observations for scan_area usage.
     */
    public Map<String, ObservationBundle> freshSnapshot() {
        java.util.LinkedHashMap<String, ObservationBundle> snapshot = new java.util.LinkedHashMap<>();
        for (ObserverSlot slot : slots) {
            if (slot.latest != null) {
                snapshot.put(slot.observer.id(), slot.latest);
            }
        }
        return Collections.unmodifiableMap(snapshot);
    }
}
