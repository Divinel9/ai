package dev.aicompanion.mod.observation.status;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class PotionEffectMonitorTest {
    @Test
    void testNightVisionExpiring() {
        PlayerEntity player = Mockito.mock(PlayerEntity.class);
        Mockito.when(player.getStatusEffects()).thenReturn(java.util.List.of(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 100, 0)));

        var effects = new PotionEffectMonitor().monitorEffects(player);

        assertTrue(effects.getFirst().expiringSoon());
    }
}
