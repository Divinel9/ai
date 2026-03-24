package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.CombatStatsTracker;
import dev.aicompanion.mod.combat.strategy.TargetPrioritizer;
import org.junit.jupiter.api.Test;

final class TargetPrioritizerTest {
    @Test
    void testTargetScoreCalculation() {
        TargetPrioritizer prioritizer = new TargetPrioritizer();
        double creeper = prioritizer.calculateTargetScore("creeper", 6.0D, 0.8D, false);
        double zombie = prioritizer.calculateTargetScore("zombie", 6.0D, 0.8D, false);
        assertTrue(creeper > zombie);
    }

    @Test
    void testPlayerTargetingBonus() {
        TargetPrioritizer prioritizer = new TargetPrioritizer();
        assertTrue(prioritizer.boostPlayerTargetingEnemy(20.0D, true) > prioritizer.boostPlayerTargetingEnemy(20.0D, false));
    }

    @Test
    void pressureAndMatchupRaisePriorityForDangerousTargets() {
        TargetPrioritizer prioritizer = new TargetPrioritizer();
        CombatStatsTracker tracker = new CombatStatsTracker();
        tracker.recordBattle(new CombatStatsTracker.CombatResult("skeleton", false, 4, 10));
        tracker.recordBattle(new CombatStatsTracker.CombatResult("skeleton", false, 4, 12));
        tracker.recordDamageTaken("skeleton", 8.0D);
        tracker.recordDamageTaken("skeleton", 10.0D);

        double pressuredSkeleton = prioritizer.calculateContextualScore("skeleton", 7.0D, 0.8D, false, 3, 4, tracker, 0.45D);
        double loneZombie = prioritizer.calculateContextualScore("zombie", 7.0D, 0.5D, false, 1, 1, tracker, 0.8D);

        assertTrue(pressuredSkeleton > loneZombie);
    }
}
