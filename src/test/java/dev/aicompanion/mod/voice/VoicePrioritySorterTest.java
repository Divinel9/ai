package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class VoicePrioritySorterTest {
    @Test
    void sortsCombatBeforeCasual() {
        VoicePrioritySorter sorter = new VoicePrioritySorter();
        List<VoicePrioritySorter.VoiceTask> sorted = sorter.sortByPriority(List.of(
            new VoicePrioritySorter.VoiceTask("casual", TtsPriorityContext.CASUAL, 2L),
            new VoicePrioritySorter.VoiceTask("combat", TtsPriorityContext.COMBAT, 3L)
        ));
        assertEquals("combat", sorted.get(0).id());
    }
}
