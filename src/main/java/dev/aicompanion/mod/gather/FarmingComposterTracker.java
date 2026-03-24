package dev.aicompanion.mod.gather;

final class FarmingComposterTracker {
    String emitCode(int composters, int filled, int stock) {
        return "farm:composter_track:composters=" + Math.max(0, composters)
            + ":filled=" + Math.max(0, filled)
            + ":stock=" + Math.max(0, stock)
            + ":need=" + Math.max(0, composters - filled);
    }
}
