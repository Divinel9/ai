package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeJournalTest {
    @Test
    void testLogAndRetrieve() {
        TradeJournal journal = new TradeJournal();

        journal.logEntry("scan", "merchant_a", 120L);

        assertEquals(1, journal.getRecentEntries(5).size());
        assertEquals("trade:journal:entries=0:last=none", new TradeJournal().emitCode());
    }
}
