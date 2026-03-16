package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

final class PromptSchemaTaskControlRegressionTest {
    private static final Path OUTPUT_SCHEMA = Path.of("prompts", "output_schema.json");
    private static final Path SYSTEM_PROMPT = Path.of("prompts", "companion_system_prompt.txt");

    @Test
    void schemaIncludesTaskControlActions() throws IOException {
        String schema = Files.readString(OUTPUT_SCHEMA);

        assertTrue(schema.contains("REPORT_TASK_QUEUE"));
        assertTrue(schema.contains("REPORT_DIAGNOSTICS"));
        assertTrue(schema.contains("CANCEL_TASK"));
        assertTrue(schema.contains("PAUSE_TASK"));
        assertTrue(schema.contains("RESUME_TASK"));
        assertTrue(schema.contains("ENTER_STANDBY_MODE"));
        assertTrue(schema.contains("SET_VOICE_POLICY"));
        assertTrue(schema.contains("SET_SUBTITLE_POLICY"));
        assertTrue(schema.contains("PATROL_AREA"));
        assertTrue(schema.contains("PREPARE_FARMLAND"));
        assertTrue(schema.contains("RING_BELL"));
        assertTrue(schema.contains("PLAY_JUKEBOX"));
        assertTrue(schema.contains("memory_citations"));
    }

    @Test
    void promptMentionsTaskControlRuntimeAndExamples() throws IOException {
        String prompt = Files.readString(SYSTEM_PROMPT);

        assertTrue(prompt.contains("report the current queued task list"));
        assertTrue(prompt.contains("report read-only runtime diagnostics"));
        assertTrue(prompt.contains("cancel the current queued work safely"));
        assertTrue(prompt.contains("show the current task queue"));
        assertTrue(prompt.contains("canonical_actions=`[\"REPORT_TASK_QUEUE\"]`"));
        assertTrue(prompt.contains("canonical_actions=`[\"REPORT_DIAGNOSTICS\"]`"));
        assertTrue(prompt.contains("canonical_actions=`[\"CANCEL_TASK\"]`"));
        assertTrue(prompt.contains("canonical_actions=`[\"PAUSE_TASK\"]`"));
        assertTrue(prompt.contains("canonical_actions=`[\"RESUME_TASK\"]`"));
        assertTrue(prompt.contains("canonical_actions=`[\"ENTER_STANDBY_MODE\"]`"));
        assertTrue(prompt.contains("canonical_actions=`[\"SET_VOICE_POLICY\", \"SET_SUBTITLE_POLICY\"]`"));
        assertTrue(prompt.contains("canonical_actions=`[\"PATROL_AREA\"]`"));
        assertTrue(prompt.contains("till nearby dirt/grass/path blocks into farmland"));
        assertTrue(prompt.contains("canonical_actions=`[\"PREPARE_FARMLAND\"]`"));
        assertTrue(prompt.contains("if the player wants nearby dirt or grass tilled into farmland, use PREPARE_FARMLAND"));
        assertTrue(prompt.contains("ring a nearby bell"));
        assertTrue(prompt.contains("canonical_actions=`[\"RING_BELL\"]`"));
        assertTrue(prompt.contains("if the player wants a nearby bell rung, use RING_BELL"));
        assertTrue(prompt.contains("start nearby jukebox playback with a carried music disc"));
        assertTrue(prompt.contains("canonical_actions=`[\"PLAY_JUKEBOX\"]`"));
        assertTrue(prompt.contains("if the player wants nearby jukebox playback and a carried music disc is available, use PLAY_JUKEBOX"));
        assertTrue(prompt.contains("family=`redstone_utility`, subaction=`sign_text`"));
        assertTrue(prompt.contains("family=`redstone_utility`, subaction=`jukebox`"));
        assertTrue(prompt.contains("if the player asks for sign writing/reading before a runtime exists"));
        assertTrue(prompt.contains("memory_citations"));
        assertTrue(prompt.contains("memory citation catalog"));
    }
}
