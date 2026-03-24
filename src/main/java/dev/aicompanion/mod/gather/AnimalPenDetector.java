package dev.aicompanion.mod.gather;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.util.math.BlockPos;

final class AnimalPenDetector {
    static final double PEN_SCAN_RADIUS = 48.0D;
    static final int MIN_PEN_AREA = 16;
    static final int MAX_PEN_AREA = 256;
    static final int FLOOD_FILL_LIMIT = 512;

    record PenStatus(BlockPos pos, boolean intact, int size) {}

    PenStatus detect(BlockPos pos, int enclosedBlocks, int perimeter, int size) {
        boolean intact = !AnimalTaskController.hasFenceGap(enclosedBlocks, perimeter);
        return new PenStatus(pos == null ? BlockPos.ORIGIN : pos, intact, Math.max(0, size));
    }

    boolean detectPen(boolean hasFencePerimeter, int enclosedArea, int animalCount) {
        return hasFencePerimeter && Math.max(0, enclosedArea) >= 9 && Math.max(0, animalCount) > 0;
    }

    String getPenSize(int width, int depth) {
        int area = Math.max(1, width) * Math.max(1, depth);
        if (area >= 64) {
            return "large";
        }
        if (area >= 25) {
            return "medium";
        }
        return "small";
    }

    boolean isOvercrowded(int animalCount, int area) {
        return Math.max(0, animalCount) * 4 > Math.max(1, area);
    }

    int estimateArea(Set<BlockPos> boundary, BlockPos gate) {
        if (boundary == null || boundary.isEmpty()) {
            return 0;
        }
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(gate == null ? boundary.iterator().next() : gate);
        while (!queue.isEmpty() && visited.size() < FLOOD_FILL_LIMIT) {
            BlockPos current = queue.removeFirst();
            if (!visited.add(current) || boundary.contains(current)) {
                continue;
            }
            queue.add(current.north());
            queue.add(current.south());
            queue.add(current.east());
            queue.add(current.west());
        }
        int area = Math.max(0, visited.size() - boundary.size());
        return Math.max(0, Math.min(MAX_PEN_AREA, area));
    }

    String emitCode(PenStatus status) {
        PenStatus normalized = status == null ? new PenStatus(BlockPos.ORIGIN, false, 0) : status;
        return "animal:pen:pos="
            + normalized.pos().getX() + "," + normalized.pos().getY() + "," + normalized.pos().getZ()
            + ":intact=" + normalized.intact()
            + ":size=" + normalized.size();
    }

    String emitCode(int pens, int animals) {
        return "animal:pen:count=" + Math.max(0, pens) + ":animals=" + Math.max(0, animals);
    }
}
