package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class FatigueTrackerTest {

    @Test
    void notFatiguedInitially() {
        FatigueTracker tracker = new FatigueTracker();
        assertFalse(tracker.isFatigued());
        assertEquals(1.0, tracker.speedMultiplier(), 0.01);
    }

    @Test
    void fatiguedAfterThreshold() {
        FatigueTracker tracker = new FatigueTracker();
        for (int i = 0; i < 600; i++) tracker.tickWork();
        assertTrue(tracker.isFatigued());
    }

    @Test
    void speedDecreasesWithFatigue() {
        FatigueTracker tracker = new FatigueTracker();
        for (int i = 0; i < 1500; i++) tracker.tickWork();
        assertTrue(tracker.speedMultiplier() < 1.0);
        assertTrue(tracker.speedMultiplier() >= 0.75);
    }

    @Test
    void mistakeRateIncreasesWithFatigue() {
        FatigueTracker tracker = new FatigueTracker();
        double baseMistake = tracker.mistakeRate();
        for (int i = 0; i < 2400; i++) tracker.tickWork();
        assertTrue(tracker.mistakeRate() > baseMistake);
    }

    @Test
    void restReducesFatigue() {
        FatigueTracker tracker = new FatigueTracker();
        for (int i = 0; i < 700; i++) tracker.tickWork();
        assertTrue(tracker.isFatigued());
        for (int i = 0; i < 500; i++) tracker.tickRest();
        assertFalse(tracker.isFatigued());
    }

    @Test
    void resetClearsAll() {
        FatigueTracker tracker = new FatigueTracker();
        for (int i = 0; i < 1000; i++) tracker.tickWork();
        tracker.reset();
        assertFalse(tracker.isFatigued());
        assertEquals(0, tracker.getContinuousWorkTicks());
    }
}
