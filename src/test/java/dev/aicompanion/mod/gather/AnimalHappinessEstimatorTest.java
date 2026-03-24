package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AnimalHappinessEstimatorTest {
    @Test
    void testEstimateHappiness() {
        AnimalHappinessEstimator estimator = new AnimalHappinessEstimator();

        int happy = estimator.estimateHappiness(40, 3, true, true);
        int cramped = estimator.estimateHappiness(8, 8, false, false);

        assertTrue(happy > cramped);
        assertTrue(happy >= 70);
    }
}
