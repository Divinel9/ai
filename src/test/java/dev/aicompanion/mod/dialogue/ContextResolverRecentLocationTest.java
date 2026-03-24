package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.memory.PointOfInterestMemory;
import java.util.Arrays;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ContextResolverRecentLocationTest {
    @Test
    void returnsMostRecentPointOfInterestForRecentLocationReference() {
        ContextResolver resolver = new ContextResolver();
        BlockPos recentPoi = ContextResolver.resolveLatestPointOfInterestPosition(List.of(
            new PointOfInterestMemory("home", "집", new BlockPos(2, 64, 2), 10L, 20L, 1),
            new PointOfInterestMemory("workstation", "작업대", new BlockPos(8, 64, 8), 15L, 40L, 2)
        ));

        assertEquals(
            new BlockPos(8, 64, 8),
            resolver.resolveRememberedReference("아까 거기", null, null, recentPoi)
        );
    }

    @Test
    void returnsFallbackMessageWhenNoRecentPoiExists() {
        assertEquals("아직 기억하는 위치가 없어요", ContextResolver.recentLocationFallbackMessage("아까 그 위치", List.of()));
        assertNull(ContextResolver.resolveLatestPointOfInterestPosition(List.of()));
    }

    @Test
    void detectsRecentPoiPhrases() {
        assertTrue(ContextResolver.refersToRecentLocation("방금 전 그곳으로 가"));
        assertTrue(ContextResolver.refersToRecentLocation("아까 거기로 가"));
    }

    @Test
    void latestPoiResolutionIgnoresNullEntriesAndPrefersMostRecentTimestamp() {
        BlockPos latest = ContextResolver.resolveLatestPointOfInterestPosition(Arrays.asList(
            null,
            new PointOfInterestMemory("home", "집", new BlockPos(3, 64, 3), 5L, 10L, 1),
            new PointOfInterestMemory("structure", "벽", new BlockPos(9, 70, 9), 6L, 30L, 2)
        ));

        assertEquals(new BlockPos(9, 70, 9), latest);
    }
}
