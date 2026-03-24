package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import org.junit.jupiter.api.Test;

final class DialogueVarietyTrackerTest {
    @Test
    void selectsUnusedVariantBeforeRepeating() {
        DialogueVarietyTracker tracker = new DialogueVarietyTracker();
        tracker.selectVariant("greet", List.of("a", "b"));
        DialogueVarietyTracker.VarietyChoice choice = tracker.selectVariant("greet", List.of("a", "b"));
        assertEquals("b", choice.selected());
        assertFalse(choice.repeated());
    }
}
