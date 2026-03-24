package dev.aicompanion.mod.observation;

import java.util.List;

public record WaterBodyDetector(String bodyType, int waterBlocks, boolean flowing, String access) {
    public WaterBodyDetector {
        bodyType = ObservationAdapterSupport.normalizeToken(bodyType);
        waterBlocks = Math.max(0, waterBlocks);
        access = access == null || access.isBlank() ? "none" : access;
    }

    public static WaterBodyDetector detect(List<String> nearbyBlocks, boolean flowing) {
        int waterBlocks = 0;
        int iceBlocks = 0;
        if (nearbyBlocks != null) {
            for (String blockId : nearbyBlocks) {
                String normalized = ObservationAdapterSupport.normalizeToken(blockId);
                if ("water".equals(normalized)) {
                    waterBlocks++;
                }
                if (normalized.contains("ice")) {
                    iceBlocks++;
                }
            }
        }
        String type = iceBlocks > waterBlocks ? "frozen_pool" : (waterBlocks >= 12 ? "lake" : (waterBlocks >= 4 ? "stream" : "none"));
        String access = waterBlocks == 0 ? "dry" : (flowing ? "unstable" : "safe");
        return new WaterBodyDetector(type, waterBlocks, flowing, access);
    }

    public String summary() {
        return "type=" + this.bodyType + ",blocks=" + this.waterBlocks + ",flowing=" + this.flowing + ",access=" + this.access;
    }

    public String statusCode() {
        return "observation:water_body:type=" + this.bodyType
            + ":blocks=" + this.waterBlocks
            + ":flowing=" + this.flowing
            + ":access=" + this.access;
    }
}
