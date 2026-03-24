package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class KoreanIntentHeuristicsPhase7Test {
    private final KoreanTextNormalizer normalizer = new KoreanTextNormalizer();
    private final KoreanIntentHeuristics heuristics = new KoreanIntentHeuristics();

    @Test
    void routesStoreItemIntoStorageActionWithNormalizedIronIngot() {
        DialogueIntent intent = infer("철 상자에 넣어줘");
        assertEquals("inventory_storage", intent.intentFamily().orElseThrow());
        assertEquals("store_item", intent.subaction().orElseThrow());
        assertTrue(intent.canonicalActions().contains("STORE_ITEM"));
        assertEquals("iron_ingot", intent.slots().get("item_target").getAsString());
    }

    @Test
    void routesCraftRequestIntoCraftAction() {
        DialogueIntent intent = infer("곡괭이 만들어줘");
        assertEquals("crafting_processing", intent.intentFamily().orElseThrow());
        assertEquals("craft_item", intent.subaction().orElseThrow());
        assertTrue(intent.canonicalActions().contains("CRAFT"));
        assertEquals("pickaxe", intent.slots().get("item_target").getAsString());
    }

    @Test
    void routesToggleDoorRequestIntoToggleBlockAction() {
        DialogueIntent intent = infer("문 열어줘");
        assertEquals("redstone_utility", intent.intentFamily().orElseThrow());
        assertEquals("toggle_block", intent.subaction().orElseThrow());
        assertTrue(intent.canonicalActions().contains("TOGGLE_BLOCK"));
        assertEquals("door", intent.slots().get("block_target").getAsString());
    }

    @Test
    void routesPortalFindRequestIntoPortalAction() {
        DialogueIntent intent = infer("포탈 찾아줘");
        assertEquals("dimension_portal", intent.intentFamily().orElseThrow());
        assertEquals("portal_action", intent.subaction().orElseThrow());
        assertTrue(intent.canonicalActions().contains("PORTAL"));
        assertEquals("find", intent.slots().get("subaction").getAsString());
    }

    private DialogueIntent infer(String text) {
        return this.heuristics.infer(this.normalizer.normalize(text), text).orElseThrow();
    }
}
