package dev.aicompanion.mod.gather;

final class UtilityDecoratedPotManager {
    String emitCode(String loot, int pots, boolean cracked) {
        return "utility:decorated_pot:loot=" + GatherStringSupport.normalize(loot, "sherd")
            + ":pots=" + Math.max(0, pots)
            + ":cracked=" + cracked;
    }
}
