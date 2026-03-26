package dev.aicompanion.mod.capability;

import java.util.List;

/**
 * Result of checking whether a specific skill+args combination is feasible.
 */
public record FeasibilityResult(
    boolean feasible,
    String reason,              // null if feasible; human-readable reason if not
    List<String> missingItems,  // items needed but not in inventory
    List<String> missingStations // stations needed but not nearby
) {

    public static final FeasibilityResult OK = new FeasibilityResult(true, null, List.of(), List.of());

    public static FeasibilityResult fail(String reason) {
        return new FeasibilityResult(false, reason, List.of(), List.of());
    }

    public static FeasibilityResult missingItems(List<String> items) {
        return new FeasibilityResult(false, "missing items: " + String.join(", ", items), items, List.of());
    }

    public static FeasibilityResult missingStation(String station) {
        return new FeasibilityResult(false, "need nearby " + station, List.of(), List.of(station));
    }
}
