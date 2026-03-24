package dev.aicompanion.mod.task.verification;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

public record EnvironmentSnapshot(
    BlockPos position,
    Map<String, Integer> inventory,
    double health,
    double hunger,
    long gameTime,
    boolean isRaining,
    List<String> nearbyEntities,
    List<String> nearbyBlocks
) {
    public EnvironmentSnapshot {
        position = position == null ? BlockPos.ORIGIN : position.toImmutable();
        inventory = inventory == null ? Map.of() : Map.copyOf(new LinkedHashMap<>(inventory));
        health = Math.max(0.0D, health);
        hunger = Math.max(0.0D, hunger);
        gameTime = Math.max(0L, gameTime);
        nearbyEntities = nearbyEntities == null ? List.of() : List.copyOf(nearbyEntities);
        nearbyBlocks = nearbyBlocks == null ? List.of() : List.copyOf(nearbyBlocks);
    }
}
