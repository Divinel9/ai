package dev.aicompanion.mod.ai;

import net.minecraft.util.math.BlockPos;

public record PlayerStateSnapshot(
    BlockPos blockPos,
    float health,
    int foodLevel,
    boolean sneaking,
    boolean sprinting
) {
}
