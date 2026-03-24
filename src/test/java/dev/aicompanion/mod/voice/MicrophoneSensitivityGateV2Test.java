package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class MicrophoneSensitivityGateV2Test {
    @Test
    void testSilenceThresholdAdjustment() {
        MicrophoneSensitivityGate gate = new MicrophoneSensitivityGate(6.0D);
        assertTrue(gate.adjustSilenceThreshold(0.5D) > 0.02D);
    }
}
