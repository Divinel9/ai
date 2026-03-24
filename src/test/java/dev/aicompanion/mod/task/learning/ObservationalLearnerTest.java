package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.entity.player.PlayerEntity;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class ObservationalLearnerTest {
    @Test
    void testWatchingPlayerMine() {
        float gain = new ObservationalLearner().learnFromObservation("mining", Mockito.mock(PlayerEntity.class), "mining");

        assertTrue(gain > 0.03f);
    }
}
