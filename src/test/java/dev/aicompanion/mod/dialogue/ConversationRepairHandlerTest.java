package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ConversationRepairHandlerTest {
    @Test
    void testRepairDetection() {
        ConversationRepairHandler handler = new ConversationRepairHandler();
        assertEquals(ConversationRepairHandler.REPAIR_INDICATOR_CODE, handler.detectRepair("아니 그게 아니라 돌 캐"));
    }

    @Test
    void testReinterpretation() {
        ConversationRepairHandler handler = new ConversationRepairHandler();
        assertTrue(handler.reinterpretAfterRepair("아니 말고 집에 가", "채굴").startsWith("nlu.reinterpret:previous="));
    }
}
