package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class MilestoneTrackerTest {

    static final class MilestoneTracker {
        record Milestone(String id, String description) {}

        private final Set<String> achieved = new HashSet<>();
        private final List<Milestone> history = new ArrayList<>();

        boolean checkAndAward(String id, String description) {
            if (achieved.contains(id)) return false;
            achieved.add(id);
            history.add(new Milestone(id, description));
            return true;
        }

        boolean hasAchieved(String id) {
            return achieved.contains(id);
        }

        int totalMilestones() { return achieved.size(); }

        List<Milestone> recentMilestones(int limit) {
            int start = Math.max(0, history.size() - limit);
            return history.subList(start, history.size());
        }

        boolean checkInteractionMilestone(int totalInteractions) {
            if (totalInteractions >= 100 && !hasAchieved("interactions_100")) {
                return checkAndAward("interactions_100", "100 interactions with player");
            }
            if (totalInteractions >= 10 && !hasAchieved("interactions_10")) {
                return checkAndAward("interactions_10", "10 interactions with player");
            }
            return false;
        }
    }

    @Test
    void milestoneAwardedOnce() {
        MilestoneTracker tracker = new MilestoneTracker();

        assertTrue(tracker.checkAndAward("first_craft", "Crafted first item"));
        assertFalse(tracker.checkAndAward("first_craft", "Crafted first item"));
        assertTrue(tracker.hasAchieved("first_craft"));
        assertEquals(1, tracker.totalMilestones());
    }

    @Test
    void interactionMilestoneDetection() {
        MilestoneTracker tracker = new MilestoneTracker();

        assertFalse(tracker.checkInteractionMilestone(5));
        assertTrue(tracker.checkInteractionMilestone(10));
        assertFalse(tracker.checkInteractionMilestone(15));
        assertTrue(tracker.checkInteractionMilestone(100));
    }

    @Test
    void recentMilestonesReturnsLatest() {
        MilestoneTracker tracker = new MilestoneTracker();
        tracker.checkAndAward("m1", "first");
        tracker.checkAndAward("m2", "second");
        tracker.checkAndAward("m3", "third");

        List<MilestoneTracker.Milestone> recent = tracker.recentMilestones(2);
        assertEquals(2, recent.size());
        assertEquals("m2", recent.get(0).id());
        assertEquals("m3", recent.get(1).id());
    }
}
