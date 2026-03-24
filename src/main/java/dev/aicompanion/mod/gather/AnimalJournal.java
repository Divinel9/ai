package dev.aicompanion.mod.gather;

import java.util.ArrayDeque;
import java.util.Deque;

final class AnimalJournal {
    static final int MAX_JOURNAL_SIZE = 100;

    private final Deque<String> entries = new ArrayDeque<>();

    void record(String animalType, String event) {
        if (this.entries.size() >= MAX_JOURNAL_SIZE) {
            this.entries.removeFirst();
        }
        this.entries.addLast((animalType == null || animalType.isBlank() ? "animal" : animalType) + ":" + (event == null || event.isBlank() ? "event" : event));
    }

    int size() {
        return this.entries.size();
    }

    String emitCode() {
        return "animal:journal:entries=" + size();
    }
}
