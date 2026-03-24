package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ProfanityFilterTest {
    @Test void testProfanityDetection() {
        assertEquals("nlu:profanity:warning", new ProfanityFilter().filterProfanity("씨발"));
    }
}
