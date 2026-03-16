package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;

final class AutonomyLoopRegressionTest {
    private final SupportedCanonicalTaskCompiler compiler = new SupportedCanonicalTaskCompiler();

    @Test
    void structuredExploreIntentCompilesIntoExploreDirective() {
        String response = """
            {
              "choices": [
                {
                  "message": {
                    "content": "{\\"intent\\":\\"conversation\\",\\"intent_family\\":\\"exploration_navigation\\",\\"subaction\\":\\"search_for_resource_area\\",\\"target\\":\\"forest\\",\\"slots\\":{\\"search_target\\":\\"forest\\"},\\"speech\\":\\"근처 숲 쪽을 먼저 정찰해볼게.\\",\\"goal\\":\\"search nearby forest-like area\\",\\"parameters\\":{},\\"clarification_required\\":false,\\"unsupported_reason\\":null,\\"canonical_actions\\":[\\"EXPLORE_AREA\\"],\\"confidence\\":0.81,\\"brief_reason\\":\\"The player asked for nearby forest scouting.\\",\\"plan\\":[{\\"step\\":1,\\"action\\":\\"EXPLORE_AREA\\",\\"params\\":{\\"search_target\\":\\"forest\\"},\\"success_condition\\":\\"The companion scouts a nearby forest-like area.\\"}]}"
                  }
                }
              ]
            }
            """;

        DialogueIntent intent = OpenAiDialogueModelClient.parseIntentFromResponseBody("근처 숲 찾아봐", response).orElseThrow();
        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals("exploration_navigation", intent.intentFamily().orElseThrow());
        assertEquals("forest", intent.slots().get("search_target").getAsString());
        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.EXPLORE_AREA, task.kind());
        assertTrue(task.directive().isPresent());
    }

    @Test
    void structuredStatusIntentCompilesIntoReportingTaskWithoutDirective() {
        String response = """
            {
              "choices": [
                {
                  "message": {
                    "content": "{\\"intent\\":\\"conversation\\",\\"intent_family\\":\\"observation_reporting\\",\\"subaction\\":\\"status_report\\",\\"target\\":null,\\"slots\\":{},\\"speech\\":\\"지금 상태를 짧게 말해볼게.\\",\\"goal\\":\\"report current status\\",\\"parameters\\":{},\\"clarification_required\\":false,\\"unsupported_reason\\":null,\\"canonical_actions\\":[\\"REPORT_STATUS\\"],\\"confidence\\":0.77,\\"brief_reason\\":\\"The player asked for a status report.\\",\\"plan\\":[{\\"step\\":1,\\"action\\":\\"REPORT_STATUS\\",\\"params\\":{},\\"success_condition\\":\\"The companion reports the current planner state.\\"}]}"
                  }
                }
              ]
            }
            """;

        DialogueIntent intent = OpenAiDialogueModelClient.parseIntentFromResponseBody("지금 뭐해", response).orElseThrow();
        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals("observation_reporting", intent.intentFamily().orElseThrow());
        assertEquals("status_report", intent.subaction().orElseThrow());
        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.REPORT_STATUS, task.kind());
        assertTrue(task.directive().isEmpty());
    }

    @Test
    void structuredPrepareFarmlandIntentCompilesIntoRuntimeDirective() {
        JsonObject intentJson = new JsonObject();
        intentJson.addProperty("intent", "conversation");
        intentJson.addProperty("intent_family", "farming_crops");
        intentJson.addProperty("subaction", "prepare_farmland");
        intentJson.add("target", null);
        JsonObject slots = new JsonObject();
        slots.addProperty("crop_type", "wheat");
        intentJson.add("slots", slots);
        intentJson.addProperty("speech", "I will prepare nearby farmland.");
        intentJson.addProperty("goal", "prepare nearby farmland");
        intentJson.add("parameters", new JsonObject());
        intentJson.addProperty("clarification_required", false);
        intentJson.add("unsupported_reason", null);
        JsonArray canonicalActions = new JsonArray();
        canonicalActions.add("PREPARE_FARMLAND");
        intentJson.add("canonical_actions", canonicalActions);
        intentJson.addProperty("confidence", 0.78D);
        intentJson.addProperty("brief_reason", "The player asked the companion to prepare nearby farmland.");
        JsonObject planStep = new JsonObject();
        planStep.addProperty("step", 1);
        planStep.addProperty("action", "PREPARE_FARMLAND");
        JsonObject planParams = new JsonObject();
        planParams.addProperty("crop_type", "wheat");
        planStep.add("params", planParams);
        planStep.addProperty("success_condition", "The companion tills nearby dirt or grass into farmland when a hoe is available.");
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

        DialogueIntent intent = OpenAiDialogueModelClient.parseIntentFromResponseBody("??? ???", response.toString()).orElseThrow();

        assertEquals("farming_crops", intent.intentFamily().orElseThrow());
        assertEquals("prepare_farmland", intent.subaction().orElseThrow());
        assertTrue(intent.unsupportedReason().isEmpty());
        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.PREPARE_FARMLAND, this.compiler.compile(intent).orElseThrow().kind());
    }
}
