package dev.aicompanion.mod.observation;

public record VisibilityRangeEstimator(int clearDistance, int fogPenalty, int obstructions, String rating) {
    public static VisibilityRangeEstimator estimate(int clearDistance, int fogPenalty, int obstructions) {
        int effective = Math.max(0, clearDistance - fogPenalty - obstructions * 2);
        String rating = effective >= 24 ? "long" : (effective >= 12 ? "medium" : "short");
        return new VisibilityRangeEstimator(effective, Math.max(0, fogPenalty), Math.max(0, obstructions), rating);
    }

    public String statusCode() {
        return "observation:visibility_range:distance=" + this.clearDistance + ":fog_penalty=" + this.fogPenalty + ":obstructions=" + this.obstructions + ":rating=" + this.rating;
    }

    public String summary() {
        return "distance=" + this.clearDistance + ",rating=" + this.rating;
    }
}
