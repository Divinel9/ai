package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.behavior.RuntimeTaskResult;
import dev.aicompanion.mod.task.CompanionTask;
import org.junit.jupiter.api.Test;

final class DynamicResponseGenerationAdapterTest {
    @Test
    void diagnosticsSummaryIncludesFullVoiceLatencyBreakdown() {
        String summary = DynamicResponseGenerationAdapter.formatDiagnosticsSummary(
            "openai",
            "none",
            "COMBAT target=slime rationale=test plan=[1:COMBAT_SUPPORT]",
            "running",
            2,
            "combat_support",
            "combat_support:completed:tick=480:detail=cleared slime",
            12L,
            840L,
            910L,
            70L,
            2L,
            4L,
            420L,
            435L,
            180L,
            1180L,
            3L,
            2.5D
        );

        assertTrue(summary.contains("interpreter=openai"));
        assertTrue(summary.contains("runtime=combat_support:completed:tick=480:detail=cleared slime"));
        assertTrue(summary.contains("route_ms=435"));
        assertTrue(summary.contains("inflight_rejects=2"));
        assertTrue(summary.contains("voice_total_ms=1180"));
        assertTrue(summary.contains("dup_transcripts=3"));
        assertTrue(summary.contains("danger=2.5"));
    }

    @Test
    void formatsVerifiedRuntimeResultFromStructuredOutcome() {
        String success = DynamicResponseGenerationAdapter.formatVerifiedRuntimeResult(
            new RuntimeTaskResult("task", "BUILD_STRUCTURE", true, "Finished structure build near 5, 64, 5", "completed", 480L)
        );
        String failure = DynamicResponseGenerationAdapter.formatVerifiedRuntimeResult(
            new RuntimeTaskResult("task", "OPEN_VILLAGER_TRADE", false, "no nearby merchant", "failed", 512L)
        );

        assertTrue(success.contains("build structure"));
        assertTrue(success.contains("completed"));
        assertTrue(success.contains("480"));
        assertTrue(success.contains("Finished structure build near 5, 64, 5"));
        assertTrue(failure.contains("check villager trades"));
        assertTrue(failure.contains("failed"));
        assertTrue(failure.contains("512"));
        assertTrue(failure.contains("no nearby merchant"));
    }

    @Test
    void formatsDiagnosticsRuntimeResultCompactly() {
        String formatted = DynamicResponseGenerationAdapter.formatDiagnosticsRuntimeResult(
            new RuntimeTaskResult("task", "COMBAT_SUPPORT", false, "line one,\nline two", "target_unreachable", 320L)
        );

        assertTrue(formatted.contains("combat_support:target_unreachable"));
        assertTrue(formatted.contains("tick=320"));
        assertTrue(formatted.contains("detail=line one; line two"));
    }

    @Test
    void labelsKeepDistanceFollowTaskDistinctly() {
        DynamicResponseGenerationAdapter adapter = new DynamicResponseGenerationAdapter();
        JsonObject params = new JsonObject();
        params.addProperty("distance_policy", "far");
        params.addProperty("distance_blocks", 6.5D);
        CompanionTask task = new CompanionTask("FOLLOW_PLAYER", "follow with spacing", "test", params, 0L, "");

        assertTrue(invokeDescribeTask(adapter, task).contains("거리를 두고 따라가기"));
    }

    @Test
    void labelsGuardAreaTaskDistinctly() {
        DynamicResponseGenerationAdapter adapter = new DynamicResponseGenerationAdapter();
        CompanionTask task = new CompanionTask("GUARD_AREA", "guard nearby", "test", new JsonObject(), 0L, "");

        assertTrue(invokeDescribeTask(adapter, task).contains("경계"));
    }

    @Test
    void labelsPatrolAreaTaskDistinctly() {
        DynamicResponseGenerationAdapter adapter = new DynamicResponseGenerationAdapter();
        CompanionTask task = new CompanionTask("PATROL_AREA", "patrol nearby", "test", new JsonObject(), 0L, "");

        assertTrue(invokeDescribeTask(adapter, task).contains("순찰"));
    }

    @Test
    void labelsLeadWayTaskDistinctly() {
        DynamicResponseGenerationAdapter adapter = new DynamicResponseGenerationAdapter();
        CompanionTask task = new CompanionTask("LEAD_WAY", "lead nearby", "test", new JsonObject(), 0L, "");

        assertTrue(invokeDescribeTask(adapter, task).contains("안내"));
    }

    @Test
    void labelsJukeboxTaskDistinctly() {
        DynamicResponseGenerationAdapter adapter = new DynamicResponseGenerationAdapter();
        CompanionTask task = new CompanionTask("PLAY_JUKEBOX", "play jukebox", "test", new JsonObject(), 0L, "");

        assertTrue(invokeDescribeTask(adapter, task).contains("주크박스"));
    }

    private String invokeDescribeTask(DynamicResponseGenerationAdapter adapter, CompanionTask task) {
        try {
            var method = DynamicResponseGenerationAdapter.class.getDeclaredMethod("describeTask", CompanionTask.class);
            method.setAccessible(true);
            return (String) method.invoke(adapter, task);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }
}
