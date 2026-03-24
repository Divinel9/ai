package dev.aicompanion.mod.gather;

final class UtilityChiseledBookshelfManager {
    String emitCode(int shelves, int books, String targetBook) {
        return "utility:chiseled_bookshelf:shelves=" + Math.max(0, shelves)
            + ":books=" + Math.max(0, books)
            + ":target=" + GatherStringSupport.normalize(targetBook, "book");
    }
}
