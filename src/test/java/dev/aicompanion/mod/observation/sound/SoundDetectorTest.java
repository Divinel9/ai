package dev.aicompanion.mod.observation.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class SoundDetectorTest {
    private final SoundDetector detector = new SoundDetector();

    @Test
    void explosionWithinRangeIsDetected() {
        SoundDetector.SoundEvent event = detector.detectSound("explosion", 20.0D).orElseThrow();
        assertEquals(SoundDetector.SoundThreat.HIGH, event.threat());
    }

    @Test
    void soundOutsideRangeIsIgnored() {
        assertTrue(detector.detectSound("footstep", 40.0D).isEmpty());
    }

    @Test
    void miningThreatIsMedium() {
        assertEquals(SoundDetector.SoundThreat.MEDIUM, detector.assessThreat("mining"));
    }

    @Test
    void extendedSoundIncludesDirectionAndDistance() {
        assertEquals(
            "observation:sound:type=bell:direction=east:distance=8.0",
            detector.detectExtendedSound("bell", new BlockPos(0, 64, 0), new BlockPos(8, 64, 0)).orElseThrow()
        );
    }
}
