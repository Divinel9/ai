package dev.aicompanion.mod.combat;

public final class CombatSpawnPrediction {
    public SpawnRisk predict(int lightLevel, boolean skyVisible, boolean spawnerNearby, boolean dangerousBiome) {
        int score = (lightLevel <= 7 ? 3 : 0) + (skyVisible ? 1 : 0) + (spawnerNearby ? 4 : 0) + (dangerousBiome ? 2 : 0);
        String level = score >= 7 ? "spike" : score >= 4 ? "high" : score >= 2 ? "watch" : "low";
        return new SpawnRisk(level, score);
    }

    public record SpawnRisk(String level, int score) {
    }
}
