package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class CompanionTaskQueueTest {
    @Test
    void persistsQueuedTasks() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        JsonObject params = new JsonObject();
        params.addProperty("target", "wood");
        queue.enqueue(new CompanionTask("GATHER_RESOURCE", "gathering_resources", "test", params, 40L, "reason"));

        NbtCompound nbt = new NbtCompound();
        queue.writeNbt(nbt);

        CompanionTaskQueue restored = new CompanionTaskQueue();
        restored.readNbt(nbt);

        assertEquals(1, restored.size());
        assertEquals("GATHER_RESOURCE", restored.peek().orElseThrow().actionId());
        assertEquals("wood", restored.peek().orElseThrow().params().get("target").getAsString());
    }

    @Test
    void removesCompletedHeadWhenAdvancing() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        queue.enqueue(new CompanionTask("WAIT", "follow_positioning", "test", new JsonObject(), 10L, ""));
        queue.enqueue(new CompanionTask("FOLLOW_PLAYER", "follow_positioning", "test", new JsonObject(), 11L, ""));

        queue.markHeadActive(12L);
        queue.completeHead(13L, "done");

        assertEquals("FOLLOW_PLAYER", queue.peek().orElseThrow().actionId());
        assertTrue(queue.hasRunnableTask());
    }


    @Test
    void replacesFollowersWithoutDroppingActiveHead() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        queue.enqueue(new CompanionTask("EXPLORE_AREA", "exploration_navigation", "gather-escalation", new JsonObject(), 10L, ""));
        queue.enqueue(new CompanionTask("GATHER_RESOURCE", "gathering_resources", "gather-resume", new JsonObject(), 11L, ""));
        queue.enqueue(new CompanionTask("STORE_ITEMS_IN_CONTAINER", "inventory_storage", "gather-followup", new JsonObject(), 12L, ""));

        queue.markHeadActive(13L);
        CompanionTask storage = queue.snapshot().get(2);
        queue.replaceFollowers(java.util.List.of(storage), 14L, "trim");

        assertEquals(2, queue.size());
        assertEquals("EXPLORE_AREA", queue.snapshot().get(0).actionId());
        assertEquals("STORE_ITEMS_IN_CONTAINER", queue.snapshot().get(1).actionId());
        assertTrue(queue.snapshot().stream().noneMatch(task -> "GATHER_RESOURCE".equals(task.actionId())));
    }
}
