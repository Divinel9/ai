package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.ExplorationController;
import org.junit.jupiter.api.Test;

final class GatherDomainScenarioTest {
    @Test
    void fieldSetupScenario_chainsTillIntoPlant() {
        assertEquals("plant_crops", FarmingTaskController.nextActionAfterSuccess("prepare_farmland", true, false));
    }

    @Test
    void harvestAndStoreScenario_prefersVerifiedHarvestThenStorageFollowUp() {
        assertEquals("harvest_ripe", FarmingTaskController.nextActionAfterSuccess("plant_crops", true, true));
        assertEquals(
            java.util.List.of("GATHER_RESOURCE@gather-resume", "STORE_ITEMS_IN_CONTAINER@gather-followup"),
            ExplorationController.refreshPendingGatherStorageFollowersForTest(
                java.util.List.of("GATHER_RESOURCE@gather-resume", "DELIVER_ITEMS_TO_PLAYER@gather-followup-pending"),
                StorageDecision.STORE_IN_NEARBY_CONTAINER,
                false
            )
        );
    }

    @Test
    void huntAndLootScenario_switchesAwayAfterRepeatedAnimalFailures() {
        assertTrue(AnimalTaskController.shouldSwitchStrategyAfterFailures(3));
    }
}
