package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.world.ServerWorld;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class ProactiveSuggestionScorerTest {
    @Test
    void testHarvestSuggestionHighScore() {
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.isIdle()).thenReturn(true);
        Mockito.when(companion.isFatigued()).thenReturn(false);
        ServerWorld world = Mockito.mock(ServerWorld.class);
        Mockito.when(world.isRaining()).thenReturn(false);
        Mockito.when(world.isThundering()).thenReturn(false);

        assertTrue(new ProactiveSuggestionScorer().scoreSuggestion(ProactiveSuggestionScorer.SuggestionType.HARVEST, companion, world)
            >= ProactiveSuggestionScorer.SUGGESTION_THRESHOLD);
    }
}
