package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingJournalTest {
    @Test
    void testLogAndRetrieve() {
        FarmingJournal journal = new FarmingJournal();

        journal.logEvent("harvest", "wheat", 1200L);
        journal.logEvent("plant", "carrot", 1400L);

        assertEquals(2, journal.size());
        assertEquals("plant", journal.getRecentEntries(1).get(0).kind());
        assertEquals("farm:journal:entries=2:last=plant_carrot", journal.emitCode());
    }
}
