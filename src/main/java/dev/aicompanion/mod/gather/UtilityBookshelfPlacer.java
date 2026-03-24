package dev.aicompanion.mod.gather;

final class UtilityBookshelfPlacer {
    String emitCode(int shelves, int enchantingPower) {
        return "utility:bookshelf:shelves=" + Math.max(0, shelves)
            + ":power=" + Math.max(0, enchantingPower)
            + ":complete=" + (enchantingPower >= 15);
    }
}
