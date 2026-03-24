package dev.aicompanion.mod.observation.scanner;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class RedstoneActivityMonitor {
    public static final int REDSTONE_MONITOR_RADIUS = 16;

    private final Map<BlockPos, Integer> previousSignals = new LinkedHashMap<>();

    public List<RedstoneSignal> monitorActivity(ServerWorld world, BlockPos center, int radius) {
        if (world == null || center == null) {
            return List.of();
        }
        int safeRadius = Math.max(1, radius);
        List<RedstoneSignal> changes = new ArrayList<>();
        Map<BlockPos, Integer> currentSignals = new LinkedHashMap<>();
        for (int dx = -safeRadius; dx <= safeRadius; dx++) {
            for (int dy = -safeRadius; dy <= safeRadius; dy++) {
                for (int dz = -safeRadius; dz <= safeRadius; dz++) {
                    BlockPos pos = center.add(dx, dy, dz);
                    BlockState state = world.getBlockState(pos);
                    if (!isRedstoneBlock(state)) {
                        continue;
                    }
                    int currentPower = state.getWeakRedstonePower(world, pos, net.minecraft.util.math.Direction.UP);
                    currentSignals.put(pos.toImmutable(), currentPower);
                    detectSignalChange(this.previousSignals.getOrDefault(pos, 0), currentPower, pos).ifPresent(changes::add);
                }
            }
        }
        this.previousSignals.clear();
        this.previousSignals.putAll(currentSignals);
        return List.copyOf(changes);
    }

    static java.util.Optional<RedstoneSignal> detectSignalChange(int previousPower, int currentPower, BlockPos pos) {
        if (pos == null || previousPower == currentPower) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.of(new RedstoneSignal(pos, previousPower, currentPower, currentPower > previousPower, classifyEvent(previousPower, currentPower)));
    }

    private static boolean isRedstoneBlock(BlockState state) {
        if (state == null) {
            return false;
        }
        return state.isOf(Blocks.REDSTONE_WIRE)
            || state.isOf(Blocks.REDSTONE_TORCH)
            || state.isOf(Blocks.REDSTONE_WALL_TORCH)
            || state.isOf(Blocks.REPEATER)
            || state.isOf(Blocks.COMPARATOR)
            || state.isOf(Blocks.LEVER)
            || state.isOf(Blocks.OBSERVER);
    }

    private static String classifyEvent(int previousPower, int currentPower) {
        if (currentPower == 0) {
            return "deactivated";
        }
        if (previousPower == 0) {
            return "activated";
        }
        return currentPower > previousPower ? "strengthened" : "weakened";
    }

    public record RedstoneSignal(BlockPos pos, int previousPower, int currentPower, boolean activated, String eventType) {
        public RedstoneSignal {
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
            previousPower = Math.max(0, previousPower);
            currentPower = Math.max(0, currentPower);
            eventType = eventType == null || eventType.isBlank() ? "stable" : eventType;
        }
    }
}
