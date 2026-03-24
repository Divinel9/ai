package dev.aicompanion.mod.observation.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class SoundSourceTrackerTest {
    @Test
    void testExplosionSoundTracked() {
        SoundSourceTracker.SoundSource source = SoundSourceTracker.trackSource(
            "explosion",
            new BlockPos(0, 64, 0),
            new BlockPos(8, 64, 1)
        );
        assertEquals("east", source.direction());
    }
}
