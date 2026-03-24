package dev.aicompanion.mod.observation;

import java.util.List;

public record RuinDetector(String ruinType, int decayScore, int relicBlocks, boolean lootLikely) {
    public RuinDetector {
        ruinType = ObservationAdapterSupport.normalizeToken(ruinType);
        decayScore = Math.max(0, Math.min(100, decayScore));
        relicBlocks = Math.max(0, relicBlocks);
    }

    public static RuinDetector analyze(List<String> blockIds) {
        int mossy = 0;
        int cracked = 0;
        int loot = 0;
        int suspicious = 0;
        if (blockIds != null) {
            for (String blockId : blockIds) {
                String normalized = ObservationAdapterSupport.normalizeToken(blockId);
                if (normalized.contains("mossy")) {
                    mossy++;
                }
                if (normalized.contains("cracked")) {
                    cracked++;
                }
                if (normalized.contains("chest") || normalized.contains("barrel")) {
                    loot++;
                }
                if (normalized.contains("suspicious") || normalized.contains("copper") || normalized.contains("tuff")) {
                    suspicious++;
                }
            }
        }
        String type = suspicious >= 1 ? "trail_ruin" : (mossy + cracked >= 4 ? "stone_ruin" : "none");
        int decayScore = Math.min(100, mossy * 12 + cracked * 8 + suspicious * 10);
        return new RuinDetector(type, decayScore, loot + suspicious, loot > 0 || suspicious >= 2);
    }

    public String summary() {
        return "type=" + this.ruinType + ",decay=" + this.decayScore + ",relics=" + this.relicBlocks + ",loot=" + this.lootLikely;
    }

    public String statusCode() {
        return "observation:ruin_detected:type=" + this.ruinType
            + ":decay=" + this.decayScore
            + ":relics=" + this.relicBlocks
            + ":loot=" + this.lootLikely;
    }
}
