package dev.aicompanion.mod.observation.report;

import java.util.Locale;

public final class DailyActivityReport {
    private int blocksMined;
    private int mobsKilled;
    private int itemsCrafted;
    private int distanceTraveled;
    private int blocksPlaced;

    public String generate(int mined, int killed, int crafted, int distance, int placed) {
        try {
            this.blocksMined = Math.max(0, mined);
            this.mobsKilled = Math.max(0, killed);
            this.itemsCrafted = Math.max(0, crafted);
            this.distanceTraveled = Math.max(0, distance);
            this.blocksPlaced = Math.max(0, placed);
            return statusCode();
        } catch (Exception e) {
            return "report:daily_activity:error";
        }
    }

    public String summary() {
        return String.format(Locale.ROOT,
            "Mined %d blocks, killed %d mobs, crafted %d items, traveled %d blocks, placed %d blocks.",
            this.blocksMined, this.mobsKilled, this.itemsCrafted, this.distanceTraveled, this.blocksPlaced);
    }

    public int getProductivityScore() {
        return Math.min(100, this.blocksMined + this.mobsKilled * 2 + this.itemsCrafted * 3 + this.blocksPlaced);
    }

    public String statusCode() {
        return "report:daily_activity:mined=" + this.blocksMined
            + ":killed=" + this.mobsKilled
            + ":crafted=" + this.itemsCrafted
            + ":distance=" + this.distanceTraveled
            + ":placed=" + this.blocksPlaced
            + ":score=" + getProductivityScore();
    }
}
