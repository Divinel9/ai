package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.ai.personality.PersonalityType;
import dev.aicompanion.mod.entity.CompanionEntity;

/**
 * Risk assessment for autonomous decisions.
 * Evaluates combat and exploration risk. Risk tolerance varies by personality.
 */
public final class AutonomousRiskAssessor {
    private static final double LOW_HEALTH_THRESHOLD = 0.3D;
    private static final double MEDIUM_HEALTH_THRESHOLD = 0.6D;
    private static final double BASE_COMBAT_RISK = 0.5D;
    private static final double BASE_EXPLORATION_RISK = 0.3D;
    private static final long CHECK_INTERVAL_TICKS = 40L;

    private long lastCheckTick;
    private double lastAssessedRisk;

    public int tick(CompanionEntity companion) {
        try {
            if (companion == null || companion.getWorld() == null) return 0;
            long gameTime = companion.getWorld().getTime();
            if (gameTime - lastCheckTick < CHECK_INTERVAL_TICKS) return 0;
            lastCheckTick = gameTime;

            lastAssessedRisk = assessOverallRisk(companion);
            return lastAssessedRisk > 0.7D ? 2 : lastAssessedRisk > 0.4D ? 1 : 0;
        } catch (Exception e) {
            return -99;
        }
    }

    public double assessCombatRisk(CompanionEntity companion) {
        try {
            if (companion == null) return 1.0D;
            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            if (snapshot == null) return BASE_COMBAT_RISK;

            double risk = BASE_COMBAT_RISK;
            double hpRatio = companion.getMaxHealth() > 0
                ? (double) companion.getHealth() / companion.getMaxHealth() : 0.5D;

            if (hpRatio < LOW_HEALTH_THRESHOLD) risk += 0.4D;
            else if (hpRatio < MEDIUM_HEALTH_THRESHOLD) risk += 0.2D;

            risk += snapshot.nearbyHostileCount() * 0.1D;
            if (snapshot.isNight()) risk += 0.1D;

            return Math.min(1.0D, risk);
        } catch (Exception e) {
            return 1.0D;
        }
    }

    public double assessExplorationRisk(CompanionEntity companion) {
        try {
            if (companion == null) return 1.0D;
            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            if (snapshot == null) return BASE_EXPLORATION_RISK;

            double risk = BASE_EXPLORATION_RISK;
            double hpRatio = companion.getMaxHealth() > 0
                ? (double) companion.getHealth() / companion.getMaxHealth() : 0.5D;

            if (hpRatio < LOW_HEALTH_THRESHOLD) risk += 0.3D;
            if (snapshot.isNight()) risk += 0.2D;
            if (snapshot.nearbyHazardBlocks() > 2) risk += 0.15D;
            if (snapshot.isOwnerFarAway()) risk += 0.1D;

            return Math.min(1.0D, risk);
        } catch (Exception e) {
            return 1.0D;
        }
    }

    public double getRiskTolerance(CompanionEntity companion) {
        try {
            if (companion == null) return 0.5D;
            PersonalityType personality = companion.getPersonalityType();
            return switch (personality) {
                case BRAVE -> 0.8D;
                case CURIOUS -> 0.6D;
                case LOYAL -> 0.5D;
                case CAUTIOUS -> 0.3D;
            };
        } catch (Exception e) {
            return 0.5D;
        }
    }

    public boolean shouldEngage(CompanionEntity companion) {
        try {
            double combatRisk = assessCombatRisk(companion);
            double tolerance = getRiskTolerance(companion);
            return combatRisk <= tolerance;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean shouldExplore(CompanionEntity companion) {
        try {
            double explorationRisk = assessExplorationRisk(companion);
            double tolerance = getRiskTolerance(companion);
            return explorationRisk <= tolerance;
        } catch (Exception e) {
            return false;
        }
    }

    public double getLastAssessedRisk() {
        return lastAssessedRisk;
    }

    private double assessOverallRisk(CompanionEntity companion) {
        double combat = assessCombatRisk(companion);
        double exploration = assessExplorationRisk(companion);
        return Math.max(combat, exploration);
    }
}
