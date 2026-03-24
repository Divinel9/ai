package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class MicrophoneSensitivityGateAutoCalibrationTest {
    @Test void calibrateUsesMargin() { MicrophoneSensitivityGate g = new MicrophoneSensitivityGate(6.0D); g.calibrate(new byte[16]); assertEquals(VoiceNoiseFilter.computeRmsDb(new byte[16]) + 6.0D, g.getEffectiveThresholdDb()); }
    @Test void manualThresholdDisablesAuto() { MicrophoneSensitivityGate g = new MicrophoneSensitivityGate(6.0D); g.setManualThreshold(-20.0D); assertFalse(g.isAutoCalibrated()); }
    @Test void calibrateEnablesAuto() { MicrophoneSensitivityGate g = new MicrophoneSensitivityGate(6.0D); g.calibrate(new byte[16]); assertTrue(g.isAutoCalibrated()); }
}
