package dev.aicompanion.mod.observation;

import java.util.List;

/**
 * Cached bundle of observation results from a single observer run.
 *
 * @param observerId    the observer that produced these results
 * @param producedAtTick the world tick when the observation was made
 * @param results       top-k results sorted by priority descending
 */
public record ObservationBundle(
    String observerId,
    long producedAtTick,
    List<ObservationResult> results
) {}
