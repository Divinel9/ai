package dev.aicompanion.mod.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.behavior.RuntimeTaskResult;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskStatus;
import org.junit.jupiter.api.Test;

final class AgentContextBuilderTest {
    @Test
    void appendsLatestActionResultFieldsForLlmContext() {
        JsonObject root = new JsonObject();

        AgentContextBuilder.appendLastActionContext(
            root,
            new RuntimeTaskResult("task-1", "BUILD_STRUCTURE", true, "석탄 5개 채굴 완료", "structure_verified", 320L)
        );

        assertEquals("석탄 5개 채굴 완료", root.get("last_action_result").getAsString());
        assertEquals("building", root.get("last_action_family").getAsString());
        assertEquals("build structure", root.get("last_action_label").getAsString());
        assertTrue(root.get("last_action_success").getAsBoolean());
    }

    @Test
    void prefersTerminalTaskResultSummaryWhenRuntimeResultMissing() {
        JsonObject root = new JsonObject();
        CompanionTask task = new CompanionTask(
            "task-2",
            "BUILD_STRUCTURE",
            "building_placing",
            "test",
            new JsonObject(),
            TaskStatus.COMPLETED,
            400L,
            440L,
            "recent build done",
            "recent build done",
            "창문 4칸과 문 1개 설치 완료"
        );

        AgentContextBuilder.appendLastActionContext(root, null, task);

        assertEquals("창문 4칸과 문 1개 설치 완료", root.get("last_action_result").getAsString());
        assertEquals("building", root.get("last_action_family").getAsString());
        assertTrue(root.get("last_action_success").getAsBoolean());
    }

    @Test
    void resolvesLastResultFromTerminalTaskSummaryBeforeExplicitFallback() {
        CompanionTask task = new CompanionTask(
            "task-3",
            "BUILD_STRUCTURE",
            "building_placing",
            "test",
            new JsonObject(),
            TaskStatus.FAILED,
            500L,
            560L,
            "blocked build",
            "blocked build",
            "build:aborted:3/10"
        );

        String lastResult = AgentContextBuilder.resolveLastResult(
            "old-session-result",
            new RuntimeTaskResult("task-3", "BUILD_STRUCTURE", false, "human detail", "build_failed", 560L),
            task
        );

        assertEquals("build:aborted:3/10", lastResult);
    }
}
