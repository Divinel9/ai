package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class NavigationEfficiencyLearnerTest {
    @Test
    void testAccuracyImproves() {
        NavigationEfficiencyLearner learner = new NavigationEfficiencyLearner();
        learner.recordNavigation(new BlockPos(0, 64, 0), new BlockPos(10, 64, 10), 20, 18);
        learner.recordNavigation(new BlockPos(0, 64, 0), new BlockPos(20, 64, 20), 22, 20);

        assertTrue(learner.getNavigationAccuracy() > NavigationEfficiencyLearner.NAV_ACCURACY_TARGET);
    }
}
