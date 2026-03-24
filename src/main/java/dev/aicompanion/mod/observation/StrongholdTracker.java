package dev.aicompanion.mod.observation;

import java.util.List;

public record StrongholdTracker(boolean detected, int portalFrames, int libraryCount, int confidence) {
    public static StrongholdTracker analyze(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int frames = ObservationRound2Support.countMatches(safeBlocks, "end_portal_frame");
        int libraries = ObservationRound2Support.countMatches(safeBlocks, "bookshelf");
        int confidence = Math.max(0, Math.min(100, frames * 20 + libraries * 10));
        return new StrongholdTracker(frames > 0 || libraries >= 8, frames, libraries / 8, confidence);
    }

    public String statusCode() {
        return "observation:stronghold:detected=" + this.detected + ":portal_frames=" + this.portalFrames + ":libraries=" + this.libraryCount + ":confidence=" + this.confidence;
    }

    public String summary() {
        return "detected=" + this.detected + ",frames=" + this.portalFrames + ",confidence=" + this.confidence;
    }
}
