package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class KoreanIntentHeuristicsPhase8Test {
    private final KoreanTextNormalizer normalizer = new KoreanTextNormalizer();
    private final KoreanIntentHeuristics heuristics = new KoreanIntentHeuristics();

    // --- 탐색/이동 변형 ---

    @Test
    void routesJeoJjokGaJwoToExplore() {
        DialogueIntent intent = infer("저쪽 가줘");
        assertTrue(intent.canonicalActions().contains("EXPLORE_AREA"),
            "저쪽 가줘 should route to EXPLORE_AREA, got: " + intent.canonicalActions());
    }

    @Test
    void routesJubeonDulLeoBoaToExplore() {
        DialogueIntent intent = infer("주변 둘러봐");
        assertTrue(intent.canonicalActions().contains("EXPLORE_AREA"),
            "주변 둘러봐 should route to EXPLORE_AREA, got: " + intent.canonicalActions());
    }

    @Test
    void routesJeojjokEuroIdonHaeToExplore() {
        DialogueIntent intent = infer("저쪽으로 이동해");
        assertTrue(intent.canonicalActions().contains("EXPLORE_AREA"),
            "저쪽으로 이동해 should route to EXPLORE_AREA, got: " + intent.canonicalActions());
    }

    // --- 작물 수확 변형 ---

    @Test
    void routesJakMulGeoWoToHarvest() {
        DialogueIntent intent = infer("작물 거둬");
        assertTrue(intent.canonicalActions().contains("FARM") || intent.canonicalActions().contains("HARVEST_RIPE_CROPS"),
            "작물 거둬 should route to FARM/HARVEST_RIPE_CROPS, got: " + intent.canonicalActions());
    }

    @Test
    void routesSuHwakHaeJwoToHarvest() {
        DialogueIntent intent = infer("수확해줘");
        assertTrue(intent.canonicalActions().contains("FARM") || intent.canonicalActions().contains("HARVEST_RIPE_CROPS"),
            "수확해줘 should route to FARM/HARVEST_RIPE_CROPS, got: " + intent.canonicalActions());
    }

    @Test
    void routesBatJeongRiHaeJwoToHarvest() {
        DialogueIntent intent = infer("밭 정리해줘");
        assertTrue(intent.canonicalActions().contains("FARM") || intent.canonicalActions().contains("HARVEST_RIPE_CROPS"),
            "밭 정리해줘 should route to FARM/HARVEST_RIPE_CROPS, got: " + intent.canonicalActions());
    }

    @Test
    void routesIkEunGeoTtaJwoToHarvest() {
        DialogueIntent intent = infer("익은 거 따줘");
        assertTrue(intent.canonicalActions().contains("FARM") || intent.canonicalActions().contains("HARVEST_RIPE_CROPS"),
            "익은 거 따줘 should route to FARM/HARVEST_RIPE_CROPS, got: " + intent.canonicalActions());
    }

    // --- 자율/유휴 변형 ---

    @Test
    void routesAlaSeoHaeJwoToObserve() {
        DialogueIntent intent = infer("알아서 해줘");
        assertTrue(intent.canonicalActions().contains("OBSERVE_WORLD"),
            "알아서 해줘 should route to OBSERVE_WORLD, got: " + intent.canonicalActions());
    }

    @Test
    void routesJayuRopgeHaeToObserve() {
        DialogueIntent intent = infer("자유롭게 해");
        assertTrue(intent.canonicalActions().contains("OBSERVE_WORLD"),
            "자유롭게 해 should route to OBSERVE_WORLD, got: " + intent.canonicalActions());
    }

    @Test
    void routesHonjaIseoToObserve() {
        DialogueIntent intent = infer("혼자 있어");
        assertTrue(intent.canonicalActions().contains("OBSERVE_WORLD"),
            "혼자 있어 should route to OBSERVE_WORLD, got: " + intent.canonicalActions());
    }

    // --- 사냥 변형 ---

    @Test
    void routesSaNyangHaeJwoToAnimalKill() {
        DialogueIntent intent = infer("사냥해줘");
        assertTrue(intent.canonicalActions().contains("HUNT_ANIMAL"),
            "사냥해줘 should route to HUNT_ANIMAL, got: " + intent.canonicalActions());
        assertEquals("kill", intent.slots().get("subaction").getAsString());
    }

    @Test
    void routesGogiGuHaeToAnimalKill() {
        DialogueIntent intent = infer("고기 구해");
        assertTrue(intent.canonicalActions().contains("HUNT_ANIMAL"),
            "고기 구해 should route to HUNT_ANIMAL, got: " + intent.canonicalActions());
        assertEquals("kill", intent.slots().get("subaction").getAsString());
    }

    private DialogueIntent infer(String text) {
        return this.heuristics.infer(this.normalizer.normalize(text), text).orElseThrow();
    }
}
