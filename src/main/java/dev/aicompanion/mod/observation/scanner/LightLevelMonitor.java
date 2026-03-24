package dev.aicompanion.mod.observation.scanner;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;

public final class LightLevelMonitor {
    public static final int DARK_SPOT_THRESHOLD = 7;

    public LightReport monitorArea(ServerWorld world, BlockPos center, int radius) {
        if (world == null || center == null) {
            return new LightReport(List.of(), 0);
        }
        int safeRadius = Math.max(1, radius);
        List<BlockPos> darkSpots = new ArrayList<>();
        int totalLight = 0;
        int samples = 0;
        for (int x = -safeRadius; x <= safeRadius; x++) {
            for (int z = -safeRadius; z <= safeRadius; z++) {
                BlockPos pos = center.add(x, 0, z);
                int light = world.getLightLevel(LightType.BLOCK, pos);
                totalLight += light;
                samples++;
                if (light < DARK_SPOT_THRESHOLD) {
                    darkSpots.add(pos.toImmutable());
                }
            }
        }
        int average = samples <= 0 ? 0 : totalLight / samples;
        return new LightReport(List.copyOf(darkSpots), average);
    }

    static LightReport monitorLevels(List<Integer> lightLevels) {
        if (lightLevels == null || lightLevels.isEmpty()) {
            return new LightReport(List.of(), 0);
        }
        List<BlockPos> darkSpots = new ArrayList<>();
        int total = 0;
        for (int i = 0; i < lightLevels.size(); i++) {
            int light = Math.max(0, lightLevels.get(i));
            total += light;
            if (light < DARK_SPOT_THRESHOLD) {
                darkSpots.add(new BlockPos(i, 64, 0));
            }
        }
        return new LightReport(List.copyOf(darkSpots), total / lightLevels.size());
    }

    public record LightReport(List<BlockPos> darkSpots, int averageLightLevel) {
        public LightReport {
            darkSpots = darkSpots == null ? List.of() : List.copyOf(darkSpots);
            averageLightLevel = Math.max(0, averageLightLevel);
        }
    }
}
