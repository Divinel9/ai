package dev.aicompanion.mod.task.quality;

public final class GatheringEfficiencyScorer {
    public static final float GATHERING_EFFICIENCY_BASELINE = 0.5f;

    public float scoreGathering(int itemsCollected, int ticksSpent, int toolDurabilityUsed) {
        int safeItemsCollected = Math.max(0, itemsCollected);
        int safeTicksSpent = Math.max(1, ticksSpent);
        int safeToolDurabilityUsed = Math.max(0, toolDurabilityUsed);
        float collectionRate = safeItemsCollected / (float) safeTicksSpent;
        float durabilityPenalty = safeToolDurabilityUsed / (float) Math.max(1, safeItemsCollected + safeToolDurabilityUsed);
        return Math.max(GATHERING_EFFICIENCY_BASELINE, collectionRate + (1.0f - durabilityPenalty));
    }
}
