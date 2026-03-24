package dev.aicompanion.mod.dialogue.context;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class ClarificationGeneratorTest {
    private final ClarificationGenerator generator = new ClarificationGenerator();

    @Test
    void lowConfidenceGeneratesClarification() {
        assertTrue(generator.generate("그거 해줘", 0.3D).isPresent());
    }

    @Test
    void highConfidenceSkipsClarification() {
        assertTrue(generator.generate("그거 해줘", 0.8D).isEmpty());
    }

    @Test
    void clarificationCodeHasExpectedShape() {
        assertTrue(generator.buildClarificationCode("그거 해줘", 0.3D).startsWith("dialogue:clarify:input="));
    }

    @Test
    void testClarificationGeneration() {
        assertTrue(generator.generateClarification("그거 해줘", List.of("나무 캐기", "돌 캐기")).startsWith(ClarificationGenerator.CLARIFY_CODE));
    }

    @Test
    void testClarificationResponseMatch() {
        assertEquals("돌 캐기", generator.matchClarificationResponse("둘째", List.of("나무 캐기", "돌 캐기")).orElseThrow());
    }
}
