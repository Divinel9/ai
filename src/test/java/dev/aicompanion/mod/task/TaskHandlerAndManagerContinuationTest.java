package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.aggregate.TaskResultAggregator;
import dev.aicompanion.mod.task.analysis.TaskExecutionAnalyzer;
import dev.aicompanion.mod.task.handler.BuildTaskHandler;
import dev.aicompanion.mod.task.handler.CombatTaskHandler;
import dev.aicompanion.mod.task.handler.ExploreTaskHandler;
import dev.aicompanion.mod.task.handler.TaskHandler;
import dev.aicompanion.mod.task.handler.TaskHandlerRegistry;
import dev.aicompanion.mod.task.priority.PriorityRuleEngine;
import dev.aicompanion.mod.task.scheduler.TaskRepeatScheduler;
import dev.aicompanion.mod.task.tag.TaskTagManager;
import dev.aicompanion.mod.task.version.TaskVersionTracker;
import dev.aicompanion.mod.task.visualization.TaskQueueSnapshot;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

final class TaskHandlerAndManagerContinuationTest {
    @Test
    void handlerRegistryAggregateVersionTagRepeatAndPriorityWork() {
        CompanionTask buildTask = new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 10L, "");

        TaskHandlerRegistry registry = new TaskHandlerRegistry();
        assertTrue(registry.getHandler(buildTask).isPresent());
        assertEquals(List.of("blocks"), registry.getHandler(buildTask).orElseThrow().getRequiredResources(buildTask));
        TaskHandler flaky = new TaskHandler() {
            @Override
            public boolean canHandle(CompanionTask task) {
                return task != null && "FLAKY_ACTION".equals(task.actionId());
            }

            @Override
            public void execute(CompanionTask task, dev.aicompanion.mod.entity.CompanionEntity companion) {
            }

            @Override
            public float estimateTime(CompanionTask task) {
                return 0.0F;
            }

            @Override
            public List<String> getRequiredResources(CompanionTask task) {
                return List.of();
            }

            @Override
            public String getHandlerName() {
                return "FlakyTaskHandler";
            }
        };
        registry.register(flaky);
        for (int index = 0; index < 5; index++) {
            registry.recordFailure(flaky, 100L + index);
        }
        assertFalse(registry.isHandlerAvailable(flaky, 200L));
        assertTrue(registry.getHandler(new CompanionTask("FLAKY_ACTION", "", "test", null, 0L, ""), 200L).isEmpty());
        assertTrue(registry.getHandler(new CompanionTask("FLAKY_ACTION", "", "test", null, 0L, ""), 1401L).isPresent());

        TaskResultAggregator aggregator = new TaskResultAggregator();
        assertEquals(2, aggregator.aggregate(List.of(
            new dev.aicompanion.mod.task.evaluation.TaskScore("a", 80, "A", true),
            new dev.aicompanion.mod.task.evaluation.TaskScore("b", 40, "C", false)
        )).total());

        TaskVersionTracker versions = new TaskVersionTracker();
        versions.putVersion("build", 2);
        assertTrue(versions.isCompatible("build", 2));

        TaskTagManager tags = new TaskTagManager();
        tags.addTag("urgent", buildTask);
        assertEquals(1, tags.getByTag("urgent").size());

        TaskRepeatScheduler repeat = new TaskRepeatScheduler();
        repeat.scheduleRepeat(buildTask, 20);
        assertTrue(repeat.poll(30L).isPresent());

        PriorityRuleEngine rules = new PriorityRuleEngine();
        assertEquals(TaskPriority.CRITICAL, rules.resolve(true, true, false));
    }

    @Test
    void analyzerAndQueueSnapshotStayStructured() {
        TaskExecutionAnalyzer analyzer = new TaskExecutionAnalyzer();
        assertEquals("task:analysis:bottleneck=blocked", analyzer.analyzeBottleneck(List.of(
            new TaskExecutionLog.LogEntry("build", "blocked", "blocked", 10L)
        )));

        TaskQueueSnapshot snapshot = TaskQueueSnapshot.snapshot(List.of(
            new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 0L, ""),
            new CompanionTask("OBSERVE_WORLD", "observe", "test", new JsonObject(), 0L, "")
        ));
        assertEquals(2, snapshot.queueSize());
    }

    @Test
    void managerQueuesAndVersionSnapshotsStaySeparatedPerPlayer() {
        TaskSystemManager manager = new TaskSystemManager();
        UUID firstPlayer = UUID.randomUUID();
        UUID secondPlayer = UUID.randomUUID();

        CompanionTask firstTask = new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 10L, "");
        CompanionTask secondTask = new CompanionTask("OBSERVE_WORLD", "observe", "test", new JsonObject(), 20L, "");
        manager.registerPlayerTask(firstPlayer, firstTask);
        manager.registerPlayerTask(secondPlayer, secondTask);

        assertEquals(1, manager.queueSizesByPlayer().get(firstPlayer));
        assertEquals(1, manager.queueSizesByPlayer().get(secondPlayer));

        manager.handleOwnerTransition(firstPlayer, secondPlayer, 40L);
        assertTrue(manager.queueForPlayer(firstPlayer).snapshot().isEmpty());
        assertEquals(TaskStatus.CANCELLED, manager.queueForPlayer(firstPlayer).lastTerminalTask().orElseThrow().status());

        TaskVersionTracker versions = new TaskVersionTracker();
        versions.putVersion("build", 2);
        versions.putVersion("observe", 3);
        assertFalse(versions.isCorrupted(versions.snapshot()));

        TaskVersionTracker restored = new TaskVersionTracker();
        restored.restore(versions.snapshot());
        assertTrue(restored.isCompatible("build", 2));
        assertTrue(restored.isCorrupted(java.util.Map.of("", 0)));
    }

    @Test
    void riskyHandlersRequireOwnerOrPermission() {
        BuildTaskHandler buildHandler = new BuildTaskHandler();
        CombatTaskHandler combatHandler = new CombatTaskHandler();

        JsonObject buildParams = new JsonObject();
        buildParams.addProperty("size", 3);
        buildParams.addProperty("location", "base");
        buildParams.addProperty("requester_permission", 0);
        buildParams.addProperty("requester_is_owner", false);
        CompanionTask buildTask = new CompanionTask("BUILD_STRUCTURE", "build", "test", buildParams, 10L, "");
        buildHandler.execute(buildTask, null);
        assertEquals(TaskStatus.BLOCKED, buildTask.status());
        assertTrue(buildTask.reason().contains("owner_required"));

        JsonObject invalidCoordinateParams = new JsonObject();
        invalidCoordinateParams.addProperty("size", 3);
        invalidCoordinateParams.addProperty("location", "base");
        invalidCoordinateParams.addProperty("target_x", 30000001.0D);
        invalidCoordinateParams.addProperty("requester_permission", 3);
        invalidCoordinateParams.addProperty("requester_is_owner", true);
        CompanionTask invalidCoordinateTask = new CompanionTask("BUILD_STRUCTURE", "build", "test", invalidCoordinateParams, 10L, "");
        buildHandler.execute(invalidCoordinateTask, null);
        assertEquals(TaskStatus.BLOCKED, invalidCoordinateTask.status());
        assertTrue(invalidCoordinateTask.reason().contains("invalid_coordinate"));

        JsonObject combatParams = new JsonObject();
        combatParams.addProperty("target", "zombie");
        combatParams.addProperty("weapon", true);
        combatParams.addProperty("requester_permission", 0);
        combatParams.addProperty("requester_is_owner", true);
        CompanionTask combatTask = new CompanionTask("COMBAT_DEFEND", "combat", "test", combatParams, 10L, "");
        combatHandler.execute(combatTask, null);
        assertEquals(TaskStatus.BLOCKED, combatTask.status());
        assertTrue(combatTask.reason().contains("permission_denied"));
        assertTrue(combatHandler.isOwnerWithinRange(32.0D));
        assertFalse(combatHandler.isOwnerWithinRange(80.0D));
        assertTrue(combatHandler.shouldTeleportToOwner(64.0D));

        JsonObject griefParams = new JsonObject();
        griefParams.addProperty("size", 2);
        griefParams.addProperty("location", "base");
        griefParams.addProperty("blocks", true);
        griefParams.addProperty("modify_mode", "destroy");
        griefParams.addProperty("distance_from_protected_core", 8);
        griefParams.addProperty("pending_break_count", 12);
        griefParams.addProperty("requester_permission", 3);
        griefParams.addProperty("requester_is_owner", true);
        griefParams.addProperty("structure_owned_by_requester", false);
        CompanionTask griefTask = new CompanionTask("BUILD_STRUCTURE", "build", "test", griefParams, 10L, "");
        buildHandler.execute(griefTask, null);
        assertEquals(TaskStatus.BLOCKED, griefTask.status());
        assertTrue(griefTask.reason().contains("protected_area"));

        JsonObject pvpParams = new JsonObject();
        pvpParams.addProperty("target", "rival");
        pvpParams.addProperty("target_type", "player");
        pvpParams.addProperty("weapon", true);
        pvpParams.addProperty("pvp_enabled", false);
        pvpParams.addProperty("friendly_fire", true);
        pvpParams.addProperty("requester_permission", 1);
        pvpParams.addProperty("requester_is_owner", true);
        CompanionTask pvpTask = new CompanionTask("COMBAT_DEFEND", "combat", "test", pvpParams, 10L, "");
        combatHandler.execute(pvpTask, null);
        assertEquals(TaskStatus.BLOCKED, pvpTask.status());
        assertTrue(pvpTask.reason().contains("blocked_player_target"));

        ExploreTaskHandler exploreHandler = new ExploreTaskHandler();
        JsonObject exploreParams = new JsonObject();
        exploreParams.addProperty("direction", "north");
        exploreParams.addProperty("owner_dimension", "the_nether");
        exploreParams.addProperty("companion_dimension", "overworld");
        exploreParams.addProperty("portal_found", true);
        exploreParams.addProperty("portal_distance", 4);
        exploreParams.addProperty("transition_wait_ticks", 20);
        exploreParams.addProperty("requester_permission", 0);
        exploreParams.addProperty("requester_is_owner", true);
        CompanionTask exploreTask = new CompanionTask("EXPLORE_AREA", "explore", "test", exploreParams, 10L, "");
        exploreHandler.execute(exploreTask, null);
        assertEquals(TaskStatus.COMPLETED, exploreTask.status());
        assertTrue(exploreTask.reason().contains("transition_dimension"));

        JsonObject transferRequestParams = new JsonObject();
        transferRequestParams.addProperty("transfer_action", "request");
        transferRequestParams.addProperty("from_owner", "alex");
        transferRequestParams.addProperty("to_owner", "sam");
        transferRequestParams.addProperty("current_tick", 10);
        CompanionTask transferRequest = new CompanionTask(
            "transfer-1",
            "OWNER_TRANSFER",
            "transfer",
            "test",
            transferRequestParams,
            TaskStatus.PENDING,
            10L,
            10L,
            "",
            "",
            ""
        );
        buildHandler.execute(transferRequest, null);
        assertEquals(TaskStatus.BLOCKED, transferRequest.status());
        assertTrue(transferRequest.reason().contains("transfer_pending"));

        JsonObject transferApproveParams = new JsonObject();
        transferApproveParams.addProperty("transfer_action", "approve");
        transferApproveParams.addProperty("owner_consent", true);
        transferApproveParams.addProperty("recipient_consent", true);
        transferApproveParams.addProperty("current_tick", 20);
        CompanionTask transferApprove = new CompanionTask(
            "transfer-1",
            "OWNER_TRANSFER",
            "transfer",
            "test",
            transferApproveParams,
            TaskStatus.PENDING,
            20L,
            20L,
            "",
            "",
            ""
        );
        buildHandler.execute(transferApprove, null);
        assertEquals(TaskStatus.COMPLETED, transferApprove.status());
        assertTrue(transferApprove.reason().contains("transfer_complete"));
    }
}
