package dev.aicompanion.mod.task.quality;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class InventoryManagementScorer {
    public static final int INVENTORY_SCORE_WEIGHTS = 3;
    private static final String EMPTY_SUMMARY = "empty";

    public float scoreInventory(CompanionEntity companion) {
        if (companion == null) {
            return 0.0f;
        }
        String summary = companion.getBehaviorSettings().getLastInventorySummary();
        if (summary == null || summary.isBlank() || EMPTY_SUMMARY.equalsIgnoreCase(summary)) {
            return 0.1f;
        }
        int usedSlots = summary.split(",").length;
        float organizationScore = usedSlots <= 8 ? 1.0f : Math.max(0.2f, 1.0f - (usedSlots - 8) * 0.05f);
        boolean hasFood = summary.contains("bread") || summary.contains("food");
        boolean hasTorch = summary.contains("torch");
        float essentialsScore = (hasFood ? 0.5f : 0.0f) + (hasTorch ? 0.5f : 0.0f);
        float spaceScore = Math.max(0.0f, 1.0f - usedSlots / 36.0f);
        return Math.max(0.0f, Math.min(1.0f, (organizationScore + essentialsScore + spaceScore) / INVENTORY_SCORE_WEIGHTS));
    }
}
