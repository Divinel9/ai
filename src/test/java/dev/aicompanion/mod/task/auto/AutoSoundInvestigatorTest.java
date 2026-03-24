package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AutoSoundInvestigatorTest {
    @Test
    void testExplosionSoundInvestigated() {
        assertEquals(new BlockPos(5, 20, 5), new AutoSoundInvestigator().investigateSound("explosion", new BlockPos(5, 20, 5), 0.8f).orElseThrow());
    }
}
