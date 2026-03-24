package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class SttPostProcessorTest {
    @Test void testRemoveRepeatedWords() {
        assertEquals("가자", SttPostProcessor.removeRepeatedWords("가자 가자 가자"));
    }

    @Test void testRemoveFillers() {
        assertEquals("저기 가자", SttPostProcessor.removeFillers("음 저기 어 가자"));
    }
}
