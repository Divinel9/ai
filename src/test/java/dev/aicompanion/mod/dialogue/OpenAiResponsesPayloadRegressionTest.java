package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

final class OpenAiResponsesPayloadRegressionTest {
    @Test
    void usesResponsesTextFormatJsonSchemaWithoutLegacyResponseFormatField() {
        JsonObject textFormat = OpenAiDialogueModelClient.buildResponsesTextFormatForTest();
        JsonObject payload = OpenAiDialogueModelClient.buildResponsesPayloadEnvelopeForTest();
        JsonObject text = payload.getAsJsonObject("text");

        assertEquals("json_schema", textFormat.get("type").getAsString());
        assertEquals("companion_dialogue_intent", textFormat.get("name").getAsString());
        assertTrue(textFormat.get("strict").getAsBoolean());
        assertEquals(textFormat, text.getAsJsonObject("format"));
        assertFalse(payload.has("response_format"));
    }

    @Test
    void exposesRecoveryActionInAvailableActions() {
        JsonArray actions = OpenAiDialogueModelClient.availableActionsForTest();

        boolean found = false;
        for (int i = 0; i < actions.size(); i++) {
            if ("RECOVER_TO_SAFETY".equals(actions.get(i).getAsString())) {
                found = true;
                break;
            }
        }
        assertTrue(found);
    }
}
