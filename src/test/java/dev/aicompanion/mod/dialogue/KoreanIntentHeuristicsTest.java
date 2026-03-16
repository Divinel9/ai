package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class KoreanIntentHeuristicsTest {
    private final KoreanTextNormalizer normalizer = new KoreanTextNormalizer();
    private final KoreanIntentHeuristics heuristics = new KoreanIntentHeuristics();

    @Test
    void preservesGatherIntentForExistingRuntimePath() {
        DialogueIntent intent = infer("나무 좀 모아줘");
        assertEquals(DialogueIntentType.GATHER, intent.type());
        assertEquals("gathering_resources", intent.intentFamily().orElseThrow());
        assertEquals("gather_resource", intent.subaction().orElseThrow());
        assertEquals("wood", intent.gatherTarget().orElseThrow());
        assertFalse(intent.clarificationRequired());
    }

    @Test
    void capturesRequestedGatherCountWhenPlayerBoundsTheTask() {
        DialogueIntent intent = infer("나무 3개 모아줘");
        assertEquals("gathering_resources", intent.intentFamily().orElseThrow());
        assertEquals("wood", intent.slots().get("resource_type").getAsString());
        assertEquals(3, intent.slots().get("item_count").getAsInt());
    }

    @Test
    void preservesFarmingIntentForExistingRuntimePath() {
        DialogueIntent intent = infer("익은 밀 수확하고 다시 심어");
        assertEquals("farming_crops", intent.intentFamily().orElseThrow());
        assertEquals("harvest_ripe", intent.subaction().orElseThrow());
        assertTrue(intent.slots().get("replant_after_harvest").getAsBoolean());
    }

    @Test
    void preservesAnimalIntentForExistingRuntimePath() {
        DialogueIntent intent = infer("양 털 깎아");
        assertEquals("animals_husbandry", intent.intentFamily().orElseThrow());
        assertEquals("shear_sheep", intent.subaction().orElseThrow());
        assertTrue(intent.canonicalActions().contains("SHEAR_SHEEP"));
    }

    @Test
    void supportsExplorationRequestsNowThatRuntimeExists() {
        DialogueIntent intent = infer("앞쪽 좀 정찰해");
        assertEquals("exploration_navigation", intent.intentFamily().orElseThrow());
        assertEquals("scout_ahead", intent.subaction().orElseThrow());
        assertTrue(intent.canonicalActions().contains("EXPLORE_AREA"));
        assertTrue(intent.unsupportedReason().isEmpty());
    }

    @Test
    void capturesNearbyExplorationSearchTarget() {
        DialogueIntent intent = infer("근처 동굴부터 찾아봐");
        assertEquals("exploration_navigation", intent.intentFamily().orElseThrow());
        assertEquals("search_for_resource_area", intent.subaction().orElseThrow());
        assertEquals("cave", intent.slots().get("search_target").getAsString());
    }

    @Test
    void supportsPrepareFarmlandNowThatRuntimeExists() {
        DialogueIntent intent = infer("farmland 준비해");
        assertEquals("farming_crops", intent.intentFamily().orElseThrow());
        assertEquals("prepare_farmland", intent.subaction().orElseThrow());
        assertFalse(intent.clarificationRequired());
        assertTrue(intent.unsupportedReason().isEmpty());
        assertTrue(intent.canonicalActions().contains("PREPARE_FARMLAND"));
    }

    @Test
    void supportsRingBellNowThatRuntimeExists() {
        DialogueIntent intent = infer("종 울려");
        assertEquals("redstone_utility", intent.intentFamily().orElseThrow());
        assertEquals("ring_bell", intent.subaction().orElseThrow());
        assertFalse(intent.clarificationRequired());
        assertTrue(intent.unsupportedReason().isEmpty());
        assertTrue(intent.canonicalActions().contains("RING_BELL"));
        assertEquals("bell", intent.slots().get("block_target").getAsString());
    }

    @Test
    void supportsJukeboxNowThatRuntimeExists() {
        DialogueIntent intent = infer("주크박스 틀어");
        assertEquals("redstone_utility", intent.intentFamily().orElseThrow());
        assertEquals("jukebox", intent.subaction().orElseThrow());
        assertFalse(intent.clarificationRequired());
        assertTrue(intent.unsupportedReason().isEmpty());
        assertTrue(intent.canonicalActions().contains("PLAY_JUKEBOX"));
    }

    @Test
    void capturesUtilityGatherCategory() {
        DialogueIntent intent = infer("근처 utility 모아줘");
        assertEquals("gathering_resources", intent.intentFamily().orElseThrow());
        assertEquals("gather_resource", intent.subaction().orElseThrow());
        assertEquals("utility", intent.slots().get("resource_type").getAsString());
    }

    @Test
    void routesExplicitStoneMiningRequestToDigPath() {
        DialogueIntent intent = infer("\uB3CC 3\uAC1C \uCE90");
        assertEquals(DialogueIntentType.DIG, intent.type());
        assertEquals("mining_digging", intent.intentFamily().orElseThrow());
        assertEquals("mine_target_block", intent.subaction().orElseThrow());
        assertEquals("mine stone near player", intent.slots().get("terrain_target").getAsString());
        assertEquals(3, intent.slots().get("item_count").getAsInt());
    }

    @Test
    void capturesKoreanCountWordsForMiningRequests() {
        DialogueIntent intent = infer("\uCCA0\uAD11\uC11D \uB450 \uAC1C \uCE90");
        assertEquals("mining_digging", intent.intentFamily().orElseThrow());
        assertEquals("mine iron ore near player", intent.slots().get("terrain_target").getAsString());
        assertEquals(2, intent.slots().get("item_count").getAsInt());
    }

    private DialogueIntent infer(String message) {
        return this.heuristics.infer(this.normalizer.normalize(message), message).orElseThrow();
    }
}
