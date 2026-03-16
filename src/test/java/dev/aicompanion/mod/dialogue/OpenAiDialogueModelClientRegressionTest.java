package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

final class OpenAiDialogueModelClientRegressionTest {
    @Test
    void infersSquareAreaDigCountFromOriginalMessageWhenProviderOmitsIt() {
        JsonObject intentJson = new JsonObject();
        intentJson.addProperty("intent", "dig");
        intentJson.addProperty("intent_family", "mining_digging");
        intentJson.addProperty("subaction", "flatten_area");
        intentJson.add("target", JsonNull.INSTANCE);
        intentJson.add("slots", new JsonObject());
        intentJson.addProperty("speech", "I will dig the area.");
        intentJson.addProperty("goal", "dig a 7x7 area nearby");
        intentJson.add("parameters", new JsonObject());
        intentJson.addProperty("clarification_required", false);
        intentJson.add("unsupported_reason", JsonNull.INSTANCE);
        JsonArray canonicalActions = new JsonArray();
        canonicalActions.add("DIG_TERRAIN");
        intentJson.add("canonical_actions", canonicalActions);
        intentJson.addProperty("confidence", 0.82D);
        intentJson.addProperty("brief_reason", "The player asked for a 7x7 dig area.");
        JsonObject planStep = new JsonObject();
        planStep.addProperty("step", 1);
        planStep.addProperty("action", "DIG_TERRAIN");
        planStep.add("params", new JsonObject());
        planStep.addProperty("success_condition", "The companion starts digging the requested area.");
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

        DialogueIntent intent = OpenAiDialogueModelClient.parseIntentFromResponseBody("dig 7x7 area here", response.toString()).orElseThrow();

        assertEquals(DialogueIntentType.DIG, intent.type());
        assertEquals("DIG_TERRAIN", intent.canonicalActions().getFirst());
        assertEquals(49, intent.slots().get("item_count").getAsInt());
    }
}