package dev.aicompanion.mod.observation.hazard;

import java.util.Map;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;

public final class TrapDetector {
    private static final java.util.Set<String> HIGH_RISK_TRAPS = java.util.Set.of("tnt", "tripwire");

    public Optional<String> detect(Map<BlockPos, String> blocks) {
        if (blocks == null || blocks.isEmpty()) {
            return Optional.empty();
        }
        for (Map.Entry<BlockPos, String> entry : blocks.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) {
                continue;
            }
            String blockId = entry.getValue();
            if ("tripwire".equals(blockId) || "stone_pressure_plate".equals(blockId) || "tnt".equals(blockId)) {
                BlockPos pos = entry.getKey().toImmutable();
                return Optional.of("observation:trap_detected:type=" + blockId
                    + ":pos=" + pos.getX() + "," + pos.getY() + "," + pos.getZ());
            }
        }
        return Optional.empty();
    }

    public String classifySeverity(String blockId) {
        String normalized = blockId == null ? "" : blockId;
        if (HIGH_RISK_TRAPS.contains(normalized)) {
            return "high";
        }
        if (normalized.contains("pressure_plate")) {
            return "medium";
        }
        return "low";
    }

    public int countTrapBlocks(Map<BlockPos, String> blocks) {
        if (blocks == null || blocks.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (String blockId : blocks.values()) {
            if (blockId != null && ("tripwire".equals(blockId) || "stone_pressure_plate".equals(blockId) || "tnt".equals(blockId))) {
                count++;
            }
        }
        return count;
    }

    public String summarize(Map<BlockPos, String> blocks) {
        int trapCount = countTrapBlocks(blocks);
        return "observation:trap_summary:count=" + trapCount + ":severity=" + (trapCount > 0 ? "warning" : "none");
    }
}
