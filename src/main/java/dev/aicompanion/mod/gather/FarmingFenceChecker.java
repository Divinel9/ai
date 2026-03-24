package dev.aicompanion.mod.gather;

import java.util.Set;
import net.minecraft.util.math.BlockPos;

final class FarmingFenceChecker {
    static final int FENCE_CHECK_MARGIN = 1;
    static final int FENCE_GAP_THRESHOLD = 2;

    int countMissingSides(FarmingTaskController.FieldBounds field, Set<BlockPos> fences) {
        if (field == null || field.area() <= 0) {
            return 0;
        }
        int missing = 0;
        if (!hasFenceAlongX(field.min().getZ() - 1, field.min().getX(), field.max().getX(), field.min().getY(), fences)) {
            missing++;
        }
        if (!hasFenceAlongX(field.max().getZ() + 1, field.min().getX(), field.max().getX(), field.min().getY(), fences)) {
            missing++;
        }
        if (!hasFenceAlongZ(field.min().getX() - 1, field.min().getZ(), field.max().getZ(), field.min().getY(), fences)) {
            missing++;
        }
        if (!hasFenceAlongZ(field.max().getX() + 1, field.min().getZ(), field.max().getZ(), field.min().getY(), fences)) {
            missing++;
        }
        return missing;
    }

    Set<BlockPos> validateFenceIntegrity(BlockPos fieldMin, BlockPos fieldMax, net.minecraft.server.world.ServerWorld world) {
        if (fieldMin == null || fieldMax == null || world == null) {
            return Set.of();
        }
        java.util.Set<BlockPos> missing = new java.util.LinkedHashSet<>();
        int minX = Math.min(fieldMin.getX(), fieldMax.getX()) - FENCE_CHECK_MARGIN;
        int maxX = Math.max(fieldMin.getX(), fieldMax.getX()) + FENCE_CHECK_MARGIN;
        int minZ = Math.min(fieldMin.getZ(), fieldMax.getZ()) - FENCE_CHECK_MARGIN;
        int maxZ = Math.max(fieldMin.getZ(), fieldMax.getZ()) + FENCE_CHECK_MARGIN;
        int y = fieldMin.getY();
        for (int x = minX; x <= maxX; x++) {
            collectMissingFence(world, new BlockPos(x, y, minZ), missing);
            collectMissingFence(world, new BlockPos(x, y, maxZ), missing);
        }
        for (int z = minZ; z <= maxZ; z++) {
            collectMissingFence(world, new BlockPos(minX, y, z), missing);
            collectMissingFence(world, new BlockPos(maxX, y, z), missing);
        }
        return Set.copyOf(missing);
    }

    String emitCode(int missingSides) {
        return "farm:fence:missing_sides=" + Math.max(0, missingSides);
    }

    java.util.List<BlockPos> findBrokenSegments(java.util.Set<BlockPos> missingFenceBlocks) {
        if (missingFenceBlocks == null || missingFenceBlocks.isEmpty()) {
            return java.util.List.of();
        }
        java.util.List<BlockPos> ordered = missingFenceBlocks.stream()
            .map(BlockPos::toImmutable)
            .sorted(java.util.Comparator.comparingInt(BlockPos::getX).thenComparingInt(BlockPos::getZ))
            .toList();
        java.util.List<BlockPos> segments = new java.util.ArrayList<>();
        BlockPos previous = null;
        int streak = 0;
        for (BlockPos pos : ordered) {
            if (previous != null && (Math.abs(pos.getX() - previous.getX()) + Math.abs(pos.getZ() - previous.getZ())) <= 1) {
                streak++;
            } else {
                streak = 1;
            }
            if (streak >= FENCE_GAP_THRESHOLD) {
                segments.add(pos);
            }
            previous = pos;
        }
        return java.util.List.copyOf(segments);
    }

    private void collectMissingFence(net.minecraft.server.world.ServerWorld world, BlockPos pos, java.util.Set<BlockPos> missing) {
        BlockPos cursor = pos.toImmutable();
        String key = world.getBlockState(cursor).getBlock().getTranslationKey();
        if (!key.contains("fence") && !key.contains("wall") && !key.contains("gate")) {
            missing.add(cursor);
        }
    }

    private boolean hasFenceAlongX(int z, int minX, int maxX, int y, Set<BlockPos> fences) {
        for (int x = minX; x <= maxX; x++) {
            if (fences.contains(new BlockPos(x, y, z))) {
                return true;
            }
        }
        return false;
    }

    private boolean hasFenceAlongZ(int x, int minZ, int maxZ, int y, Set<BlockPos> fences) {
        for (int z = minZ; z <= maxZ; z++) {
            if (fences.contains(new BlockPos(x, y, z))) {
                return true;
            }
        }
        return false;
    }
}
