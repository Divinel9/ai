package dev.aicompanion.mod.observation.report;

import java.util.Map;

public record InventoryReport(String topItem, int occupiedSlots, int totalItems, String loadState) {
    public static InventoryReport compile(Map<String, Integer> items, int occupiedSlots) {
        int total = ObservationReportSupport.sum(items);
        String load = total >= 128 ? "heavy" : (total >= 48 ? "ready" : "light");
        return new InventoryReport(ObservationReportSupport.dominant(items), Math.max(0, occupiedSlots), total, load);
    }

    public String statusCode() {
        return "observation:report:inventory:top=" + this.topItem + ":slots=" + this.occupiedSlots + ":total=" + this.totalItems + ":load=" + this.loadState;
    }

    public String summary() {
        return "top=" + this.topItem + ",slots=" + this.occupiedSlots + ",load=" + this.loadState;
    }
}
