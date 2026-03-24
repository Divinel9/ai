package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class RepetitionTrackerTest {
    @Test
    void testRepeatAnnoyance() {
        RepetitionTracker tracker = new RepetitionTracker();
        tracker.trackRepetition("캐");
        tracker.trackRepetition("캐");
        assertEquals("nlu:annoyed:repeat", tracker.trackRepetition("캐"));
    }

    @Test
    void testResponseDedup() {
        assertTrue(new RepetitionTracker().isRepetitiveResponse("a", List.of("a", "b")));
    }

    @Test
    void testAlternativeSelection() {
        assertEquals("a.alt1", new RepetitionTracker().selectAlternative("a", List.of("a")));
    }
}
