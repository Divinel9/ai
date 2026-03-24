package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoPlayerSeekerTest {
    @Test
    void testLongAloneSeeksPlayer() {
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.isInCombat()).thenReturn(false);

        AutoPlayerSeeker seeker = new AutoPlayerSeeker();
        assertTrue(seeker.shouldSeekPlayer(companion, 6000L, 24.0D, true));
        assertTrue(seeker.nextMode(6000L, 200L, true).contains("seek_owner"));
        assertTrue(seeker.nextMode(6000L, 1300L, false).contains("wait:autonomy=1"));
        assertTrue(seeker.isOutOfWorld(-80.0D));
        assertTrue(seeker.shouldRecoverPosition(400.0D, false, false, 100L));
        assertEquals(new BlockPos(3, 65, 3), seeker.recoveryAnchor(new BlockPos(3, 64, 3)));
        assertEquals(5.0D, seeker.recoveryRadius());
    }
}
