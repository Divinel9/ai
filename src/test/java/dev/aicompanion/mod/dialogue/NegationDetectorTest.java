package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class NegationDetectorTest {
    @Test
    void detectsNegatedAttackCommand() {
        assertTrue(NegationDetector.isNegated("공격하지 마", RegistryLexicon.getNegationSuffixes(), RegistryLexicon.getNegationPrefixes()));
    }

    @Test
    void ignoresPositiveCommand() {
        assertFalse(NegationDetector.isNegated("공격해줘", RegistryLexicon.getNegationSuffixes(), RegistryLexicon.getNegationPrefixes()));
    }

    @Test
    void extractsNegatedCoreVerbPhrase() {
        assertEquals("가", NegationDetector.extractNegatedCore("절대 가지 마"));
    }

    @Test
    void testNegationDetection() {
        assertEquals(NegationDetector.NEGATION_CODE, NegationDetector.detectNegation("그거 하지 마"));
        assertEquals(NegationDetector.NEGATION_STOP_CODE, NegationDetector.detectNegation("멈춰"));
    }

    @Test
    void testNegatedActionExtraction() {
        assertEquals("캐", NegationDetector.extractNegatedAction("다이아 캐지 마").orElseThrow());
    }
}
