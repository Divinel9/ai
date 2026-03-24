package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.observation.scanner.LightLevelAnalyzer;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

public record LightLevelReport(
    int sampleCount,
    int averageLight,
    int darkestLight,
    int darkAreaPercent,
    int spawnablePositions,
    String riskLevel
) {
    public LightLevelReport {
        sampleCount = Math.max(0, sampleCount);
        averageLight = Math.max(0, averageLight);
        darkestLight = Math.max(0, darkestLight);
        darkAreaPercent = Math.max(0, darkAreaPercent);
        spawnablePositions = Math.max(0, spawnablePositions);
        riskLevel = riskLevel == null || riskLevel.isBlank() ? "low" : riskLevel;
    }

    public static LightLevelReport analyze(Map<BlockPos, Integer> levels) {
        LightLevelAnalyzer analyzer = new LightLevelAnalyzer();
        int sampleCount = levels == null ? 0 : levels.size();
        int average = sampleCount == 0 ? 15 : (int) Math.round(levels.values().stream().filter(value -> value != null).mapToInt(Integer::intValue).average().orElse(15.0D));
        int darkest = analyzer.darkestLevel(levels);
        int darkPercent = analyzer.darkAreaPercent(levels);
        int spawnable = analyzer.countSpawnablePositions(levels);
        String risk = darkPercent >= 50 || spawnable >= 8 ? "high" : (darkPercent >= 20 || spawnable >= 3 ? "medium" : "low");
        return new LightLevelReport(sampleCount, average, darkest, darkPercent, spawnable, risk);
    }

    public String summary() {
        return "avg=" + this.averageLight
            + ",darkest=" + this.darkestLight
            + ",dark_pct=" + this.darkAreaPercent
            + ",spawnable=" + this.spawnablePositions
            + ",risk=" + this.riskLevel;
    }

    public String statusCode() {
        return "observation:light_level:avg=" + this.averageLight
            + ":darkest=" + this.darkestLight
            + ":dark_pct=" + this.darkAreaPercent
            + ":spawnable=" + this.spawnablePositions
            + ":samples=" + this.sampleCount
            + ":risk=" + this.riskLevel;
    }
}
