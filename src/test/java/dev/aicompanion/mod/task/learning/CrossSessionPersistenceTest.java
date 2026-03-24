package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class CrossSessionPersistenceTest {
    @Test
    void testSaveAndLoad() {
        LearningEngine sourceEngine = new LearningEngine();
        sourceEngine.successTracker().recordResult("mining", true);
        LearningEventHistory sourceHistory = new LearningEventHistory();
        sourceHistory.recordEvent(new LearningEventHistory.LearningEvent("mining", "trial", 0.2f, 80L, "learning:event:mining"));

        NbtCompound root = new NbtCompound();
        new CrossSessionPersistence(sourceEngine, sourceHistory).saveToNbt(root);

        LearningEngine targetEngine = new LearningEngine();
        LearningEventHistory targetHistory = new LearningEventHistory();
        new CrossSessionPersistence(targetEngine, targetHistory).loadFromNbt(root);

        assertEquals(1, targetEngine.successTracker().sampleCount("mining"));
        assertEquals(1, targetHistory.getEvents("mining", 10).size());

        NbtCompound broken = new NbtCompound();
        broken.putString("LearningEvents", "oops");
        new CrossSessionPersistence(targetEngine, targetHistory).loadFromNbt(broken);
        assertEquals(1, targetEngine.successTracker().sampleCount("mining"));
        assertTrue(new CrossSessionPersistence(targetEngine, targetHistory).shouldAbortSlowIo(System.nanoTime() - 6_000_000_000L));
    }
}
