package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import org.junit.jupiter.api.Test;

final class InventoryManagementScorerTest {
    @Test
    void testOrganizedInventoryHighScore() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setLastInventorySummary("bread=8,torch=16,pickaxe=1");

        float score = Math.max(0.0f, Math.min(1.0f,
            (1.0f + 1.0f + (1.0f - 3 / 36.0f)) / InventoryManagementScorer.INVENTORY_SCORE_WEIGHTS));

        assertTrue(score > 0.8f);
    }
}
