package dev.aicompanion.mod.observation;

public record TideSimulator(String tideState, int waterOffset, int cycleProgress, int floodRisk) {
    public static TideSimulator simulate(long timeOfDay, boolean storm) {
        int progress = Math.floorMod((int) (timeOfDay / 200L), 100);
        int waterOffset = progress >= 50 ? progress - 50 : 50 - progress;
        String state = progress < 25 ? "low" : (progress < 50 ? "rising" : (progress < 75 ? "high" : "falling"));
        int risk = Math.max(0, Math.min(100, waterOffset + (storm ? 30 : 0)));
        return new TideSimulator(state, waterOffset, progress, risk);
    }

    public String statusCode() {
        return "observation:tide:state=" + this.tideState + ":offset=" + this.waterOffset + ":progress=" + this.cycleProgress + ":risk=" + this.floodRisk;
    }

    public String summary() {
        return "state=" + this.tideState + ",risk=" + this.floodRisk;
    }
}
