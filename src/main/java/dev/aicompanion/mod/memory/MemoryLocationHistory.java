package dev.aicompanion.mod.memory;

import java.util.LinkedHashSet;

public final class MemoryLocationHistory {
    public LocationReport build(MemorySystem memorySystem) {
        if (memorySystem == null) {
            return new LocationReport(0, 0, "memory:location:events=0:unique=0:latest=-");
        }
        LinkedHashSet<String> uniqueLocations = new LinkedHashSet<>();
        String latest = "-";
        int counted = 0;
        for (MemoryEvent event : memorySystem.snapshot()) {
            if (event.position() == null) {
                continue;
            }
            counted++;
            String pos = formatPos(event.position());
            uniqueLocations.add(pos);
            latest = pos;
        }
        String statusCode = "memory:location:events=" + counted
            + ":unique=" + uniqueLocations.size()
            + ":latest=" + latest;
        return new LocationReport(counted, uniqueLocations.size(), statusCode);
    }

    private String formatPos(net.minecraft.util.math.BlockPos pos) {
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    public record LocationReport(int eventCount, int uniqueLocations, String statusCode) {
        public LocationReport {
            eventCount = Math.max(0, eventCount);
            uniqueLocations = Math.max(0, uniqueLocations);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:location:events=0:unique=0:latest=-"
                : statusCode;
        }
    }
}
