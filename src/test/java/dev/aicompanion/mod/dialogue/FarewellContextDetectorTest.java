package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class FarewellContextDetectorTest {
    @Test
    void testFarewellDetection() {
        assertTrue(new FarewellContextDetector().detectFarewell("잘 가", 1.0D, false));
    }

    @Test
    void testFarewellClassification() {
        assertEquals("farewell.close_friend", new FarewellContextDetector().classifyFarewell(false, false, 90.0D));
    }
}
