package dev.aicompanion.mod.task.goal;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MilestoneTracker {
    public static final int MAX_MILESTONES_PER_GOAL = 20;

    private final Map<String, Deque<Milestone>> milestonesByGoal = new HashMap<>();

    public void recordMilestone(String goalId, String milestoneName, long gameTick) {
        if (goalId == null || goalId.isBlank() || milestoneName == null || milestoneName.isBlank()) {
            return;
        }
        Deque<Milestone> milestones = this.milestonesByGoal.computeIfAbsent(goalId, ignored -> new ArrayDeque<>());
        milestones.addLast(new Milestone(goalId, milestoneName, gameTick));
        while (milestones.size() > MAX_MILESTONES_PER_GOAL) {
            milestones.removeFirst();
        }
    }

    public List<Milestone> getMilestones(String goalId) {
        if (goalId == null || goalId.isBlank()) {
            return List.of();
        }
        Deque<Milestone> milestones = this.milestonesByGoal.get(goalId);
        if (milestones == null || milestones.isEmpty()) {
            return List.of();
        }
        return List.copyOf(new ArrayList<>(milestones));
    }

    public record Milestone(String goalId, String milestoneName, long gameTick) {
        public Milestone {
            goalId = goalId == null || goalId.isBlank() ? "goal" : goalId;
            milestoneName = milestoneName == null || milestoneName.isBlank() ? "milestone" : milestoneName;
            gameTick = Math.max(0L, gameTick);
        }
    }
}
