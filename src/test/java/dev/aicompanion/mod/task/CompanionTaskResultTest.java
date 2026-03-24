package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

final class CompanionTaskResultTest {
    @Test
    void storesResultSummaryWhenTaskCompletes() {
        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "goal", "test", new JsonObject(), 10L, "");

        task.markCompleted(20L, "벽 5블록 설치 완료");

        assertEquals("벽 5블록 설치 완료", task.resultSummary());
    }

    @Test
    void normalizesNullResultSummaryToEmptyString() {
        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "goal", "test", new JsonObject(), 10L, "");

        task.setResultSummary(null);

        assertEquals("", task.resultSummary());
    }

    @Test
    void preservesPresetResultSummaryWhenTaskCompletes() {
        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "goal", "test", new JsonObject(), 10L, "");
        task.setResultSummary("build:complete:5");

        task.markCompleted(20L, "벽 5블록 설치 완료");

        assertEquals("벽 5블록 설치 완료", task.result());
        assertEquals("build:complete:5", task.resultSummary());
    }
}
