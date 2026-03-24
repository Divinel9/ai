package dev.aicompanion.mod.observation;

import java.util.LinkedHashMap;
import java.util.Map;

public final class BuildProgressObserver {
    private int blocksPlaced;
    private int blocksRemoved;
    private int sessionBlocksPlaced;
    private final Map<String, Integer> materialCounts = new LinkedHashMap<>();
    private String lastComment = "";

    public String observe(int newBlocksPlaced, int newBlocksRemoved, String material) {
        try {
            this.blocksPlaced += Math.max(0, newBlocksPlaced);
            this.blocksRemoved += Math.max(0, newBlocksRemoved);
            this.sessionBlocksPlaced += Math.max(0, newBlocksPlaced);
            if (material != null && !material.isBlank()) {
                String normalized = material.trim().toLowerCase(java.util.Locale.ROOT);
                this.materialCounts.merge(normalized, Math.max(0, newBlocksPlaced), Integer::sum);
            }
            this.lastComment = generateComment();
            return statusCode("tracking");
        } catch (Exception e) {
            return statusCode("error");
        }
    }

    private String generateComment() {
        if (this.sessionBlocksPlaced >= 100) {
            return "impressive_progress";
        }
        if (this.sessionBlocksPlaced >= 50) {
            return "great_wall";
        }
        if (this.sessionBlocksPlaced >= 20) {
            return "nice_work";
        }
        return "building";
    }

    public int getBlocksPlaced() {
        return this.blocksPlaced;
    }

    public int getBlocksRemoved() {
        return this.blocksRemoved;
    }

    public String getLastComment() {
        return this.lastComment;
    }

    public void resetSession() {
        this.sessionBlocksPlaced = 0;
    }

    public String getDominantMaterial() {
        return ObservationAdapterSupport.dominantKey(this.materialCounts);
    }

    public String statusCode(String state) {
        return "observation:build_progress:state=" + state
            + ":placed=" + this.blocksPlaced
            + ":removed=" + this.blocksRemoved
            + ":comment=" + this.lastComment
            + ":material=" + getDominantMaterial();
    }
}
