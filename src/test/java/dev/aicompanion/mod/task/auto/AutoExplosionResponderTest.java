package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoExplosionResponderTest {
    @Test
    void testNearbyExplosionFleeResponse() {
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getBlockPos()).thenReturn(BlockPos.ORIGIN);

        AutoExplosionResponder.ExplosionResponse response =
            new AutoExplosionResponder().planResponse(new BlockPos(2, 0, 0), 4.0f, companion);

        assertEquals(AutoExplosionResponder.ResponseAction.FLEE, response.action());
    }
}
