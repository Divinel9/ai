package dev.aicompanion.mod.memory;

import net.minecraft.util.math.BlockPos;

public final class MemoryLandmarkAssociator {
    public LandmarkReport associate(MemorySystem memorySystem, BlockPos anchor) {
        if (memorySystem == null) {
            return new LandmarkReport(0, 0, "memory:landmark:poi=0:events=0:anchor=-");
        }
        int poiCount = anchor == null
            ? memorySystem.snapshotPointsOfInterest().size()
            : (int) memorySystem.snapshotPointsOfInterest().stream()
                .filter(poi -> poi.position() != null && poi.position().isWithinDistance(anchor, 32.0D))
                .count();
        int eventCount = anchor == null ? 0 : memorySystem.queryByArea(anchor, 32).size();
        String statusCode = "memory:landmark:poi=" + poiCount
            + ":events=" + eventCount
            + ":anchor=" + formatPos(anchor);
        return new LandmarkReport(poiCount, eventCount, statusCode);
    }

    private String formatPos(BlockPos pos) {
        if (pos == null) {
            return "-";
        }
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    public record LandmarkReport(int poiCount, int eventCount, String statusCode) {
        public LandmarkReport {
            poiCount = Math.max(0, poiCount);
            eventCount = Math.max(0, eventCount);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:landmark:poi=0:events=0:anchor=-"
                : statusCode;
        }
    }
}
