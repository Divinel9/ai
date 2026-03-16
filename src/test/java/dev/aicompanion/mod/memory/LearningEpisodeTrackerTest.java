package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class LearningEpisodeTrackerTest {
    @Test
    void groupsGatherEscalationExploreAndFollowupStorageIntoOneEpisode() {
        LearningEpisodeTracker tracker = new LearningEpisodeTracker();

        CompanionTask exploreWood = new CompanionTask("EXPLORE_AREA", "gathering_resources", "gather-escalation", slot("search_target", "wood"), 10L, "test");
        CompanionTask storeFollowup = new CompanionTask("STORE_ITEMS_IN_CONTAINER", "inventory_storage", "gather-followup", new JsonObject(), 20L, "test");

        assertTrue(tracker.recordTaskOutcome(exploreWood, true, "explore_verified", "found nearby wood", 15L, Optional.of(storeFollowup)).isEmpty());

        LearningEpisodeOutcome outcome = tracker.recordTaskOutcome(storeFollowup, false, "container_rejected_items", "container full", 25L, Optional.empty()).orElseThrow();
        assertEquals("gather_wood", outcome.key());
        assertEquals(1, outcome.successCount());
        assertEquals(1, outcome.failureCount());
        assertEquals("STORE_ITEMS_IN_CONTAINER", outcome.lastActionId());
        assertEquals("container_rejected_items", outcome.lastOutcomeKind());
        assertEquals("queue-idle", outcome.finishedReason());
    }

    @Test
    void persistsCurrentEpisodeAcrossNbtRoundTrip() {
        LearningEpisodeTracker tracker = new LearningEpisodeTracker();
        CompanionTask gatherWood = new CompanionTask("GATHER_RESOURCE", "gathering_resources", "dialogue-player", slot("resource_type", "wood"), 10L, "test");
        tracker.recordTaskOutcome(gatherWood, true, "gather_completed", "collected wood", 15L, Optional.of(gatherWood));

        NbtCompound nbt = new NbtCompound();
        tracker.writeNbt(nbt);

        LearningEpisodeTracker restored = new LearningEpisodeTracker();
        restored.readNbt(nbt);

        LearningEpisodeOutcome outcome = restored.recordTaskOutcome(gatherWood, true, "gather_completed", "collected more wood", 30L, Optional.empty()).orElseThrow();
        assertEquals("gather_wood", outcome.key());
        assertEquals(2, outcome.successCount());
        assertEquals(0, outcome.failureCount());
    }

    private JsonObject slot(String key, String value) {
        JsonObject params = new JsonObject();
        params.addProperty(key, value);
        return params;
    }
}