package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoDangerWarnerTest {
    @Test
    void testHighThreatWarning() {
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getBlockPos()).thenReturn(BlockPos.ORIGIN);

        String warning = new AutoDangerWarner().generateWarning(companion, 90).orElseThrow();

        assertEquals("warning:danger:tier=critical:threat=90:x=0:y=0:z=0", warning);
    }
}
