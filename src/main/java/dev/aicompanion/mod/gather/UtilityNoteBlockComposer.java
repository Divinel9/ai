package dev.aicompanion.mod.gather;

import java.util.List;

final class UtilityNoteBlockComposer {
    static final int NOTE_RANGE = 25;

    String composeSequence(List<Integer> notes, String instrument) {
        List<Integer> safeNotes = notes == null ? List.of() : notes.stream().map(note -> Math.max(0, Math.min(NOTE_RANGE - 1, note))).toList();
        int first = safeNotes.isEmpty() ? 0 : safeNotes.getFirst();
        return "utility:noteblock:instrument="
            + (instrument == null || instrument.isBlank() ? "harp" : instrument.toLowerCase(java.util.Locale.ROOT))
            + ":notes="
            + safeNotes.size()
            + ":first="
            + first;
    }
}
