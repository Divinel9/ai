package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.cache.TaskResultCache;
import dev.aicompanion.mod.task.callback.TaskCompletionCallback;
import dev.aicompanion.mod.task.cancel.TaskCancelPropagator;
import dev.aicompanion.mod.task.checkpoint.TaskCheckpoint;
import dev.aicompanion.mod.task.event.TaskEventBus;
import dev.aicompanion.mod.task.health.TaskHealthChecker;
import dev.aicompanion.mod.task.lock.TaskLockManager;
import dev.aicompanion.mod.task.metrics.TaskMetrics;
import dev.aicompanion.mod.task.notification.TaskNotifier;
import dev.aicompanion.mod.task.queue.TaskAgingPolicy;
import dev.aicompanion.mod.task.resource.TaskResourceReserver;
import dev.aicompanion.mod.task.timeline.TaskTimeline;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

final class TaskInfrastructureContinuationTest {
    @Test
    void cacheEventBusCheckpointAndAgingWork() {
        TaskResultCache cache = new TaskResultCache();
        cache.put("build@0,64,0", "ok", 10L);
        assertEquals("ok", cache.get("build@0,64,0", 20L).orElseThrow());
        assertTrue(cache.get("build@0,64,0", 3000L).isEmpty());
        for (int index = 0; index < 110; index++) {
            cache.put("task-" + index, "ok", 100L + index);
        }
        assertTrue(cache.size() <= TaskResultCache.MAX_CACHE_SIZE);
        assertTrue(cache.cleanup(13000L) > 0);

        AtomicBoolean fired = new AtomicBoolean(false);
        TaskEventBus bus = new TaskEventBus();
        bus.subscribe("complete", event -> fired.set(true));
        bus.publish("complete", new TaskEventBus.TaskEvent("build", "done", 10L));
        assertTrue(fired.get());

        TaskCheckpoint checkpoint = new TaskCheckpoint();
        assertTrue(checkpoint.shouldCheckpoint(50));
        checkpoint.save("build", 50);
        assertEquals(50, checkpoint.getLastStep("build").orElseThrow());
        assertEquals("task:checkpoint:name=build:step=50", checkpoint.emitCode("build", 50));

        TaskAgingPolicy aging = new TaskAgingPolicy();
        assertEquals(2, aging.promotionsForWait(2000L));
    }

    @Test
    void reservationCancelCallbackMetricsHealthLockAndNotifierWork() {
        TaskResourceReserver reserver = new TaskResourceReserver();
        assertTrue(reserver.reserve("iron", "build"));
        assertFalse(reserver.reserve("iron", "mine"));
        reserver.release("iron", "build");
        assertTrue(reserver.reserve("iron", "mine"));

        TaskCancelPropagator propagator = new TaskCancelPropagator();
        propagator.registerChild("parent", "child-a");
        propagator.registerChild("parent", "child-b");
        assertEquals(List.of("child-a", "child-b"), propagator.propagateCancel("parent"));

        AtomicBoolean ran = new AtomicBoolean(false);
        TaskCompletionCallback callback = new TaskCompletionCallback();
        callback.onComplete("build", () -> ran.set(true));
        assertTrue(callback.run("build"));
        assertTrue(ran.get());
        callback.requestFeedback("build", 100L);
        assertTrue(callback.canPromptFeedback("build", 160L));
        callback.recordFeedback("build", true);
        assertEquals(0.1D, callback.feedbackBias("build"));

        TaskMetrics metrics = new TaskMetrics();
        metrics.recordMetric("build", "distance", 12.5D);
        assertEquals(12.5D, metrics.getMetric("build", "distance"));

        TaskHealthChecker health = new TaskHealthChecker();
        assertTrue(health.check(21, 0.9D, 3000L).contains("status=critical"));
        assertTrue(health.shouldAutoReset(700L, 0));
        assertTrue(health.recoveryAction(0L, 60).contains("loop_detected"));
        for (int index = 0; index < 5; index++) {
            health.recordTaskFailure("mine", 100L + index * 10L);
        }
        assertTrue(health.shouldBlockRepeatedTask("mine", 200L));
        assertTrue(health.isOscillatingLoop(List.of("0,64,0", "1,64,0", "0,64,0", "1,64,0")));
        assertTrue(health.shouldRunDiagnostics(6000L));
        assertTrue(health.diagnosticReport(java.util.Map.of("observation", true, "task", true, "learning", false, "dialogue", true)).contains("status=degraded"));

        TaskNotifier notifier = new TaskNotifier();
        assertTrue(notifier.shouldNotify(true, true));
        assertEquals("task:notify:name=build:event=failed", notifier.emit("build", "failed"));

        TaskLockManager locks = new TaskLockManager();
        assertTrue(locks.acquireLock("farm", "task-a"));
        assertFalse(locks.acquireLock("farm", "task-b"));

        UUID ownerA = UUID.randomUUID();
        UUID ownerB = UUID.randomUUID();
        assertTrue(locks.acquireWorldLock("chest@0,64,0", ownerA, 10L));
        assertFalse(locks.acquireWorldLock("chest@0,64,0", ownerB, 15L));
        assertTrue(locks.ownsWorldLock("chest@0,64,0", ownerA));
        assertTrue(locks.acquireWorldLock("chest@0,64,0", ownerB, 120L));
        assertTrue(locks.ownsWorldLock("chest@0,64,0", ownerB));
        assertTrue(locks.claimEntity("villager@1", ownerA, 2.0D, 10L));
        assertFalse(locks.claimEntity("villager@1", ownerB, 8.0D, 20L));
        assertTrue(locks.shouldYieldEntity("villager@1", ownerB, 1.8D, 30L));
        assertEquals(ownerA, locks.entityOwner("villager@1", 30L));
    }

    @Test
    void timelineTracksRecentWindow() {
        TaskTimeline timeline = new TaskTimeline();
        timeline.record("build", "start", 10L);
        timeline.record("build", "done", 50L);
        timeline.record("mine", "start", 100L);
        assertEquals(2, timeline.getTimeline(60).size());
    }
}
