package dev.aicompanion.mod.memory;

import net.minecraft.util.math.BlockPos;

public final class MemoryDangerMap {
    public DangerReport build(MemorySystem memorySystem, BlockPos anchor) {
        if (memorySystem == null || anchor == null) {
            return new DangerReport(0, 0, "memory:danger_map:score=0:events=0:anchor=-");
        }
        double score = memorySystem.predictDanger(anchor);
        int events = memorySystem.findNearby(anchor, 24, "hazard").size();
        String statusCode = "memory:danger_map:score=" + Math.round(score * 100.0D)
            + ":events=" + events
            + ":anchor=" + anchor.getX() + "," + anchor.getY() + "," + anchor.getZ();
        return new DangerReport((int) Math.round(score * 100.0D), events, statusCode);
    }

    public record DangerReport(int score, int hazardEvents, String statusCode) {
        public DangerReport {
            score = Math.max(0, score);
            hazardEvents = Math.max(0, hazardEvents);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:danger_map:score=0:events=0:anchor=-"
                : statusCode;
        }
    }
}
