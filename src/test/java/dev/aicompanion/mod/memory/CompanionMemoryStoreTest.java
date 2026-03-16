package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class CompanionMemoryStoreTest {
    @Test
    void prioritizesRelevantSummariesByActionTargetAndInventoryHint() {
        List<String> ranked = CompanionMemoryStore.rankRelevantSummariesForTest(
            List.of(
                "Evaluation: action=EXPLORE_AREA, target=cave, result=success",
                "Evaluation: action=GATHER_RESOURCE, target=wood, result=success",
                "Reflection: action=DELIVER_ITEMS_TO_PLAYER, target=diamond, result=success"
            ),
            "gather",
            "wood",
            "bulk",
            0.2D,
            2
        );

        assertEquals("Evaluation: action=GATHER_RESOURCE, target=wood, result=success", ranked.getFirst());
        assertTrue(ranked.stream().noneMatch(summary -> summary.contains("EXPLORE_AREA") && summary.equals(ranked.getFirst())));
    }

    @Test
    void infersInventoryHintFromCurrentInventoryAndTarget() {
        assertEquals("rare", CompanionMemoryStore.inferInventoryHintForTest("diamond=2, torch=8", ""));
        assertEquals("bulk", CompanionMemoryStore.inferInventoryHintForTest("oak_log=32, dirt=16", "wood"));
    }

    @Test
    void learnedRetrievalBiasCanPromotePreviouslyHelpfulMemory() {
        double neutral = CompanionMemoryStore.combinedRelevanceScoreForTest(
            "Evaluation: action=EXPLORE_AREA, target=cave, result=success",
            "gather",
            "wood",
            "bulk",
            0.2D,
            0.0D
        );
        double promoted = CompanionMemoryStore.combinedRelevanceScoreForTest(
            "Evaluation: action=EXPLORE_AREA, target=cave, result=success",
            "gather",
            "wood",
            "bulk",
            0.2D,
            1.0D
        );

        assertTrue(promoted > neutral);
        assertTrue(CompanionMemoryStore.retrievalFeedbackKeyForTest("Evaluation: action=GATHER_RESOURCE, target=wood").startsWith("retrieval_"));
    }




    @Test
    void actionScopedComponentKeysSeparateGatherAndInventoryBias() {
        String gatherKey = CompanionMemoryStore.retrievalComponentActionScoreKeyForTest(
            "semantic",
            "storage_policy.rare=deliver_to_owner",
            "gather"
        );
        String inventoryKey = CompanionMemoryStore.retrievalComponentActionScoreKeyForTest(
            "semantic",
            "storage_policy.rare=deliver_to_owner",
            "inventory"
        );

        assertTrue(gatherKey.contains("_action_gather"));
        assertTrue(inventoryKey.contains("_action_inventory"));
        assertTrue(!gatherKey.equals(inventoryKey));
    }


    @Test
    void actionTargetScopedComponentKeysSeparateWoodAndStoneBias() {
        String woodKey = CompanionMemoryStore.retrievalComponentActionTargetScoreKeyForTest(
            "semantic",
            "storage_policy.rare=deliver_to_owner",
            "gather",
            "wood"
        );
        String stoneKey = CompanionMemoryStore.retrievalComponentActionTargetScoreKeyForTest(
            "semantic",
            "storage_policy.rare=deliver_to_owner",
            "gather",
            "stone"
        );

        assertTrue(woodKey.contains("_action_gather_target_wood"));
        assertTrue(stoneKey.contains("_action_gather_target_stone"));
        assertTrue(!woodKey.equals(stoneKey));
    }

    @Test
    void explicitMemoryCitationSelectsExactBundleComponent() {
        CompanionMemoryStore store = new CompanionMemoryStore();
        CompanionMemoryStore.RetrievalBundle bundle = new CompanionMemoryStore.RetrievalBundle(
            "gather|wood|bulk|storage|relevant|demo",
            "bundle=gather|wood|bulk|storage|relevant|demo, prior_score=1.20",
            1.2D,
            List.of(
                new CompanionMemoryStore.RetrievalComponent("semantic", "storage_policy.rare=deliver_to_owner", "retrieval_component_semantic_storage_policy_rare_deliver_to_owner", 1.1D),
                new CompanionMemoryStore.RetrievalComponent("demo", "Pattern: gather wood near forest edge", "retrieval_component_demo_pattern_gather_wood_near_fore", 0.8D)
            ),
            "semantic:storage_policy_rare=1.10"
        );

        List<CompanionMemoryStore.RetrievalComponent> selected = store.selectCitedComponents(
            bundle,
            List.of("retrieval_component_demo_pattern_gather_wood_near_fore")
        );

        assertEquals(1, selected.size());
        assertEquals("demo", selected.getFirst().type());
    }

    @Test
    void rationaleLinkedComponentSelectionPrefersMemoryMentionedInPlannerReasoning() {
        double semanticScore = CompanionMemoryStore.rationaleMatchScoreForTest(
            "semantic",
            "storage_policy.rare=deliver_to_owner",
            "I should deliver rare items to the owner first",
            "1:DELIVER_ITEMS_TO_PLAYER({target=diamond})",
            List.of("DELIVER_ITEMS_TO_PLAYER"),
            "inventory_storage",
            "give_item_to_player"
        );
        double demoScore = CompanionMemoryStore.rationaleMatchScoreForTest(
            "demo",
            "Pattern: gather wood near forest edge",
            "I should deliver rare items to the owner first",
            "1:DELIVER_ITEMS_TO_PLAYER({target=diamond})",
            List.of("DELIVER_ITEMS_TO_PLAYER"),
            "inventory_storage",
            "give_item_to_player"
        );

        assertTrue(semanticScore > demoScore);
        assertTrue(CompanionMemoryStore.retrievalComponentScoreKeyForTest("semantic", "storage_policy.rare=deliver_to_owner").startsWith("retrieval_component_"));
        assertTrue(CompanionMemoryStore.retrievalComponentInfluenceDeltaForTest(true, 2.0D, 2, 0, true) > 0.0D);
    }

    @Test
    void episodeAndSatisfactionAttributionRewardMatchingRetrievedMemories() {
        double episodeDelta = CompanionMemoryStore.retrievalEpisodeInfluenceDeltaForTest(
            "Episode: key=gather_wood, target=wood, result=success",
            "gather_wood",
            "wood",
            true,
            2,
            0,
            "queue-idle"
        );
        double taskDelta = CompanionMemoryStore.retrievalTaskInfluenceDeltaForTest(
            "Evaluation: action=GATHER_RESOURCE, target=wood, result=success",
            "GATHER_RESOURCE",
            "wood",
            true
        );
        double satisfactionDelta = CompanionMemoryStore.retrievalSatisfactionDeltaForTest(
            "Relevant demonstration: GATHER_RESOURCE:wood",
            "GATHER_RESOURCE",
            "wood",
            true
        );
        double bundleDelta = CompanionMemoryStore.retrievalBundleInfluenceDeltaForTest(true, 2, 0, true);

        assertTrue(episodeDelta > taskDelta);
        assertTrue(satisfactionDelta > 0.0D);
        assertTrue(bundleDelta > taskDelta);
        assertTrue(bundleDelta > 0.0D);
        assertTrue(CompanionMemoryStore.retrievalBundleScoreKeyForTest("gather|wood|bulk|storage|relevant|demo").startsWith("retrieval_bundle_"));
    }
}
