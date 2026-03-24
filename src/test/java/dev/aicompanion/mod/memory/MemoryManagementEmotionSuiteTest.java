package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.memory.emotion.EmotionBehaviorModifier;
import dev.aicompanion.mod.memory.emotion.EmotionStateTracker;
import dev.aicompanion.mod.memory.emotion.EmotionTagger;
import dev.aicompanion.mod.memory.management.MemoryCapacityManager;
import dev.aicompanion.mod.memory.management.MemoryCleanupScheduler;
import dev.aicompanion.mod.memory.management.MemoryHealthChecker;
import dev.aicompanion.mod.memory.management.TypeCapacityAllocator;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

class MemoryManagementEmotionSuiteTest {
    @Test
    void ranksAndAllocatesMemoryCapacity() {
        List<MemoryEvent> events = List.of(
            new MemoryEvent(MemoryEventType.OBSERVATION, "a", 1, 1L, BlockPos.ORIGIN),
            new MemoryEvent(MemoryEventType.OBSERVATION, "b", 5, 2L, BlockPos.ORIGIN),
            new MemoryEvent(MemoryEventType.COMBAT, "c", 4, 3L, BlockPos.ORIGIN)
        );
        assertEquals(2, MemoryCapacityManager.enforceCapacity(events, 2).size());
        assertEquals(1, TypeCapacityAllocator.allocateCapacity(events, Map.of("observation", 1)).stream().filter(e -> e.type() == MemoryEventType.OBSERVATION).count());
    }

    @Test
    void schedulesCleanupAndChecksHealth() {
        MemoryCleanupScheduler scheduler = new MemoryCleanupScheduler();
        scheduler.scheduleCleanup(24000, 0L);
        assertTrue(scheduler.runCleanup(24000L));
        assertTrue(MemoryHealthChecker.checkHealth(List.of(new MemoryEvent(MemoryEventType.OBSERVATION, "a", 1, 0L, BlockPos.ORIGIN)), 200000L).contains("needs_cleanup"));
    }

    @Test
    void tracksEmotionAndBehavior() {
        EmotionStateTracker tracker = new EmotionStateTracker();
        tracker.updateEmotion(EmotionTagger.tagEmotion(new MemoryEvent(MemoryEventType.HAZARD, "danger", 2, 1L, BlockPos.ORIGIN)), 1.0F);
        tracker.updateEmotion("joy", 0.5F);
        assertFalse(tracker.getCurrentMood().isBlank());
        assertTrue(EmotionBehaviorModifier.modifyBehavior(tracker.getCurrentMood()).contains("behavior="));
    }
}
