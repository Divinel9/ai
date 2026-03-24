package dev.aicompanion.mod.task.learning;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.world.ServerWorld;

public final class LearningSystemIntegrator {
    public static final int INTEGRATOR_TICK_INTERVAL = 20;
    public static final int SUBSYSTEM_COUNT = 12;
    public static final int SYNC_INTERVAL = 100;
    private static final boolean LEARNING_ERROR_ISOLATE = true;
    private static final boolean SKIP_LEARNING_ON_ERROR = true;
    private static final boolean ERROR_LOG_DETAIL = true;
    private final LearningSystemManager manager;
    private final LearningEventHistory eventHistory;
    private final WeeklyLearningReport weeklyLearningReport = new WeeklyLearningReport();
    private final DailyLearningSummaryV2 dailyLearningSummary = new DailyLearningSummaryV2();
    private long lastTick = -1L;
    private int tickCount;
    private String lastStatusCode = "learning:integrator:idle";

    public LearningSystemIntegrator() {
        this(new LearningSystemManager(), new LearningEventHistory());
    }

    public LearningSystemIntegrator(LearningSystemManager manager, LearningEventHistory eventHistory) {
        this.manager = manager == null ? new LearningSystemManager() : manager;
        this.eventHistory = eventHistory == null ? new LearningEventHistory() : eventHistory;
    }

    public void tick(CompanionEntity companion, ServerWorld world, long gameTick) {
        long safeGameTick = Math.max(0L, gameTick);
        if (safeGameTick - this.lastTick < INTEGRATOR_TICK_INTERVAL && this.lastTick >= 0L) {
            return;
        }
        this.lastTick = safeGameTick;
        this.tickCount++;
        try {
            this.manager.tick(companion);
            String engineStatus = this.manager.engine().tick(safeGameTick);
            String worldKey = world == null ? "unknown" : world.getRegistryKey().getValue().toString().replace(':', '_');
            this.lastStatusCode = "learning:integrator:tick=" + safeGameTick + ":count=" + this.tickCount + ":world=" + worldKey + ":engine=" + engineStatus;
            if (safeGameTick % SYNC_INTERVAL == 0L) {
                this.lastStatusCode += ":sync";
                this.eventHistory.recordEvent(new LearningEventHistory.LearningEvent(
                    "integrator",
                    "summary",
                    (float) 1.0D,
                    safeGameTick,
                    this.dailyLearningSummary.generateForEngine(this.manager.engine(), this.tickCount, safeGameTick)
                ));
            }
            this.eventHistory.recordEvent(new LearningEventHistory.LearningEvent(
                "integrator",
                "tick",
                (float) 1.0D,
                safeGameTick,
                this.lastStatusCode
            ));
        } catch (RuntimeException exception) {
            if (!LEARNING_ERROR_ISOLATE) {
                throw exception;
            }
            this.lastStatusCode = ERROR_LOG_DETAIL
                ? "learning:integrator:error=" + exception.getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT)
                : "learning:integrator:error";
        }
    }

    public String integrateTaskResult(String actionId, boolean success, long gameTick) {
        long safeTick = Math.max(0L, gameTick);
        try {
            this.manager.engine().recordTaskResult(actionId, success);
            String status = "learning:integrator:task_result:action=" + (actionId == null ? "unknown" : actionId) + ":success=" + success;
            this.eventHistory.recordEvent(new LearningEventHistory.LearningEvent("integrator", "task_result", (float) 1.0D, safeTick, status));
            this.lastStatusCode = status;
            return status;
        } catch (RuntimeException exception) {
            if (!SKIP_LEARNING_ON_ERROR) {
                throw exception;
            }
            this.lastStatusCode = "learning:integrator:task_result_skipped";
            return this.lastStatusCode;
        }
    }

    public int tickCount() {
        return this.tickCount;
    }

    public String statusCode() {
        return this.lastStatusCode;
    }
}
