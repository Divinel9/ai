package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class UtilityNoteBlockComposerTest {
    @Test
    void testComposeSequence() {
        UtilityNoteBlockComposer composer = new UtilityNoteBlockComposer();

        assertEquals("utility:noteblock:instrument=harp:notes=3:first=0", composer.composeSequence(List.of(0, 12, 24), "harp"));
    }
}
