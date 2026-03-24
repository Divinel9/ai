package dev.aicompanion.mod.observation.report;

import java.util.LinkedHashMap;
import java.util.Map;

public final class SkillProgressionReport {
    private final Map<String, Integer> skillLevels = new LinkedHashMap<>();
    private final Map<String, Integer> masteryProgress = new LinkedHashMap<>();
    private int totalLevelsGained;
    private String nextUnlock = "none";

    public String generate(Map<String, Integer> levels, Map<String, Integer> mastery, int gained, String unlock) {
        try {
            this.skillLevels.clear();
            if (levels != null) {
                levels.forEach((k, v) -> {
                    if (k != null && !k.isBlank()) {
                        this.skillLevels.put(k.trim(), Math.max(0, v == null ? 0 : v));
                    }
                });
            }
            this.masteryProgress.clear();
            if (mastery != null) {
                mastery.forEach((k, v) -> {
                    if (k != null && !k.isBlank()) {
                        this.masteryProgress.put(k.trim(), Math.max(0, Math.min(100, v == null ? 0 : v)));
                    }
                });
            }
            this.totalLevelsGained = Math.max(0, gained);
            this.nextUnlock = unlock == null || unlock.isBlank() ? "none" : unlock.trim();
            return statusCode();
        } catch (Exception e) {
            return "report:skill_progression:error";
        }
    }

    public String getHighestSkill() {
        if (this.skillLevels.isEmpty()) {
            return "none";
        }
        return this.skillLevels.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("none");
    }

    public String summary() {
        return "Skills: " + this.skillLevels.size()
            + ", levels gained: " + this.totalLevelsGained
            + ", highest: " + getHighestSkill()
            + ", next: " + this.nextUnlock + ".";
    }

    public String statusCode() {
        return "report:skill_progression:skills=" + this.skillLevels.size()
            + ":gained=" + this.totalLevelsGained
            + ":highest=" + getHighestSkill()
            + ":next=" + this.nextUnlock;
    }
}
