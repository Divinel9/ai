package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import org.junit.jupiter.api.Test;

final class QuestionAnswerEngineTest {
    @Test
    void returnsQuantityTopicForCountQuestion() {
        QuestionAnswerEngine engine = new QuestionAnswerEngine();
        QuestionAnswerEngine.AnswerLine line = engine.answerQuestion("how many diamonds", "diamond", 6, true, SocialStyle.ADAPTIVE);
        assertEquals("quantity", line.topic());
    }
}
