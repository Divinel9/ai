package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class TradeEnchantedBookPriorityTest {
    @Test
    void testPrioritizeEnchantedBooks() {
        TradeEnchantedBookPriority priority = new TradeEnchantedBookPriority();

        assertEquals(List.of("mending", "sharpness", "efficiency"), priority.prioritizeEnchantedBooks(List.of("efficiency", "mending", "sharpness")));
        assertEquals("trade:book_priority:book=mending:rank=1", priority.emitCode("mending", 1));
    }
}
