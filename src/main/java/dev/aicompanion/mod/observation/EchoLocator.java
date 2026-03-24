package dev.aicompanion.mod.observation;

public record EchoLocator(int echoDepth, int reflectionCount, int caveScore, String profile) {
    public static EchoLocator locate(int reflectionCount, int delayTicks) {
        int depth = Math.max(0, reflectionCount * 4 + delayTicks / 5);
        int caveScore = Math.max(0, Math.min(100, depth + reflectionCount * 5));
        String profile = caveScore >= 70 ? "deep_cavern" : (caveScore >= 35 ? "open_cave" : "surface");
        return new EchoLocator(depth, Math.max(0, reflectionCount), caveScore, profile);
    }

    public String statusCode() {
        return "observation:echo_locator:depth=" + this.echoDepth + ":reflections=" + this.reflectionCount + ":cave_score=" + this.caveScore + ":profile=" + this.profile;
    }

    public String summary() {
        return "depth=" + this.echoDepth + ",profile=" + this.profile;
    }
}
