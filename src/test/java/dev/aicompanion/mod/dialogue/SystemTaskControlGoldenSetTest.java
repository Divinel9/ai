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
import org.junit.jupiter.api.Test;

final class SystemTaskControlGoldenSetTest {
    private static final Path GOLDEN_SET = Path.of(".agents", "skills", "minecraft-omni-interaction", "assets", "nlu_golden_set_kr.json");

    private final KoreanTextNormalizer normalizer = new KoreanTextNormalizer();
    private final KoreanIntentHeuristics heuristics = new KoreanIntentHeuristics();

    @Test
    void matchesSelectedTaskControlGoldenExamples() throws IOException {
        assertGolden("show_task_queue", 0, "REPORT_TASK_QUEUE");
        assertGolden("cancel_task", 0, "CANCEL_TASK");
        assertGolden("pause_resume", 0, "PAUSE_TASK");
        assertGolden("pause_resume", 1, "RESUME_TASK");
        assertGolden("diagnostics", 0, "REPORT_DIAGNOSTICS");
        assertGolden("voice_policy", 0, "SET_VOICE_POLICY");
        assertGolden("voice_policy", 1, "SET_VOICE_POLICY");
        assertGolden("voice_policy", 2, "SET_VOICE_POLICY");
        assertGolden("despawn_or_standby", 0, "ENTER_STANDBY_MODE");
        assertGolden("despawn_or_standby", 1, "ENTER_STANDBY_MODE");
        assertGolden("despawn_or_standby", 2, "ENTER_STANDBY_MODE");
    }

    private void assertGolden(String subaction, int matchIndex, String action) throws IOException {
        JsonObject sample = findGoldenSample("system_voice_task_control", subaction, matchIndex);
        String utterance = sample.get("utterance").getAsString();

        DialogueIntent intent = this.heuristics.infer(this.normalizer.normalize(utterance), utterance).orElseThrow();

        assertEquals("system_voice_task_control", intent.intentFamily().orElseThrow(), utterance);
        assertEquals(subaction, intent.subaction().orElseThrow(), utterance);
        assertEquals(action, intent.canonicalActions().get(0), utterance);
        assertFalse(intent.clarificationRequired(), utterance);
        assertTrue(intent.unsupportedReason().isEmpty(), utterance);
    }

    private JsonObject findGoldenSample(String family, String subaction, int matchIndex) throws IOException {
        JsonArray items = JsonParser.parseString(Files.readString(GOLDEN_SET)).getAsJsonArray();
        int seen = 0;
        for (int i = 0; i < items.size(); i++) {
            JsonObject item = items.get(i).getAsJsonObject();
            if (family.equals(item.get("expected_intent_family").getAsString())
                && subaction.equals(item.get("expected_subaction").getAsString())) {
                if (seen == matchIndex) {
                    return item;
                }
                seen++;
            }
        }
        throw new IllegalStateException("Missing golden sample for " + family + "/" + subaction + " #" + matchIndex);
    }
}