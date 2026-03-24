package dev.aicompanion.mod.observation.report;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class WeeklyProgressReport {
    private final List<String> goalsAchieved = new ArrayList<>();
    private final List<String> skillsImproved = new ArrayList<>();
    private int relationshipGrowth;
    private int daysActive;

    public String generate(List<String> goals, List<String> skills, int relGrowth, int days) {
        try {
            this.goalsAchieved.clear();
            if (goals != null) {
                goals.stream().filter(g -> g != null && !g.isBlank()).limit(20).forEach(this.goalsAchieved::add);
            }
            this.skillsImproved.clear();
            if (skills != null) {
                skills.stream().filter(s -> s != null && !s.isBlank()).limit(20).forEach(this.skillsImproved::add);
            }
            this.relationshipGrowth = Math.max(-100, Math.min(100, relGrowth));
            this.daysActive = Math.max(0, Math.min(7, days));
            return statusCode();
        } catch (Exception e) {
            return "report:weekly_progress:error";
        }
    }

    public String summary() {
        return String.format(Locale.ROOT,
            "%d goals achieved, %d skills improved, relationship %+d, %d days active.",
            this.goalsAchieved.size(), this.skillsImproved.size(), this.relationshipGrowth, this.daysActive);
    }

    public String statusCode() {
        return "report:weekly_progress:goals=" + this.goalsAchieved.size()
            + ":skills=" + this.skillsImproved.size()
            + ":relationship=" + this.relationshipGrowth
            + ":days=" + this.daysActive;
    }
}
