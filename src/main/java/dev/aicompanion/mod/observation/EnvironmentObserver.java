package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.entity.CompanionEntity;

import java.util.List;

/**
 * Contract for a single observation channel.
 * Each observer scans a specific aspect of the environment
 * and returns prioritized results.
 */
public interface EnvironmentObserver {

    /** Unique identifier for this observer. */
    String id();

    /** Minimum interval between runs, in ticks. */
    int intervalTicks();

    /** Maximum number of results to retain per run. */
    int topK();

    /** Per-run time budget in microseconds. Advisory; not enforced. */
    int budgetMicros();

    /**
     * Scans the environment around the companion and returns observations.
     * Must NOT modify world state. Should be bounded in scan radius.
     *
     * @param companion the companion to observe from
     * @return list of observations, unordered (ObserverHub will sort/trim)
     */
    List<ObservationResult> observe(CompanionEntity companion);
}
