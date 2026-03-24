package dev.aicompanion.mod.observation.report;

import java.util.Locale;

public final class BuildingCompletionReport {
    private int structuresCompleted;
    private int qualityScoreTotal;
    private int timeSpentTicks;
    private String lastStructureType = "none";

    public String generate(int completed, int qualityTotal, int timeTicks, String structureType) {
        try {
            this.structuresCompleted = Math.max(0, completed);
            this.qualityScoreTotal = Math.max(0, qualityTotal);
            this.timeSpentTicks = Math.max(0, timeTicks);
            this.lastStructureType = structureType == null || structureType.isBlank() ? "none" : structureType.trim();
            return statusCode();
        } catch (Exception e) {
            return "report:building_completion:error";
        }
    }

    public int getAverageQuality() {
        if (this.structuresCompleted == 0) {
            return 0;
        }
        return Math.min(100, this.qualityScoreTotal / this.structuresCompleted);
    }

    public String getTimeSpentFormatted() {
        int seconds = this.timeSpentTicks / 20;
        int minutes = seconds / 60;
        return String.format(Locale.ROOT, "%dm%ds", minutes, seconds % 60);
    }

    public String summary() {
        return String.format(Locale.ROOT,
            "%d structures completed, avg quality %d, time %s, last: %s.",
            this.structuresCompleted, getAverageQuality(), getTimeSpentFormatted(), this.lastStructureType);
    }

    public String statusCode() {
        return "report:building_completion:completed=" + this.structuresCompleted
            + ":avg_quality=" + getAverageQuality()
            + ":time=" + getTimeSpentFormatted()
            + ":last_type=" + this.lastStructureType;
    }
}
