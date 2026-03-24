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
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class PlayerPreferenceModelTest {
    @Test
    void learnsStoragePreferencesFromRepeatedCommandsAndPersists() {
        PlayerPreferenceModel model = new PlayerPreferenceModel();
        model.observeIntent(intentFor("DELIVER_ITEMS_TO_PLAYER", slot("item_target", "wood")));
        model.observeIntent(intentFor("DELIVER_ITEMS_TO_PLAYER", slot("item_target", "stone")));
        model.observeIntent(intentFor("STORE_ITEMS_IN_CONTAINER", slot("container_type", "chest")));

        assertTrue(model.storageOwnerBias() > model.storageContainerBias());
        assertEquals("deliver_to_owner", model.snapshot().storagePreference());

        NbtCompound nbt = new NbtCompound();
        model.writeNbt(nbt);

        PlayerPreferenceModel restored = new PlayerPreferenceModel();
        restored.readNbt(nbt);
        assertEquals("deliver_to_owner", restored.snapshot().storagePreference());
    }


    @Test
    void learnsSemanticStoragePreferenceByResourceClassAndPersists() {
        PlayerPreferenceModel model = new PlayerPreferenceModel();

        model.recordStorageExperience("owner", "rare", 3);
        model.recordStorageExperience("owner", "rare", 2);
        model.recordStorageExperience("container", "bulk", 4);
        model.recordStorageExperience("container", "bulk", 2);

        assertTrue(model.storageOwnerBiasForClass("rare") > model.storageContainerBiasForClass("rare"));
        assertTrue(model.storageContainerBiasForClass("bulk") > model.storageOwnerBiasForClass("bulk"));
        assertTrue(model.summarizePreferences().contains("rare_storage=deliver_to_owner"));
        assertTrue(model.summarizePreferences().contains("bulk_storage=store_in_container"));

        NbtCompound nbt = new NbtCompound();
        model.writeNbt(nbt);

        PlayerPreferenceModel restored = new PlayerPreferenceModel();
        restored.readNbt(nbt);
        assertTrue(restored.storageOwnerBiasForClass("rare") > restored.storageContainerBiasForClass("rare"));
        assertTrue(restored.storageContainerBiasForClass("bulk") > restored.storageOwnerBiasForClass("bulk"));
    }

    @Test
    void exposesSemanticPlanningHintsForPlannerRetrieval() {
        PlayerPreferenceModel model = new PlayerPreferenceModel();
        model.observeIntent(intentFor("GATHER_RESOURCE", slot("resource_type", "wood")));
        model.recordStorageExperience("owner", "rare", 4);
        model.recordStorageExperience("container", "bulk", 5);

        List<String> hints = model.summarizeSemanticPlanningHints();

        assertTrue(hints.contains("storage_policy.default=deliver_to_owner"));
        assertTrue(hints.contains("storage_policy.rare=deliver_to_owner"));
        assertTrue(hints.contains("storage_policy.bulk=store_in_container"));
        assertTrue(hints.contains("preference.gather=wood"));
    }

    @Test
    void reinforcesRequestedTargetsOnSuccessfulPlayerIssuedOutcomes() {
        PlayerPreferenceModel model = new PlayerPreferenceModel();

        CompanionTask gatherWood = new CompanionTask("GATHER_RESOURCE", "gathering_resources", "dialogue-player", slot("resource_type", "wood"), 10L, "test");
        CompanionTask gatherStone = new CompanionTask("GATHER_RESOURCE", "gathering_resources", "dialogue-player", slot("resource_type", "stone"), 20L, "test");
        CompanionTask exploreCave = new CompanionTask("EXPLORE_AREA", "exploration_navigation", "dialogue-player", slot("search_target", "cave"), 30L, "test");

        model.recordTaskOutcome(gatherWood, true);
        model.recordTaskOutcome(gatherWood, true);
        model.recordTaskOutcome(gatherStone, false);
        model.recordTaskOutcome(exploreCave, true);

        assertEquals(Optional.of("wood"), model.preferredGatherTarget());
        assertEquals(Optional.of("cave"), model.preferredExplorationTarget());
        assertTrue(model.gatherBias("wood") > model.gatherBias("stone"));
    }

    @Test
    void learnsFarmingPreferenceFromCropCommands() {
        PlayerPreferenceModel model = new PlayerPreferenceModel();
        model.observeIntent(intentFor("PLANT_CROPS", slot("crop_type", "wheat")));
        model.observeIntent(intentFor("HARVEST_RIPE_CROPS", slot("crop_type", "wheat")));
        model.observeIntent(intentFor("PLANT_CROPS", slot("crop_type", "carrot")));

        assertEquals(Optional.of("wheat"), model.preferredFarmingTarget());
        assertTrue(model.summarizePreferences().contains("farm=wheat"));
    }

    @Test
    void testPreferenceUpdate() {
        PlayerPreferenceModel model = new PlayerPreferenceModel();
        model.updatePreference("activity", "gather", 0.9F);
        model.updatePreference("activity", "gather", 0.4F);

        assertEquals("gather", model.suggestAction(List.of("explore", "gather", "build")));
    }

    @Test
    void testActionSuggestion() {
        PlayerPreferenceModel model = new PlayerPreferenceModel();
        model.updatePreference("task", "explore", 1.0F);
        model.observeIntent(intentFor("EXPLORE_AREA", slot("search_target", "cave")));

        assertEquals("explore", model.suggestAction(List.of("gather", "explore")));
    }

    private DialogueIntent intentFor(String actionId, JsonObject params) {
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

    private JsonObject slot(String key, String value) {
        JsonObject params = new JsonObject();
        params.addProperty(key, value);
        return params;
    }
}
