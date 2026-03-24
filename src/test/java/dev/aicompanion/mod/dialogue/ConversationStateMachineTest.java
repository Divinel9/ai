package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ConversationStateMachineTest {
    @Test
    void testStateTransition() {
        ConversationStateMachine machine = new ConversationStateMachine();
        assertEquals(ConversationStateMachine.ConversationState.GREETING, machine.transition(ConversationStateMachine.ConversationEvent.PLAYER_SPEAK));
    }

    @Test
    void testResponseStrategyByState() {
        ConversationStateMachine machine = new ConversationStateMachine();
        assertEquals("strategy.clarify", machine.getResponseStrategy(ConversationStateMachine.ConversationState.CLARIFYING));
    }
}
