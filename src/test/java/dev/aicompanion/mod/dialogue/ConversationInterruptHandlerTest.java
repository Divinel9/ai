package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ConversationInterruptHandlerTest {
    @Test
    void testInterruptHandling() {
        ConversationInterruptHandler handler = new ConversationInterruptHandler();
        assertEquals(
            ConversationStateMachine.ConversationState.CLARIFYING,
            handler.handleInterrupt("아니 그게 아니라", ConversationStateMachine.ConversationState.ACTIVE)
        );
    }

    @Test
    void testConversationResume() {
        ConversationInterruptHandler handler = new ConversationInterruptHandler();
        handler.handleInterrupt("잠깐", ConversationStateMachine.ConversationState.ACTIVE);
        assertEquals(ConversationStateMachine.ConversationState.ACTIVE, handler.resumePreviousConversation());
    }
}
