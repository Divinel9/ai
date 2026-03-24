package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class EmotionMemoryLinkTest {
    @Test
    void recallsEmotionAtRecordedLocation() {
        EmotionMemoryLink link = new EmotionMemoryLink();
        link.link(BlockPos.ORIGIN, EmotionState.HAPPY, "reward", 10L);
        assertEquals(EmotionState.HAPPY, link.recall(BlockPos.ORIGIN));
    }
}
