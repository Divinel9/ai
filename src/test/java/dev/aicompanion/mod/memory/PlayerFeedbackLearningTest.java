package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.dialogue.DialogueIntent;
import dev.aicompanion.mod.dialogue.DialogueIntentType;
import dev.aicompanion.mod.dialogue.DialoguePlanStep;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class PlayerFeedbackLearningTest {
    @Test
    void derivesStableFeedbackKeysFromTaskFamilies() {
        assertEquals("gather_wood", PlayerFeedbackLearning.feedbackKeyFor(task("GATHER_RESOURCE", "resource_type", "wood")));
        assertEquals("explore_village", PlayerFeedbackLearning.feedbackKeyFor(task("EXPLORE_AREA", "search_target", "village")));
        assertEquals("farm_carrot", PlayerFeedbackLearning.feedbackKeyFor(task("PLANT_CROPS", "crop_type", "carrot")));
        assertEquals("inventory_deliver_to_owner", PlayerFeedbackLearning.feedbackKeyFor(task("DELIVER_ITEMS_TO_PLAYER", "item_target", "wood")));
    }

    @Test
    void derivesFeedbackKeysFromDialogueIntentTargets() {
        assertEquals("gather_stone", PlayerFeedbackLearning.feedbackKeyFor(intent("GATHER_RESOURCE", slot("resource_type", "stone"))));
        assertEquals("explore_cave", PlayerFeedbackLearning.feedbackKeyFor(intent("EXPLORE_AREA", slot("search_target", "cave"))));
        assertEquals("farm_wheat", PlayerFeedbackLearning.feedbackKeyFor(intent("PLANT_CROPS", slot("crop_type", "wheat"))));
    }

    @Test
    void summarizesPlayerFeedbackTrendFromRecordedOutcomes() {
        MemorySystem memorySystem = new MemorySystem();
        memorySystem.recordActionOutcome("player_feedback_gather_wood", false, 10L, BlockPos.ORIGIN, "Player feedback: signal=cancelled, target=gather_wood, action=GATHER_RESOURCE");
        memorySystem.recordActionOutcome("player_feedback_gather_wood", false, 20L, BlockPos.ORIGIN, "Player feedback: signal=reinstructed, target=gather_wood, action=GATHER_RESOURCE");
        memorySystem.recordActionOutcome("player_feedback_explore_village", true, 30L, BlockPos.ORIGIN, "Player feedback: signal=resumed, target=explore_village, action=EXPLORE_AREA");
        memorySystem.recordActionOutcome("player_feedback_explore_village", true, 35L, BlockPos.ORIGIN, "Player feedback: signal=affirmed, target=explore_village, action=EXPLORE_AREA");
        memorySystem.record(MemoryEventType.PLAYER_ACTION, "Player feedback: signal=cancelled, target=gather_wood, action=GATHER_RESOURCE", 4, 10L, BlockPos.ORIGIN);
        memorySystem.record(MemoryEventType.PLAYER_ACTION, "Player feedback: signal=resumed, target=explore_village, action=EXPLORE_AREA", 2, 30L, BlockPos.ORIGIN);

        String feedbackTrend = memorySystem.summarizePlayerFeedbackTrend(2);
        assertTrue(feedbackTrend.contains("gather_wood=0ok/2stop"));
        assertTrue(feedbackTrend.contains("explore_village=2ok/0stop"));
        memorySystem.record(MemoryEventType.PLAYER_ACTION, "Dialogue friction: clarification required for gathering_resources", 3, 40L, BlockPos.ORIGIN);
        memorySystem.record(MemoryEventType.PLAYER_ACTION, "Dialogue friction: unsupported request for redstone_utility reason=utility-runtime-partial", 3, 50L, BlockPos.ORIGIN);

        assertEquals(2, memorySystem.summarizeRecentPlayerFeedback(4).size());
        assertTrue(memorySystem.summarizeRecentPlayerFeedback(1).getFirst().contains("explore_village"));
        assertEquals("clarificationx1, unsupportedx1", memorySystem.summarizeDialogueFrictionTrend(2));
        assertEquals(2, memorySystem.summarizeRecentDialogueFriction(4).size());
    }

    @Test
    void testFeedbackRecording() {
        PlayerFeedbackLearning learning = new PlayerFeedbackLearning();
        learning.recordFeedback("gather_wood", true, 10L);
        learning.recordFeedback("gather_wood", false, 20L);

        assertTrue(learning.getActionAdjustment("gather_wood") < PlayerFeedbackLearning.POSITIVE_FEEDBACK_BOOST);
    }

    @Test
    void testActionAdjustment() {
        PlayerFeedbackLearning learning = new PlayerFeedbackLearning();
        learning.recordFeedback("gather_wood", true, 10L);
        learning.recordFeedback("gather_wood", true, 20L);

        assertTrue(learning.getActionAdjustment("gather_wood") > 0.0F);
    }

    private DialogueIntent intent(String actionId, JsonObject params) {
        return new DialogueIntent(
            DialogueIntentType.TALK,
            "test",
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            false,
            Optional.of("memory_learning_policy"),
            Optional.empty(),
            params,
            false,
            Optional.empty(),
            List.of(actionId),
            Optional.empty(),
            0.9D,
            "test",
            List.of(new DialoguePlanStep(1, actionId, params, "done"))
        );
    }

    private CompanionTask task(String actionId, String key, String value) {
        JsonObject params = new JsonObject();
        params.addProperty(key, value);
        return new CompanionTask(actionId, "test_goal", "test", params, 0L, "test");
    }

    private JsonObject slot(String key, String value) {
        JsonObject params = new JsonObject();
        params.addProperty(key, value);
        return params;
    }
}
