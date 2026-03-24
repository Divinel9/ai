package dev.aicompanion.mod.observation.report;

import java.util.ArrayList;
import java.util.List;

public final class RelationshipProgressReport {
    private int trustLevel;
    private int trustChange;
    private final List<String> milestonesReached = new ArrayList<>();
    private String favoriteInteraction = "none";

    public String generate(int trust, int change, List<String> milestones, String favorite) {
        try {
            this.trustLevel = Math.max(0, Math.min(100, trust));
            this.trustChange = Math.max(-100, Math.min(100, change));
            this.milestonesReached.clear();
            if (milestones != null) {
                milestones.stream().filter(m -> m != null && !m.isBlank()).limit(20).forEach(this.milestonesReached::add);
            }
            this.favoriteInteraction = favorite == null || favorite.isBlank() ? "none" : favorite.trim();
            return statusCode();
        } catch (Exception e) {
            return "report:relationship_progress:error";
        }
    }

    public String getTrustRating() {
        if (this.trustLevel >= 80) {
            return "best_friend";
        }
        if (this.trustLevel >= 60) {
            return "trusted";
        }
        if (this.trustLevel >= 40) {
            return "friendly";
        }
        if (this.trustLevel >= 20) {
            return "acquaintance";
        }
        return "stranger";
    }

    public String summary() {
        return "Trust: " + this.trustLevel + " (" + getTrustRating()
            + "), change: " + (this.trustChange >= 0 ? "+" : "") + this.trustChange
            + ", milestones: " + this.milestonesReached.size()
            + ", favorite: " + this.favoriteInteraction + ".";
    }

    public String statusCode() {
        return "report:relationship_progress:trust=" + this.trustLevel
            + ":rating=" + getTrustRating()
            + ":change=" + this.trustChange
            + ":milestones=" + this.milestonesReached.size()
            + ":favorite=" + this.favoriteInteraction;
    }
}
