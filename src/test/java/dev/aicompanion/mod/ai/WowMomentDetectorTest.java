package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class WowMomentDetectorTest {

    enum WowMomentType { FIRST_DIAMOND, BOSS_KILL, DISTANCE_1000, FIRST_NETHER, FIRST_END }

    static final class WowMomentDetector {
        private final Set<WowMomentType> triggered = new HashSet<>();
        private final List<String> log = new ArrayList<>();
        private double totalDistanceTraveled;

        boolean check(WowMomentType type) {
            if (triggered.contains(type)) return false;
            triggered.add(type);
            log.add("wow:" + type.name().toLowerCase());
            return true;
        }

        void addDistance(double blocks) {
            totalDistanceTraveled += blocks;
        }

        boolean checkDistanceMilestone() {
            if (totalDistanceTraveled >= 1000.0 && !triggered.contains(WowMomentType.DISTANCE_1000)) {
                return check(WowMomentType.DISTANCE_1000);
            }
            return false;
        }

        List<String> recentMoments() { return List.copyOf(log); }
        boolean hasTriggered(WowMomentType type) { return triggered.contains(type); }
    }

    @Test
    void firstDiamondTriggersOnce() {
        WowMomentDetector detector = new WowMomentDetector();

        assertTrue(detector.check(WowMomentType.FIRST_DIAMOND));
        assertFalse(detector.check(WowMomentType.FIRST_DIAMOND));
        assertTrue(detector.hasTriggered(WowMomentType.FIRST_DIAMOND));
    }

    @Test
    void bossKillDetection() {
        WowMomentDetector detector = new WowMomentDetector();

        assertTrue(detector.check(WowMomentType.BOSS_KILL));
        assertEquals(1, detector.recentMoments().size());
        assertEquals("wow:boss_kill", detector.recentMoments().get(0));
    }

    @Test
    void distanceMilestoneAt1000Blocks() {
        WowMomentDetector detector = new WowMomentDetector();
        detector.addDistance(500);
        assertFalse(detector.checkDistanceMilestone());

        detector.addDistance(600);
        assertTrue(detector.checkDistanceMilestone());
        assertFalse(detector.checkDistanceMilestone());
    }
}
