package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class VoiceTranscriptPostProcessorExtendedTest {
    @Test void deduplicatesPhrase() { assertEquals("캐줘", VoiceTranscriptPostProcessor.deduplicatePhrase("캐줘 캐줘 캐줘", 1)); }
    @Test void removesLaughFillers() { assertEquals("철광석 캐줘", VoiceTranscriptPostProcessor.removeExtendedFillers("ㅋㅋㅋ 철광석 캐줘")); }
    @Test void removesInterjectionFillers() { assertEquals("다이아 캐줘", VoiceTranscriptPostProcessor.removeExtendedFillers("아 음 그 다이아 캐줘")); }
}
