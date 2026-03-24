package dev.aicompanion.mod.task.auto;

import java.util.List;
import net.minecraft.util.math.BlockPos;

public final class AutoTrapAvoider {
    public static final int TRAP_SAFE_DISTANCE = 5;

    public boolean isNearKnownTrap(BlockPos pos, List<BlockPos> knownTraps, int safeDistance) {
        if (pos == null || knownTraps == null || knownTraps.isEmpty()) {
            return false;
        }
        int effectiveDistance = Math.max(1, safeDistance);
        return knownTraps.stream()
            .filter(trap -> trap != null)
            .anyMatch(trap -> trap.isWithinDistance(pos, effectiveDistance));
    }
}
