package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ConditionalCommandParserTest {
    @Test void testEnemyCondition() {
        ConditionalCommandParser.ConditionalCommand command = new ConditionalCommandParser().parseCondition("적 오면 싸워줘").orElseThrow();
        assertEquals("적", command.condition());
        assertEquals("싸워줘", command.action());
    }

    @Test void testTimeCondition() {
        ConditionalCommandParser.ConditionalCommand command = new ConditionalCommandParser().parseTimeCondition("밤 되면 집으로").orElseThrow();
        assertEquals("밤 되면", command.condition());
        assertEquals("집으로", command.action());
    }

    @Test
    void testConditionParsing() {
        ConditionalCommandParser.EvaluatedCondition condition = new ConditionalCommandParser().parseCondition("비 오면 집에 가", true);
        assertEquals(ConditionalCommandParser.CONDITION_WEATHER, condition.conditionType());
        assertEquals("집에 가", condition.action());
    }

    @Test
    void testConditionEvaluation() {
        assertTrue(new ConditionalCommandParser().evaluateCondition(ConditionalCommandParser.CONDITION_TIME, "밤", 14000L));
    }
}
