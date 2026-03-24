package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class RegistryLexiconExpansionTest {
    @Test
    void resolvesExpandedEntityAliases() {
        assertEquals("bee", RegistryLexicon.resolveEntity("벌 몇 마리 보여?"));
        assertEquals("witch", RegistryLexicon.resolveEntity("마녀 조심해"));
        assertEquals("drowned", RegistryLexicon.resolveEntity("익사체가 근처에 있어"));
    }

    @Test
    void resolvesExpandedBlockAliases() {
        assertEquals("chest", RegistryLexicon.resolveBlock("상자 옆으로 가"));
        assertEquals("barrel", RegistryLexicon.resolveBlock("배럴 찾아"));
        assertEquals("deepslate", RegistryLexicon.resolveBlock("심층암 캐 줘"));
        assertEquals("basalt", RegistryLexicon.resolveBlock("현무암 부숴"));
    }

    @Test
    void resolvesExpandedItemAliases() {
        assertEquals("bucket_water", RegistryLexicon.resolveItem("물양동이 챙겨"));
        assertEquals("lantern", RegistryLexicon.resolveItem("랜턴 있어?"));
        assertEquals("cooked_salmon", RegistryLexicon.resolveItem("구운 연어 줘"));
    }

    @Test
    void matchesBuildLexiconFamilies() {
        assertTrue(RegistryLexicon.matchesSaveBlueprint("이 집 모양 기억해"));
        assertTrue(RegistryLexicon.matchesRepairDamage("균열 수리해줘"));
        assertTrue(RegistryLexicon.matchesBuildStructure("지붕 올려줘"));
        assertTrue(RegistryLexicon.matchesDigArea("이 구조물 철거해줘"));
    }

    @Test
    void matchesCodex4LexiconFamilies() {
        assertTrue(RegistryLexicon.matchesOpenTrade("주민한테 팔아줘"));
        assertTrue(RegistryLexicon.matchesFarmForTrade("에메랄드 농사 시작해"));
        assertTrue(RegistryLexicon.matchesBreedAnimals("소 교배시켜줘"));
        assertTrue(RegistryLexicon.matchesShearSheep("양털 깎아줘"));
        assertTrue(RegistryLexicon.matchesMilkCow("우유 짜줘"));
        assertTrue(RegistryLexicon.matchesJukebox("주크박스 틀어줘"));
        assertTrue(RegistryLexicon.matchesRingBell("종 쳐줘"));
        assertTrue(RegistryLexicon.matchesSleep("침대에서 쉬어"));
        assertTrue(RegistryLexicon.matchesCheckFarm("작물 다 자랐어?"));
        assertTrue(RegistryLexicon.matchesFurnaceFuel("화로에 석탄 넣어줘"));
    }
}
