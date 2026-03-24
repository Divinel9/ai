package dev.aicompanion.mod.gather;

final class UtilityComposterManager {
    String emitCode(String item, int amount) {
        return "utility:composter:item=" + GatherStringSupport.normalize(item, "item")
            + ":amount=" + Math.max(0, amount)
            + ":efficiency=" + GatherStringSupport.ratio(Math.min(1.0D, Math.max(0, amount) / 8.0D));
    }
}
