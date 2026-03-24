package dev.aicompanion.mod.task.multitask;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import net.minecraft.server.world.ServerWorld;

public final class MultitaskSystemIntegrator {
    public static final int INTEGRATOR_TICK_INTERVAL = 20;
    private final ContextSwitchCostCalculator switchCostCalculator = new ContextSwitchCostCalculator();
    private final DeadlockDetector deadlockDetector = new DeadlockDetector();
    private final SharedResourceLockManager lockManager = new SharedResourceLockManager();
    private final TaskEventBus eventBus = new TaskEventBus();
    private long tickCount;

    public void tick(CompanionEntity companion, ServerWorld world, long gameTick) {
        this.tickCount++;
        if (companion == null || gameTick % INTEGRATOR_TICK_INTERVAL != 0L) {
            return;
        }
        List<CompanionTask> tasks = companion.getTaskQueue().snapshot();
        if (tasks.size() >= 2) {
            this.switchCostCalculator.calculateSwitchCost(tasks.get(0), tasks.get(1));
        }
        this.deadlockDetector.detectDeadlock(java.util.Map.of());
        if (!tasks.isEmpty()) {
            this.lockManager.tryLock("integrator", tasks.get(0).id());
            this.eventBus.subscribe("integrator", tasks.get(0).id());
        }
    }

    public long tickCount() {
        return this.tickCount;
    }
}
