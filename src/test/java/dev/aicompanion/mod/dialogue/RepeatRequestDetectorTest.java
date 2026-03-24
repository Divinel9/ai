package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

final class RepeatRequestDetectorTest {
    @Test
    void secondSameSubactionInsideWindowRequestsConfirmation() {
        RepeatRequestDetector detector = new RepeatRequestDetector();
        UUID playerUuid = UUID.randomUUID();
        detector.record(playerUuid, "attack_target", 1000L);

        assertTrue(detector.shouldRequestConfirmation(playerUuid, "attack_target", 2000L));
    }

    @Test
    void secondSameSubactionOutsideWindowDoesNotRequestConfirmation() {
        RepeatRequestDetector detector = new RepeatRequestDetector();
        UUID playerUuid = UUID.randomUUID();
        detector.record(playerUuid, "attack_target", 1000L);

        assertFalse(detector.shouldRequestConfirmation(playerUuid, "attack_target", 40_000L));
    }

    @Test
    void thirdSameSubactionSkipsConfirmation() {
        RepeatRequestDetector detector = new RepeatRequestDetector();
        UUID playerUuid = UUID.randomUUID();
        detector.record(playerUuid, "attack_target", 1000L);
        detector.record(playerUuid, "attack_target", 2000L);

        assertFalse(detector.shouldRequestConfirmation(playerUuid, "attack_target", 3000L));
    }
}
