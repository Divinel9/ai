package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.ai.PathfindingEngine;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

public final class NavigationTracker {
    private final Map<String, Integer> routeRepeats = new HashMap<>();
    private BlockPos activeStart;
    private BlockPos activeTarget;
    private boolean wasNavigating;

    public void tick(CompanionEntity companion, PathfindingEngine pathfindingEngine) {
        if (companion == null || pathfindingEngine == null) {
            return;
        }
        java.util.Optional<PathfindingEngine.ExecutionState> state = pathfindingEngine.executionState(companion);
        if (state.isPresent()) {
            if (!this.wasNavigating) {
                this.activeStart = companion.getBlockPos().toImmutable();
                this.activeTarget = state.get().request().target().toImmutable();
            }
            this.wasNavigating = true;
            return;
        }
        if (this.wasNavigating && this.activeStart != null && this.activeTarget != null && companion.getMemorySystem() != null) {
            String routeKey = this.activeStart.asLong() + "->" + this.activeTarget.asLong();
            int count = this.routeRepeats.merge(routeKey, 1, Integer::sum);
            if (count >= 3) {
                companion.getMemorySystem().cacheRoute(this.activeStart, this.activeTarget, List.of(this.activeStart, this.activeTarget));
            }
        }
        this.wasNavigating = false;
        this.activeStart = null;
        this.activeTarget = null;
    }
}
