package dev.aicompanion.mod.observation;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class PlayerProgressObserver {
    private final Map<String, Long> milestones = new LinkedHashMap<>();

    public String observe(Set<String> achievedMilestones, long currentTick) {
        try {
            if (achievedMilestones == null || achievedMilestones.isEmpty()) {
                return statusCode("tracking", "none");
            }
            String latestNew = "none";
            for (String milestone : achievedMilestones) {
                if (milestone != null && !milestone.isBlank() && !this.milestones.containsKey(milestone)) {
                    this.milestones.put(milestone, currentTick);
                    latestNew = milestone;
                }
            }
            if (!"none".equals(latestNew)) {
                return statusCode("milestone_reached", latestNew);
            }
            return statusCode("tracking", "none");
        } catch (Exception e) {
            return statusCode("error", "none");
        }
    }

    public boolean hasMilestone(String name) {
        return this.milestones.containsKey(name);
    }

    public int getMilestoneCount() {
        return this.milestones.size();
    }

    public Map<String, Long> getMilestones() {
        return Map.copyOf(this.milestones);
    }

    public String statusCode(String state, String milestone) {
        return "observation:player_progress:state=" + state
            + ":latest=" + milestone
            + ":total=" + this.milestones.size();
    }
}
