package dev.aicompanion.mod.observation;

public record WindDirectionEstimator(String direction, int confidence, int particleSamples, int gustStrength) {
    public static WindDirectionEstimator estimate(int north, int south, int east, int west, int particleSamples) {
        String direction = "calm";
        int max = Math.max(Math.max(north, south), Math.max(east, west));
        if (max > 0) {
            direction = max == north ? "north" : (max == south ? "south" : (max == east ? "east" : "west"));
        }
        int confidence = Math.max(0, Math.min(100, max * 20));
        int gust = Math.max(0, Math.min(100, (north + south + east + west) * 5));
        return new WindDirectionEstimator(direction, confidence, Math.max(0, particleSamples), gust);
    }

    public String statusCode() {
        return "observation:wind_direction:direction=" + this.direction + ":confidence=" + this.confidence + ":particles=" + this.particleSamples + ":gust=" + this.gustStrength;
    }

    public String summary() {
        return "direction=" + this.direction + ",confidence=" + this.confidence;
    }
}
