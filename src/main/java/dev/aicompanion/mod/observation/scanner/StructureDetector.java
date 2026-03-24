package dev.aicompanion.mod.observation.scanner;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class StructureDetector {
    public static final int STRUCTURE_DETECT_RADIUS = 96;
    private static final int RUN_INTERVAL = 20;
    private static final int CACHE_VALID_TICKS = 20;
    private long lastDetectionTick = Long.MIN_VALUE;
    private List<DetectedStructure> cachedStructures = List.of();

    public List<DetectedStructure> detectStructures(ServerWorld world, BlockPos center, int radius) {
        long tick = world == null ? 0L : world.getTime();
        if (!shouldRun(tick) && tick - this.lastDetectionTick <= CACHE_VALID_TICKS) {
            return this.cachedStructures;
        }
        if (world == null || center == null) {
            return List.of();
        }
        int safeRadius = Math.max(1, radius);
        List<DetectedStructure> structures = new ArrayList<>();
        for (int x = -safeRadius; x <= safeRadius; x += 8) {
            for (int z = -safeRadius; z <= safeRadius; z += 8) {
                BlockPos pos = center.add(x, 0, z);
                String type = classify(world.getBlockState(pos));
                if (!"unknown".equals(type)) {
                    structures.add(new DetectedStructure(type, pos));
                }
            }
        }
        this.lastDetectionTick = tick;
        this.cachedStructures = List.copyOf(structures);
        return this.cachedStructures;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick, RUN_INTERVAL) == 0L;
    }

    static DetectedStructure detect(String type, BlockPos pos) {
        return new DetectedStructure(type, pos);
    }

    public String summarize(List<DetectedStructure> structures) {
        if (structures == null || structures.isEmpty()) {
            return "observation:structure_summary:count=0:priority=none";
        }
        return "observation:structure_summary:count=" + structures.size()
            + ":priority=" + highestPriority(structures);
    }

    public String highestPriority(List<DetectedStructure> structures) {
        if (structures == null || structures.isEmpty()) {
            return "none";
        }
        if (structures.stream().anyMatch(structure -> "fortress".equals(structure.type()))) {
            return "fortress";
        }
        if (structures.stream().anyMatch(structure -> "temple".equals(structure.type()))) {
            return "temple";
        }
        if (structures.stream().anyMatch(structure -> "village".equals(structure.type()))) {
            return "village";
        }
        return structures.get(0).type();
    }

    private static String classify(BlockState state) {
        if (state == null) {
            return "unknown";
        }
        if (state.isOf(Blocks.BELL) || state.isOf(Blocks.COBBLESTONE)) {
            return "village";
        }
        if (state.isOf(Blocks.CHISELED_SANDSTONE) || state.isOf(Blocks.CUT_SANDSTONE)) {
            return "temple";
        }
        if (state.isOf(Blocks.NETHER_BRICKS)) {
            return "fortress";
        }
        return "unknown";
    }

    public record DetectedStructure(String type, BlockPos pos) {
        public DetectedStructure {
            type = type == null || type.isBlank() ? "unknown" : type.toLowerCase(Locale.ROOT);
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
        }

        public String emitCode() {
            return "observation:structure:type=" + this.type
                + ":pos=" + this.pos.getX() + "," + this.pos.getY() + "," + this.pos.getZ();
        }
    }
}
