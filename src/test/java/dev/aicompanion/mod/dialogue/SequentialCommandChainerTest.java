package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class SequentialCommandChainerTest {
    @Test
    void testCommandChaining() {
        SequentialCommandChainer chainer = new SequentialCommandChainer();
        List<SequentialCommandChainer.ChainedCommand> chained = chainer.chainCommands(List.of("나무 캐", "집에 가"));
        assertEquals(2, chained.size());
        assertEquals("나무 캐", chained.get(0).command());
        assertEquals("나무 캐", chained.get(1).dependsOn());
    }
}
