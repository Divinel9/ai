package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Test;

final class NluGoldenSetTest {
    private static final Path GOLDEN_SET = Path.of(".agents", "skills", "minecraft-omni-interaction", "assets", "nlu_golden_set_kr.json");

    private final KoreanTextNormalizer normalizer = new KoreanTextNormalizer();
    private final KoreanIntentHeuristics heuristics = new KoreanIntentHeuristics();

    @Test
    void matchesSelectedSupportedGoldenExamples() throws IOException {
        assertGolden("follow_positioning", "follow_player", DialogueIntentType.FOLLOW, false);
        assertGolden("follow_positioning", "keep_distance", DialogueIntentType.FOLLOW, false);
        assertGolden("follow_positioning", "guard_area", DialogueIntentType.FOLLOW, false);
        assertGolden("follow_positioning", "patrol_area", DialogueIntentType.FOLLOW, false);
        assertGolden("follow_positioning", "lead_way", DialogueIntentType.FOLLOW, false);
        assertGolden("follow_positioning", "hold_position", DialogueIntentType.WAIT, false);
        assertGolden("observation_reporting", "status_report", DialogueIntentType.STATUS, false);
        assertGolden("gathering_resources", "gather_resource", DialogueIntentType.GATHER, false);
        assertGolden("gathering_resources", "bring_to_player", DialogueIntentType.FREEFORM_CONVERSATION, false);
        assertGolden("building_placing", "build_structure", DialogueIntentType.BUILD, false);
        assertGolden("mining_digging", "flatten_area", DialogueIntentType.DIG, false);
    }

    @Test
    void matchesSelectedInventoryAndCraftExamples() throws IOException {
        assertGolden("inventory_storage", "store_items", DialogueIntentType.FREEFORM_CONVERSATION, false);
        assertGolden("inventory_storage", "store_items", DialogueIntentType.FREEFORM_CONVERSATION, false);
        assertGolden("inventory_storage", "give_item_to_player", DialogueIntentType.FREEFORM_CONVERSATION, false);
        assertGolden("inventory_storage", "retrieve_items", DialogueIntentType.FREEFORM_CONVERSATION, false);
        assertGolden("inventory_storage", "retrieve_items", DialogueIntentType.FREEFORM_CONVERSATION, false);
        assertGolden("inventory_storage", "retrieve_items", DialogueIntentType.FREEFORM_CONVERSATION, false);
        assertGolden("inventory_storage", "take_item_from_player", DialogueIntentType.FREEFORM_CONVERSATION, false);
        assertGolden("inventory_storage", "equip_item", DialogueIntentType.FREEFORM_CONVERSATION, false);
        assertGolden("inventory_storage", "sort_inventory", DialogueIntentType.FREEFORM_CONVERSATION, false);
        assertGolden("farming_crops", "plant_crops", DialogueIntentType.FREEFORM_CONVERSATION, false);
        assertGolden("farming_crops", "harvest_ripe", DialogueIntentType.FREEFORM_CONVERSATION, false);
        assertGolden("redstone_utility", "ring_bell", DialogueIntentType.FREEFORM_CONVERSATION, false);
        assertGolden("redstone_utility", "sign_text", DialogueIntentType.FREEFORM_CONVERSATION, true);
        assertGolden("redstone_utility", "jukebox", DialogueIntentType.FREEFORM_CONVERSATION, false);
        assertGolden("crafting_processing", "smelt_or_cook", DialogueIntentType.FREEFORM_CONVERSATION, false);
        assertGolden("crafting_processing", "craft_recipe", DialogueIntentType.FREEFORM_CONVERSATION, false);
        assertGolden("dimension_portal", "build_nether_portal", DialogueIntentType.FREEFORM_CONVERSATION, true);
    }


    private void assertGolden(String family, String subaction, DialogueIntentType expectedType, boolean unsupported) throws IOException {
        assertGolden(family, subaction, null, expectedType, unsupported);
    }

    private void assertGolden(String family, String subaction, String utteranceFilter, DialogueIntentType expectedType, boolean unsupported) throws IOException {
        JsonObject sample = findGoldenSample(family, subaction, utteranceFilter).orElseThrow();
        String utterance = sample.get("utterance").getAsString();

        DialogueIntent intent = this.heuristics.infer(this.normalizer.normalize(utterance), utterance).orElseThrow();

        assertEquals(expectedType, intent.type(), utterance);
        assertEquals(family, intent.intentFamily().orElseThrow(), utterance);
        assertEquals(subaction, intent.subaction().orElseThrow(), utterance);
        if (unsupported) {
            assertTrue(intent.unsupportedReason().isPresent() || intent.clarificationRequired(), utterance);
        } else {
            assertFalse(intent.clarificationRequired(), utterance);
            assertTrue(intent.unsupportedReason().isEmpty(), utterance);
        }
    }

    private Optional<JsonObject> findGoldenSample(String family, String subaction, String utteranceFilter) throws IOException {
        JsonArray items = JsonParser.parseString(Files.readString(GOLDEN_SET)).getAsJsonArray();
        for (int i = 0; i < items.size(); i++) {
            JsonObject item = items.get(i).getAsJsonObject();
            if (family.equals(item.get("expected_intent_family").getAsString())
                && subaction.equals(item.get("expected_subaction").getAsString())
                && (utteranceFilter == null || utteranceFilter.equals(item.get("utterance").getAsString()))) {
                return Optional.of(item);
            }
        }
        return Optional.empty();
    }
}
