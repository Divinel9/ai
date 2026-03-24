package dev.aicompanion.mod.gather;

final class UtilityVaultManager {
    String emitCode(int vaults, boolean opened, int rewards) {
        return "utility:vault:vaults=" + Math.max(0, vaults)
            + ":opened=" + opened
            + ":rewards=" + Math.max(0, rewards);
    }
}
