package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

final class TradeEnchantedBookPriority {
    static final int MENDING_PRIORITY = 1;
    static final int MAX_PRIORITY_RANK = 10;

    List<String> prioritizeEnchantedBooks(List<String> availableBooks) {
        if (availableBooks == null) {
            return List.of();
        }
        return availableBooks.stream()
            .map(this::normalize)
            .sorted(Comparator.comparingInt(this::priority))
            .toList();
    }

    int priorityScore(String bookId, boolean missingCoreGear) {
        int basePriority = MAX_PRIORITY_RANK - Math.min(MAX_PRIORITY_RANK, priority(bookId));
        return missingCoreGear ? basePriority + 2 : basePriority;
    }

    String emitCode(String bookId, int rank) {
        return "trade:book_priority:book=" + normalize(bookId) + ":rank=" + Math.max(1, rank);
    }

    private int priority(String bookId) {
        return switch (normalize(bookId)) {
            case "mending" -> MENDING_PRIORITY;
            case "sharpness" -> 2;
            case "efficiency" -> 3;
            case "protection" -> 4;
            default -> 10;
        };
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "book" : value.toLowerCase(Locale.ROOT);
    }
}
