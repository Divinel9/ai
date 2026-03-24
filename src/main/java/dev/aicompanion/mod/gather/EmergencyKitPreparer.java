package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class EmergencyKitPreparer {
    static final int MIN_FOOD = 8;
    static final int MIN_TORCHES = 16;

    record KitReport(boolean hasFood, boolean hasTools, boolean hasTorches, List<String> missing) {}

    KitReport prepareKit(Map<String, Integer> inventory) {
        Map<String, Integer> items = inventory == null ? Map.of() : inventory;
        boolean hasFood = items.getOrDefault("food", 0) >= MIN_FOOD;
        boolean hasTools = items.getOrDefault("pickaxe", 0) > 0 && items.getOrDefault("sword", 0) > 0;
        boolean hasTorches = items.getOrDefault("torches", 0) >= MIN_TORCHES;
        List<String> missing = new ArrayList<>();
        if (!hasFood) {
            missing.add("food");
        }
        if (!hasTools) {
            missing.add("tools");
        }
        if (!hasTorches) {
            missing.add("torches");
        }
        return new KitReport(hasFood, hasTools, hasTorches, List.copyOf(missing));
    }

    String emitCode(KitReport report) {
        if (report == null || report.missing().isEmpty()) {
            return "utility:kit:missing=none";
        }
        return "utility:kit:missing=" + String.join(",", report.missing());
    }
}
