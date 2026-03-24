package dev.aicompanion.mod.observation.report;

import java.util.ArrayList;
import java.util.List;

public final class CompanionSelfReport {
    private String currentMood = "neutral";
    private final List<String> lessonsLearned = new ArrayList<>();
    private final List<String> desiredActivities = new ArrayList<>();
    private int overallSatisfaction;

    public String generate(String mood, List<String> lessons, List<String> desires, int satisfaction) {
        try {
            this.currentMood = mood == null || mood.isBlank() ? "neutral" : mood.trim();
            this.lessonsLearned.clear();
            if (lessons != null) {
                lessons.stream().filter(l -> l != null && !l.isBlank()).limit(20).forEach(this.lessonsLearned::add);
            }
            this.desiredActivities.clear();
            if (desires != null) {
                desires.stream().filter(d -> d != null && !d.isBlank()).limit(10).forEach(this.desiredActivities::add);
            }
            this.overallSatisfaction = Math.max(0, Math.min(100, satisfaction));
            return statusCode();
        } catch (Exception e) {
            return "report:companion_self:error";
        }
    }

    public String getSatisfactionRating() {
        if (this.overallSatisfaction >= 80) {
            return "very_happy";
        }
        if (this.overallSatisfaction >= 60) {
            return "happy";
        }
        if (this.overallSatisfaction >= 40) {
            return "content";
        }
        if (this.overallSatisfaction >= 20) {
            return "bored";
        }
        return "unhappy";
    }

    public String summary() {
        return "Mood: " + this.currentMood
            + ", satisfaction: " + this.overallSatisfaction + "% (" + getSatisfactionRating() + ")"
            + ", learned: " + this.lessonsLearned.size()
            + ", wants: " + (this.desiredActivities.isEmpty() ? "nothing specific" : this.desiredActivities.get(0)) + ".";
    }

    public String statusCode() {
        return "report:companion_self:mood=" + this.currentMood
            + ":satisfaction=" + this.overallSatisfaction
            + ":rating=" + getSatisfactionRating()
            + ":lessons=" + this.lessonsLearned.size()
            + ":desires=" + this.desiredActivities.size();
    }
}
