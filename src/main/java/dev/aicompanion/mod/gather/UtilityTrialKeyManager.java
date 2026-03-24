package dev.aicompanion.mod.gather;

final class UtilityTrialKeyManager {
    String emitCode(int keys, int vaults, boolean ominous) {
        return "utility:trial_key:keys=" + Math.max(0, keys)
            + ":vaults=" + Math.max(0, vaults)
            + ":ominous=" + ominous;
    }
}
