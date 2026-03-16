package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class PostTaskSatisfactionTrackerTest {
    @Test
    void findsRecentSuccessfulTaskByFeedbackKeyAndPersists() {
        PostTaskSatisfactionTracker tracker = new PostTaskSatisfactionTracker();
        CompanionTask gatherWood = task("GATHER_RESOURCE", "resource_type", "wood");
        CompanionTask gatherStone = task("GATHER_RESOURCE", "resource_type", "stone");

        tracker.recordCompletedTask(gatherWood, true, 100L);
        tracker.recordCompletedTask(gatherStone, false, 120L);

        assertEquals(Optional.of("GATHER_RESOURCE"), tracker.findRecentSuccessfulTask("gather_wood", 200L, 300L).map(CompanionTask::actionId));
        assertTrue(tracker.findRecentSuccessfulTask("gather_stone", 200L, 300L).isEmpty());

        NbtCompound nbt = new NbtCompound();
        tracker.writeNbt(nbt);
        PostTaskSatisfactionTracker restored = new PostTaskSatisfactionTracker();
        restored.readNbt(nbt);

        assertEquals(Optional.of("GATHER_RESOURCE"), restored.findRecentSuccessfulTask("gather_wood", 200L, 300L).map(CompanionTask::actionId));
    }

    @Test
    void findsSilentApprovalCandidateOnlyWhenNoNewCommandArrived() {
        PostTaskSatisfactionTracker tracker = new PostTaskSatisfactionTracker();
        CompanionTask gatherWood = task("GATHER_RESOURCE", "resource_type", "wood");

        tracker.recordCompletedTask(gatherWood, true, 100L);
        assertEquals(Optional.of("GATHER_RESOURCE"), tracker.findSilentApprovalCandidate(100L, 800L, 600L).map(CompanionTask::actionId));
        assertTrue(tracker.findSilentApprovalCandidate(150L, 800L, 600L).isEmpty());

        tracker.markSilentApprovalRecorded(gatherWood, 800L);
        assertTrue(tracker.findSilentApprovalCandidate(100L, 900L, 600L).isEmpty());
    }

    private CompanionTask task(String actionId, String key, String value) {
        JsonObject params = new JsonObject();
        params.addProperty(key, value);
        return new CompanionTask(actionId, "goal", "test", params, 0L, "test");
    }
}
