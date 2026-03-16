package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;

final class OpenAiDialogueModelClientTest {
    @Test
    void parsesBuildIntentFromResponsesEnvelope() {
        String response = """
            {
              "output": [
                {
                  "type": "message",
                  "content": [
                    {
                      "type": "output_text",
                      "text": "{\\\"intent\\\":\\\"build\\\",\\\"intent_family\\\":\\\"building_placing\\\",\\\"subaction\\\":\\\"build_structure\\\",\\\"target\\\":\\\"small_house\\\",\\\"slots\\\":{\\\"structure_type\\\":\\\"small_house\\\"},\\\"speech\\\":\\\"Build a small house nearby.\\\",\\\"goal\\\":\\\"build a small nearby house\\\",\\\"parameters\\\":{\\\"ask_before_building\\\":true},\\\"clarification_required\\\":false,\\\"unsupported_reason\\\":null,\\\"canonical_actions\\\":[\\\"BUILD_STRUCTURE\\\"],\\\"confidence\\\":0.91,\\\"brief_reason\\\":\\\"The request is a practical nearby house build.\\\",\\\"plan\\\":[{\\\"step\\\":1,\\\"action\\\":\\\"BUILD_STRUCTURE\\\",\\\"params\\\":{\\\"target\\\":\\\"small_house\\\"},\\\"success_condition\\\":\\\"The build executor selects a nearby safe site and starts placing blocks.\\\"}]}"
                    }
                  ]
                }
              ]
            }
            """;

        DialogueIntent intent = OpenAiDialogueModelClient.parseIntentFromResponseBody("build house", response).orElseThrow();

        assertEquals(DialogueIntentType.BUILD, intent.type());
        assertEquals("building_placing", intent.intentFamily().orElseThrow());
        assertEquals("build_structure", intent.subaction().orElseThrow());
        assertEquals("BUILD_STRUCTURE", intent.plan().getFirst().action());
    }

    @Test
    void parsesWaitIntentFromChatCompletionsEnvelope() {
        String response = """
            {
              "choices": [
                {
                  "message": {
                    "content": "{\\\"intent\\\":\\\"wait\\\",\\\"intent_family\\\":\\\"follow_positioning\\\",\\\"subaction\\\":\\\"hold_position\\\",\\\"target\\\":null,\\\"slots\\\":{},\\\"speech\\\":\\\"Wait here.\\\",\\\"goal\\\":\\\"hold position\\\",\\\"parameters\\\":{},\\\"clarification_required\\\":false,\\\"unsupported_reason\\\":null,\\\"canonical_actions\\\":[\\\"WAIT\\\"],\\\"confidence\\\":0.8,\\\"brief_reason\\\":\\\"The player asked the companion to wait.\\\",\\\"plan\\\":[{\\\"step\\\":1,\\\"action\\\":\\\"WAIT\\\",\\\"params\\\":{},\\\"success_condition\\\":\\\"Companion directive becomes WAIT and the companion holds position.\\\"}]}"
                  }
                }
              ]
            }
            """;

        DialogueIntent intent = OpenAiDialogueModelClient.parseIntentFromResponseBody("wait", response).orElseThrow();

        assertEquals(DialogueIntentType.WAIT, intent.type());
        assertEquals("WAIT", intent.plan().getFirst().action());
    }

    @Test
    void promotesKeepDistanceFollowPlanWithoutLosingSubaction() {
        String response = """
            {
              "choices": [
                {
                  "message": {
                    "content": "{\\\"intent\\\":\\\"conversation\\\",\\\"intent_family\\\":\\\"follow_positioning\\\",\\\"subaction\\\":\\\"keep_distance\\\",\\\"target\\\":null,\\\"slots\\\":{\\\"distance_policy\\\":\\\"far\\\",\\\"distance_blocks\\\":6.5},\\\"speech\\\":\\\"I will keep a little distance while following.\\\",\\\"goal\\\":\\\"follow nearby without crowding the player\\\",\\\"parameters\\\":{},\\\"clarification_required\\\":false,\\\"unsupported_reason\\\":null,\\\"canonical_actions\\\":[\\\"FOLLOW_PLAYER\\\"],\\\"confidence\\\":0.86,\\\"brief_reason\\\":\\\"The player asked for looser follow spacing.\\\",\\\"plan\\\":[{\\\"step\\\":1,\\\"action\\\":\\\"FOLLOW_PLAYER\\\",\\\"params\\\":{\\\"distance_policy\\\":\\\"far\\\",\\\"distance_blocks\\\":6.5},\\\"success_condition\\\":\\\"Companion follows while keeping a bit more spacing.\\\"}]}"
                  }
                }
              ]
            }
            """;

        DialogueIntent intent = OpenAiDialogueModelClient.parseIntentFromResponseBody("keep some distance", response).orElseThrow();

        assertEquals(DialogueIntentType.FOLLOW, intent.type());
        assertEquals("follow_positioning", intent.intentFamily().orElseThrow());
        assertEquals("keep_distance", intent.subaction().orElseThrow());
        assertEquals("far", intent.slots().get("distance_policy").getAsString());
    }

        @Test
    void promotesPatrolAreaPlanWithoutLosingSubaction() {
        String response = """
            {
              "choices": [
                {
                  "message": {
                    "content": "{\\\"intent\\\":\\\"follow\\\",\\\"intent_family\\\":\\\"follow_positioning\\\",\\\"subaction\\\":\\\"patrol_area\\\",\\\"target\\\":null,\\\"slots\\\":{\\\"location\\\":\\\"current_area\\\",\\\"radius\\\":6},\\\"speech\\\":\\\"I will patrol this area.\\\",\\\"goal\\\":\\\"patrol the nearby area\\\",\\\"parameters\\\":{},\\\"clarification_required\\\":false,\\\"unsupported_reason\\\":null,\\\"canonical_actions\\\":[\\\"PATROL_AREA\\\"],\\\"confidence\\\":0.84,\\\"brief_reason\\\":\\\"The player asked for a local patrol.\\\",\\\"plan\\\":[{\\\"step\\\":1,\\\"action\\\":\\\"PATROL_AREA\\\",\\\"params\\\":{\\\"location\\\":\\\"current_area\\\",\\\"radius\\\":6},\\\"success_condition\\\":\\\"Companion patrols around a nearby anchor area.\\\"}]}"
                  }
                }
              ]
            }
            """;

        DialogueIntent intent = OpenAiDialogueModelClient.parseIntentFromResponseBody("patrol here", response).orElseThrow();

        assertEquals(DialogueIntentType.FOLLOW, intent.type());
        assertEquals("follow_positioning", intent.intentFamily().orElseThrow());
        assertEquals("patrol_area", intent.subaction().orElseThrow());
        assertEquals("PATROL_AREA", intent.canonicalActions().get(0));
    }

    @Test
    void promotesLeadWayPlanWithoutLosingSubaction() {
        String response = """
            {
              "choices": [
                {
                  "message": {
                    "content": "{\\"intent\\":\\"follow\\",\\"intent_family\\":\\"follow_positioning\\",\\"subaction\\":\\"lead_way\\",\\"target\\":null,\\"slots\\":{\\"location\\":\\"village\\",\\"goal\\":\\"village\\"},\\"speech\\":\\"I will lead the way toward the village.\\",\\"goal\\":\\"lead toward the nearby village\\",\\"parameters\\":{},\\"clarification_required\\":false,\\"unsupported_reason\\":null,\\"canonical_actions\\":[\\"LEAD_WAY\\"],\\"confidence\\":0.83,\\"brief_reason\\":\\"The player asked the companion to lead ahead toward a nearby target.\\",\\"memory_citations\\":[\\"retrieval_component_semantic_storage_policy_rare_deliver_to_owner\\"],\\"plan\\":[{\\"step\\":1,\\"action\\":\\"LEAD_WAY\\",\\"params\\":{\\"location\\":\\"village\\",\\"goal\\":\\"village\\"},\\"success_condition\\":\\"Companion moves ahead and guides the player toward a nearby target sector.\\"}]}"
                  }
                }
              ]
            }
            """;

        DialogueIntent intent = OpenAiDialogueModelClient.parseIntentFromResponseBody("lead to village", response).orElseThrow();

        assertEquals(DialogueIntentType.FOLLOW, intent.type());
        assertEquals("follow_positioning", intent.intentFamily().orElseThrow());
        assertEquals("lead_way", intent.subaction().orElseThrow());
        assertEquals("LEAD_WAY", intent.canonicalActions().get(0));
        assertEquals("retrieval_component_semantic_storage_policy_rare_deliver_to_owner", intent.memoryCitations().getFirst());
    }

    @Test
    void promotesRingBellPlanWithoutLosingSubaction() {
        JsonObject intentJson = new JsonObject();
        intentJson.addProperty("intent", "conversation");
        intentJson.addProperty("intent_family", "redstone_utility");
        intentJson.addProperty("subaction", "ring_bell");
        intentJson.add("target", null);
        JsonObject slots = new JsonObject();
        slots.addProperty("block_target", "bell");
        intentJson.add("slots", slots);
        intentJson.addProperty("speech", "I will ring the nearby bell.");
        intentJson.addProperty("goal", "ring a nearby bell");
        intentJson.add("parameters", new JsonObject());
        intentJson.addProperty("clarification_required", false);
        intentJson.add("unsupported_reason", null);
        JsonArray canonicalActions = new JsonArray();
        canonicalActions.add("RING_BELL");
        intentJson.add("canonical_actions", canonicalActions);
        intentJson.addProperty("confidence", 0.82D);
        intentJson.addProperty("brief_reason", "The player asked for a nearby bell interaction.");
        JsonObject planStep = new JsonObject();
        planStep.addProperty("step", 1);
        planStep.addProperty("action", "RING_BELL");
        JsonObject planParams = new JsonObject();
        planParams.addProperty("block_target", "bell");
        planStep.add("params", planParams);
        planStep.addProperty("success_condition", "The companion walks to a nearby bell and rings it once.");
        JsonArray plan = new JsonArray();
        plan.add(planStep);
        intentJson.add("plan", plan);

        JsonObject message = new JsonObject();
        message.addProperty("content", intentJson.toString());
        JsonObject choice = new JsonObject();
        choice.add("message", message);
        JsonArray choices = new JsonArray();
        choices.add(choice);
        JsonObject response = new JsonObject();
        response.add("choices", choices);

        DialogueIntent intent = OpenAiDialogueModelClient.parseIntentFromResponseBody("ring bell", response.toString()).orElseThrow();

        assertEquals(DialogueIntentType.FREEFORM_CONVERSATION, intent.type());
        assertEquals("redstone_utility", intent.intentFamily().orElseThrow());
        assertEquals("ring_bell", intent.subaction().orElseThrow());
        assertEquals("RING_BELL", intent.canonicalActions().get(0));
    }

    @Test
    void promotesJukeboxPlanWithoutLosingSubaction() {
        JsonObject intentJson = new JsonObject();
        intentJson.addProperty("intent", "conversation");
        intentJson.addProperty("intent_family", "redstone_utility");
        intentJson.addProperty("subaction", "jukebox");
        intentJson.add("target", null);
        JsonObject slots = new JsonObject();
        slots.addProperty("item_target", "music_disc");
        intentJson.add("slots", slots);
        intentJson.addProperty("speech", "I will play a carried disc in the nearby jukebox.");
        intentJson.addProperty("goal", "play nearby jukebox music");
        intentJson.add("parameters", new JsonObject());
        intentJson.addProperty("clarification_required", false);
        intentJson.add("unsupported_reason", null);
        JsonArray canonicalActions = new JsonArray();
        canonicalActions.add("PLAY_JUKEBOX");
        intentJson.add("canonical_actions", canonicalActions);
        intentJson.addProperty("confidence", 0.82D);
        intentJson.addProperty("brief_reason", "The player asked for nearby jukebox playback.");
        JsonObject planStep = new JsonObject();
        planStep.addProperty("step", 1);
        planStep.addProperty("action", "PLAY_JUKEBOX");
        JsonObject planParams = new JsonObject();
        planParams.addProperty("item_target", "music_disc");
        planStep.add("params", planParams);
        planStep.addProperty("success_condition", "The companion walks to a nearby jukebox and starts playback with a carried music disc.");
        JsonArray plan = new JsonArray();
        plan.add(planStep);
        intentJson.add("plan", plan);

        JsonObject message = new JsonObject();
        message.addProperty("content", intentJson.toString());
        JsonObject choice = new JsonObject();
        choice.add("message", message);
        JsonArray choices = new JsonArray();
        choices.add(choice);
        JsonObject response = new JsonObject();
        response.add("choices", choices);

        DialogueIntent intent = OpenAiDialogueModelClient.parseIntentFromResponseBody("play music", response.toString()).orElseThrow();

        assertEquals(DialogueIntentType.FREEFORM_CONVERSATION, intent.type());
        assertEquals("redstone_utility", intent.intentFamily().orElseThrow());
        assertEquals("jukebox", intent.subaction().orElseThrow());
        assertEquals("PLAY_JUKEBOX", intent.canonicalActions().get(0));
    }

    @Test
    void promotesConversationCombatPlanAndRecoversSlimeTargetFromUtterance() {
        String response = """
            {
              "choices": [
                {
                  "message": {
                    "content": "{\\\"intent\\\":\\\"conversation\\\",\\\"intent_family\\\":\\\"protection_combat\\\",\\\"subaction\\\":\\\"attack_entity\\\",\\\"target\\\":null,\\\"slots\\\":{},\\\"speech\\\":\\\"Okay, I will help in combat.\\\",\\\"goal\\\":\\\"Support the player in combat.\\\",\\\"parameters\\\":{},\\\"clarification_required\\\":false,\\\"unsupported_reason\\\":null,\\\"canonical_actions\\\":[\\\"FOLLOW_PLAYER\\\",\\\"COMBAT_SUPPORT\\\"],\\\"confidence\\\":0.9,\\\"brief_reason\\\":\\\"The player asked for help fighting a slime.\\\",\\\"plan\\\":[{\\\"step\\\":1,\\\"action\\\":\\\"FOLLOW_PLAYER\\\",\\\"params\\\":{},\\\"success_condition\\\":\\\"Companion closes the gap to the player.\\\"},{\\\"step\\\":2,\\\"action\\\":\\\"COMBAT_SUPPORT\\\",\\\"params\\\":{},\\\"success_condition\\\":\\\"Companion engages a nearby hostile target.\\\"}]}"
                  }
                }
              ]
            }
            """;

        DialogueIntent intent = OpenAiDialogueModelClient.parseIntentFromResponseBody("slime help", response).orElseThrow();

        assertEquals(DialogueIntentType.COMBAT, intent.type());
        assertEquals("protection_combat", intent.intentFamily().orElseThrow());
        assertEquals("slime", intent.slots().get("entity_target").getAsString());
        assertEquals("FOLLOW_PLAYER", intent.plan().getFirst().action());
    }

    @Test
    void promotesConversationCombatPlanAndRecoversTypedNearbyTargetFromUtterance() {
        String response = """
            {
              "choices": [
                {
                  "message": {
                    "content": "{\\\"intent\\\":\\\"conversation\\\",\\\"intent_family\\\":\\\"protection_combat\\\",\\\"subaction\\\":\\\"attack_entity\\\",\\\"target\\\":null,\\\"slots\\\":{},\\\"speech\\\":\\\"Okay, I will take the fight.\\\",\\\"goal\\\":\\\"Handle the nearby threat.\\\",\\\"parameters\\\":{},\\\"clarification_required\\\":false,\\\"unsupported_reason\\\":null,\\\"canonical_actions\\\":[\\\"COMBAT_SUPPORT\\\"],\\\"confidence\\\":0.88,\\\"brief_reason\\\":\\\"The player asked for nearby creeper support.\\\",\\\"plan\\\":[{\\\"step\\\":1,\\\"action\\\":\\\"COMBAT_SUPPORT\\\",\\\"params\\\":{},\\\"success_condition\\\":\\\"Companion engages a nearby hostile target.\\\"}]}"
                  }
                }
              ]
            }
            """;

        DialogueIntent intent = OpenAiDialogueModelClient.parseIntentFromResponseBody("nearby creeper help", response).orElseThrow();

        assertEquals(DialogueIntentType.COMBAT, intent.type());
        assertEquals("creeper", intent.slots().get("entity_target").getAsString());
        assertEquals("creeper", intent.slots().get("entity_filter").getAsString());
        assertTrue(intent.slots().get("nearby_only").getAsBoolean());
    }

    @Test
    void promotesConversationRecoveryPlanAndRecoversRetreatModeFromUtterance() {
        String response = """
            {
              "choices": [
                {
                  "message": {
                    "content": "{\\\"intent\\\":\\\"conversation\\\",\\\"intent_family\\\":\\\"fluids_fire_hazards\\\",\\\"subaction\\\":\\\"recover_to_safety\\\",\\\"target\\\":null,\\\"slots\\\":{},\\\"speech\\\":\\\"I will fall back to a safer spot.\\\",\\\"goal\\\":\\\"retreat from immediate danger\\\",\\\"parameters\\\":{},\\\"clarification_required\\\":false,\\\"unsupported_reason\\\":null,\\\"canonical_actions\\\":[\\\"RECOVER_TO_SAFETY\\\"],\\\"confidence\\\":0.86,\\\"brief_reason\\\":\\\"The player asked for an immediate retreat.\\\",\\\"plan\\\":[{\\\"step\\\":1,\\\"action\\\":\\\"RECOVER_TO_SAFETY\\\",\\\"params\\\":{},\\\"success_condition\\\":\\\"The companion moves toward a safer nearby position.\\\"}]}"
                  }
                }
              ]
            }
            """;

        DialogueIntent intent = OpenAiDialogueModelClient.parseIntentFromResponseBody("run away", response).orElseThrow();

        assertEquals(DialogueIntentType.FREEFORM_CONVERSATION, intent.type());
        assertEquals("fluids_fire_hazards", intent.intentFamily().orElseThrow());
        assertEquals("recover_to_safety", intent.subaction().orElseThrow());
        assertEquals("RECOVER_TO_SAFETY", intent.canonicalActions().get(0));
        assertEquals("retreat", intent.slots().get("recovery_mode").getAsString());
    }

    @Test
    void promotesConversationRecoveryPlanAndRecoversHideModeFromUtterance() {
        String response = """
            {
              "choices": [
                {
                  "message": {
                    "content": "{\\\"intent\\\":\\\"conversation\\\",\\\"intent_family\\\":\\\"fluids_fire_hazards\\\",\\\"subaction\\\":\\\"recover_to_safety\\\",\\\"target\\\":null,\\\"slots\\\":{},\\\"speech\\\":\\\"I will find cover.\\\",\\\"goal\\\":\\\"move to nearby cover\\\",\\\"parameters\\\":{},\\\"clarification_required\\\":false,\\\"unsupported_reason\\\":null,\\\"canonical_actions\\\":[\\\"RECOVER_TO_SAFETY\\\"],\\\"confidence\\\":0.84,\\\"brief_reason\\\":\\\"The player asked to hide.\\\",\\\"plan\\\":[{\\\"step\\\":1,\\\"action\\\":\\\"RECOVER_TO_SAFETY\\\",\\\"params\\\":{},\\\"success_condition\\\":\\\"The companion moves toward nearby cover.\\\"}]}"
                  }
                }
              ]
            }
            """;

        DialogueIntent intent = OpenAiDialogueModelClient.parseIntentFromResponseBody("hide", response).orElseThrow();

        assertEquals("fluids_fire_hazards", intent.intentFamily().orElseThrow());
        assertEquals("RECOVER_TO_SAFETY", intent.canonicalActions().get(0));
        assertEquals("hide", intent.slots().get("recovery_mode").getAsString());
    }

    @Test
    void preservesInventoryQuantitySlotsFromStructuredResponse() {
        String response = """
            {
              "choices": [
                {
                  "message": {
                    "content": "{\\\"intent\\\":\\\"conversation\\\",\\\"intent_family\\\":\\\"inventory_storage\\\",\\\"subaction\\\":\\\"retrieve_items\\\",\\\"target\\\":\\\"iron\\\",\\\"slots\\\":{\\\"item_target\\\":\\\"iron\\\",\\\"item_count\\\":8},\\\"speech\\\":\\\"I will retrieve eight iron.\\\",\\\"goal\\\":\\\"retrieve eight iron from a nearby container\\\",\\\"parameters\\\":{},\\\"clarification_required\\\":false,\\\"unsupported_reason\\\":null,\\\"canonical_actions\\\":[\\\"RETRIEVE_ITEMS_FROM_CONTAINER\\\"],\\\"confidence\\\":0.81,\\\"brief_reason\\\":\\\"The player asked for a bounded nearby container retrieval.\\\",\\\"plan\\\":[{\\\"step\\\":1,\\\"action\\\":\\\"RETRIEVE_ITEMS_FROM_CONTAINER\\\",\\\"params\\\":{\\\"item_target\\\":\\\"iron\\\",\\\"item_count\\\":8},\\\"success_condition\\\":\\\"The companion retrieves up to eight matching items from a nearby chest or barrel.\\\"}]}"
                  }
                }
              ]
            }
            """;

        DialogueIntent intent = OpenAiDialogueModelClient.parseIntentFromResponseBody("retrieve iron", response).orElseThrow();

        assertEquals("inventory_storage", intent.intentFamily().orElseThrow());
        assertEquals("retrieve_items", intent.subaction().orElseThrow());
        assertEquals(8, intent.slots().get("item_count").getAsInt());
    }

    @Test
    void preservesEquipmentSlotFromStructuredResponse() {
        String response = """
            {
              "choices": [
                {
                  "message": {
                    "content": "{\\\"intent\\\":\\\"conversation\\\",\\\"intent_family\\\":\\\"inventory_storage\\\",\\\"subaction\\\":\\\"equip_item\\\",\\\"target\\\":\\\"helmet\\\",\\\"slots\\\":{\\\"item_target\\\":\\\"helmet\\\",\\\"equipment_slot\\\":\\\"head\\\"},\\\"speech\\\":\\\"I will equip the helmet.\\\",\\\"goal\\\":\\\"equip a helmet\\\",\\\"parameters\\\":{},\\\"clarification_required\\\":false,\\\"unsupported_reason\\\":null,\\\"canonical_actions\\\":[\\\"EQUIP_ITEM\\\"],\\\"confidence\\\":0.81,\\\"brief_reason\\\":\\\"The player asked for a head-slot equipment change.\\\",\\\"plan\\\":[{\\\"step\\\":1,\\\"action\\\":\\\"EQUIP_ITEM\\\",\\\"params\\\":{\\\"item_target\\\":\\\"helmet\\\",\\\"equipment_slot\\\":\\\"head\\\"},\\\"success_condition\\\":\\\"The companion equips a matching carried helmet if available.\\\"}]}"
                  }
                }
              ]
            }
            """;

        DialogueIntent intent = OpenAiDialogueModelClient.parseIntentFromResponseBody("equip helmet", response).orElseThrow();

        assertEquals("inventory_storage", intent.intentFamily().orElseThrow());
        assertEquals("equip_item", intent.subaction().orElseThrow());
        assertEquals("head", intent.slots().get("equipment_slot").getAsString());
        assertTrue(intent.plan().size() == 1);
    }
}
