package dev.aicompanion.mod.observation.report;

public record SkillReport(String skill, int levelScore, int masteryScore, String stage) {
    public static SkillReport compile(String skill, int levelScore, int masteryScore) {
        int safeLevel = Math.max(0, Math.min(100, levelScore));
        int safeMastery = Math.max(0, Math.min(100, masteryScore));
        String stage = safeMastery >= 80 ? "expert" : (safeMastery >= 50 ? "practiced" : "learning");
        return new SkillReport(ObservationReportSupport.normalize(skill), safeLevel, safeMastery, stage);
    }

    public String statusCode() {
        return "observation:report:skill:skill=" + this.skill + ":level=" + this.levelScore + ":mastery=" + this.masteryScore + ":stage=" + this.stage;
    }

    public String summary() {
        return "skill=" + this.skill + ",mastery=" + this.masteryScore + ",stage=" + this.stage;
    }
}
