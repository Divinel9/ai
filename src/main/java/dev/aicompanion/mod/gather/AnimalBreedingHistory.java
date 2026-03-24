package dev.aicompanion.mod.gather;

import java.util.ArrayDeque;
import java.util.Deque;

final class AnimalBreedingHistory {
    private final Deque<String> entries = new ArrayDeque<>();

    void record(String animalType, long tick) {
        this.entries.addLast((animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(java.util.Locale.ROOT)) + "@" + Math.max(0L, tick));
        while (this.entries.size() > 10) {
            this.entries.removeFirst();
        }
    }

    String emitCode() {
        return "animal:breeding_history:entries=" + this.entries.size() + ":last=" + (this.entries.peekLast() == null ? "none" : this.entries.peekLast());
    }
}
