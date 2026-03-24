package dev.aicompanion.mod.gather;

final class UtilityPortalBuilder {
    String emitCode(String dimension, int obsidian, boolean ignitionReady) {
        return "utility:portal_build:dimension=" + (dimension == null || dimension.isBlank() ? "nether" : dimension.toLowerCase(java.util.Locale.ROOT))
            + ":obsidian=" + Math.max(0, obsidian)
            + ":ignite=" + ignitionReady;
    }
}
