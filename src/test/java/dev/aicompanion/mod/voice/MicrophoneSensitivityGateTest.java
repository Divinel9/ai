package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class MicrophoneSensitivityGateTest {
    @Test
    void quieterBackgroundAllowsModerateInput() {
        MicrophoneSensitivityGate gate = new MicrophoneSensitivityGate(6.0D);
        gate.updateBackgroundLevel(-50.0D);

        assertTrue(gate.isSignificantInput(-44.0D));
    }

    @Test
    void loudBackgroundRejectsSameInput() {
        MicrophoneSensitivityGate gate = new MicrophoneSensitivityGate(6.0D);
        gate.updateBackgroundLevel(-30.0D);

        assertFalse(gate.isSignificantInput(-44.0D));
    }

    @Test
    void adaptiveThresholdTracksAveragePlusOffset() {
        MicrophoneSensitivityGate gate = new MicrophoneSensitivityGate(6.0D);
        for (int i = 0; i < 10; i++) {
            gate.updateBackgroundLevel(-40.0D);
        }

        assertEquals(-34.0D, gate.getAdaptiveThresholdDb());
    }
}
