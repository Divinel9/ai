package dev.aicompanion.mod.gather;

import java.util.List;

final class UtilityNoteBlockManager {
    private final UtilityNoteBlockComposer utilityNoteBlockComposer = new UtilityNoteBlockComposer();

    String emitCode(List<Integer> notes, String instrument) {
        return this.utilityNoteBlockComposer.composeSequence(notes, instrument);
    }
}
