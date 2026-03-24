package dev.aicompanion.mod.observation;

public record RedstoneCircuitDetector(String circuitType, int powerSources, int logicBlocks, int powerLevel, boolean active) {
    public RedstoneCircuitDetector {
        circuitType = circuitType == null || circuitType.isBlank() ? "none" : circuitType;
        powerSources = Math.max(0, powerSources);
        logicBlocks = Math.max(0, logicBlocks);
        powerLevel = Math.max(0, powerLevel);
    }

    public static RedstoneCircuitDetector analyze(int powerSources, int wireCount, int repeaterCount, int comparatorCount, int powerLevel) {
        int logicBlocks = repeaterCount + comparatorCount;
        String type = comparatorCount >= 2 ? "logic"
            : repeaterCount >= 2 && wireCount >= 4 ? "clock"
            : wireCount >= 2 ? "line"
            : (powerSources > 0 ? "trigger" : "none");
        return new RedstoneCircuitDetector(type, powerSources, logicBlocks, powerLevel, powerLevel > 0);
    }

    public String summary() {
        return "type=" + this.circuitType + ",power=" + this.powerLevel + ",logic=" + this.logicBlocks + ",active=" + this.active;
    }

    public String statusCode() {
        return "observation:redstone_circuit:type=" + this.circuitType
            + ":sources=" + this.powerSources
            + ":logic=" + this.logicBlocks
            + ":power=" + this.powerLevel
            + ":active=" + this.active;
    }
}
