package dev.aicompanion.mod.combat;

public final class CombatThreatLevelIndicator {
    public ThreatState evaluate(int nearbyHostiles, boolean bossPresent, double healthRatio, boolean supportMissing) {
        int score = nearbyHostiles + (bossPresent ? 4 : 0) + (healthRatio < 0.35D ? 3 : 0) + (supportMissing ? 1 : 0);
        String level = score >= 7 ? "extreme" : score >= 4 ? "high" : score >= 2 ? "medium" : "low";
        return new ThreatState(level, score, bossPresent);
    }

    public record ThreatState(String level, int score, boolean bossPresent) {
    }
}
