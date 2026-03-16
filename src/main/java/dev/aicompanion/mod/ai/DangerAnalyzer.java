package dev.aicompanion.mod.ai;

public final class DangerAnalyzer {
    public DangerAssessment assess(CompanionPerceptionSnapshot snapshot) {
        double score = snapshot.nearbyHostileCount() * 4.0D;
        score += snapshot.nearbyHazardBlocks() * 1.5D;
        score += snapshot.isNight() ? 1.0D : 0.0D;
        score += snapshot.isCompanionLowHealth() ? 5.0D : 0.0D;
        score += snapshot.isOwnerFarAway() ? 1.5D : 0.0D;
        boolean immediateThreat = snapshot.nearbyHostileCount() > 0 || snapshot.nearbyHazardBlocks() >= 2;
        boolean shouldRecover = immediateThreat || snapshot.isCompanionLowHealth();
        boolean safeToExplore = score < 3.5D && !snapshot.isOwnerFarAway();
        return new DangerAssessment(score, immediateThreat, shouldRecover, safeToExplore);
    }
}
