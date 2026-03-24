package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.entity.passive.WanderingTraderEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

final class TradeWanderingTraderDetectorTest {
    @Test
    void testDetectWanderingTrader() {
        TradeWanderingTraderDetector detector = new TradeWanderingTraderDetector();
        ServerWorld world = Mockito.mock(ServerWorld.class);
        WanderingTraderEntity trader = Mockito.mock(WanderingTraderEntity.class);

        Mockito.when(world.getEntitiesByClass(
            ArgumentMatchers.eq(WanderingTraderEntity.class),
            ArgumentMatchers.any(Box.class),
            ArgumentMatchers.any()
        )).thenReturn(List.of(trader));
        Mockito.when(trader.isAlive()).thenReturn(true);

        assertTrue(detector.detectWanderingTrader(world, BlockPos.ORIGIN, 48));
        assertEquals("trade:wandering_trader:detected=true:center=0,0,0", detector.emitCode(true, BlockPos.ORIGIN));
    }
}
