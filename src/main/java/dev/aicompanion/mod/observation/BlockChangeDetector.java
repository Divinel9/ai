package dev.aicompanion.mod.observation;

import java.util.List;

public record BlockChangeDetector(int changedBlocks, int placements, int removals, int stateUpdates) {
    public static BlockChangeDetector detect(List<String> changeCodes) {
        List<String> safeChanges = changeCodes == null ? List.of() : List.copyOf(changeCodes);
        int placements = ObservationRound2Support.countMatches(safeChanges, "place", "build");
        int removals = ObservationRound2Support.countMatches(safeChanges, "break", "remove");
        int stateUpdates = Math.max(0, safeChanges.size() - placements - removals);
        return new BlockChangeDetector(safeChanges.size(), placements, removals, stateUpdates);
    }

    public String statusCode() {
        return "observation:block_change:total=" + this.changedBlocks + ":placements=" + this.placements + ":removals=" + this.removals + ":state_updates=" + this.stateUpdates;
    }

    public String summary() {
        return "changes=" + this.changedBlocks + ",placements=" + this.placements + ",removals=" + this.removals;
    }
}
