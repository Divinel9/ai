package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SoundDetectionSystemTest {
    @Test
    void bucketsAnglesIntoCardinalDirections() {
        assertEquals("north", SoundDetectionSystem.directionFromAngleForTest(0.0D));
        assertEquals("east", SoundDetectionSystem.directionFromAngleForTest(90.0D));
        assertEquals("south", SoundDetectionSystem.directionFromAngleForTest(180.0D));
        assertEquals("west", SoundDetectionSystem.directionFromAngleForTest(270.0D));
    }
}
