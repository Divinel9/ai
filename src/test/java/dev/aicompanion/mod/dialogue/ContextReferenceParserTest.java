package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ContextReferenceParserTest {
    @Test void testRepeatLast() {
        assertEquals("mining", new ContextReferenceParser().resolveReference("그거 더 해", "mining").orElseThrow());
    }

    @Test void testLocationReference() {
        BlockPos pos = new BlockPos(1, 2, 3);
        assertEquals(pos, new ContextReferenceParser().resolveLocationReference("아까 그곳", pos).orElseThrow());
    }

    @Test void testRetryLast() {
        assertEquals("building", new ContextReferenceParser().resolveRetry("다시", "building").orElseThrow());
    }
}
