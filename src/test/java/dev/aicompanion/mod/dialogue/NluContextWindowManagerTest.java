package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class NluContextWindowManagerTest {
    @Test
    void testWindowUpdate() {
        NluContextWindowManager manager = new NluContextWindowManager();
        manager.updateWindow("나무 캐줘", 100L);
        manager.updateWindow("돌 캐줘", 200L);
        assertEquals(2, manager.size());
    }

    @Test
    void testRelevantContextRetrieval() {
        NluContextWindowManager manager = new NluContextWindowManager();
        manager.updateWindow("나무 캐줘", 100L);
        manager.updateWindow("집 지어줘", 200L);
        List<String> relevant = manager.getRelevantContext("나무 더 캐");
        assertTrue(relevant.contains("나무 캐줘"));
    }
}
