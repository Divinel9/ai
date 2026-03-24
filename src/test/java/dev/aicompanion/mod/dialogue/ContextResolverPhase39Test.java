package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.Test;

final class ContextResolverPhase39Test {
    @Test
    void resolvesDirectionKeywordsIncludingDiagonal() {
        assertEquals(Direction.NORTH, ContextResolver.resolveDirection("북쪽으로").orElseThrow());
        assertEquals(Direction.SOUTH, ContextResolver.resolveDirection("남서쪽").orElseThrow());
        assertTrue(ContextResolver.resolveDirection("아무말").isEmpty());
    }

    @Test
    void resolvesDistanceExpressions() {
        assertEquals(10, ContextResolver.resolveDistance("10블록 앞").orElseThrow());
        assertEquals(5, ContextResolver.resolveDistance("5칸 뒤").orElseThrow());
        assertTrue(ContextResolver.resolveDistance("가만히 있어").isEmpty());
    }

    @Test
    void resolvesRelativeOffsetsFromFacing() {
        assertEquals(new BlockPos(0, 64, -1), ContextResolver.resolveRelativePosition("앞에", new BlockPos(0, 64, 0), Direction.NORTH).orElseThrow());
        assertEquals(new BlockPos(0, 64, 1), ContextResolver.resolveRelativePosition("뒤에", new BlockPos(0, 64, 0), Direction.NORTH).orElseThrow());
        assertEquals(new BlockPos(5, 64, 0), ContextResolver.resolveRelativePosition("5블록 앞에", new BlockPos(0, 64, 0), Direction.EAST).orElseThrow());
    }

    @Test
    void resolvesAltitudeOffsets() {
        assertEquals(new BlockPos(0, 69, 0), ContextResolver.resolveAltitude("위로 5블록", new BlockPos(0, 64, 0)).orElseThrow());
        assertEquals(new BlockPos(0, 61, 0), ContextResolver.resolveAltitude("아래로 3블록", new BlockPos(0, 64, 0)).orElseThrow());
        assertTrue(ContextResolver.resolveAltitude("옆으로 이동", new BlockPos(0, 64, 0)).isEmpty());
    }

    @Test
    void conversationHistoryReferenceUsesTaggedRecentPosition() {
        HashMap<String, BlockPos> tags = new HashMap<>();
        tags.put("conversation", new BlockPos(7, 70, 7));
        ContextResolver resolver = new ContextResolver(new ArrayDeque<>(), tags);

        Optional<BlockPos> resolved = resolver.resolveFromConversationHistory("아까 그곳", null);

        assertEquals(new BlockPos(7, 70, 7), resolved.orElseThrow());
    }

    @Test
    void ambiguousLocationReturnedForNullInputs() {
        ContextResolver resolver = new ContextResolver(new ArrayDeque<>(), new HashMap<>());

        assertEquals("context:location_ambiguous:candidates=0", resolver.resolveLocationOrAmbiguous(null, null));
    }
}
