package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class SituationalDialogueTest {
    @Test void testNightDialogue() { assertTrue(new SituationalDialogue().getNightDialogue(0).startsWith("dialogue:night:")); }
    @Test void testWeatherDialogue() { assertTrue(new SituationalDialogue().getWeatherDialogue("rain_start", 0).startsWith("dialogue:weather:")); }
    @Test void testCombatSituational() { assertTrue(new SituationalDialogue().getCombatSituationalLine(SituationalDialogue.CombatSituation.OUTNUMBERED, 0).contains("outnumbered")); }
    @Test void testMiningDialogue() { assertTrue(new SituationalDialogue().getMiningDialogue(SituationalDialogue.MiningEvent.ORE_FOUND, 0).contains("ore_found")); }
    @Test void testBuildingDialogue() { assertTrue(new SituationalDialogue().getBuildingDialogue(SituationalDialogue.BuildingEvent.COMPLETE, 0).contains("complete")); }
    @Test void testExplorationDialogue() { assertTrue(new SituationalDialogue().getExplorationDialogue(SituationalDialogue.ExploreEvent.STRUCTURE_FOUND, 0).contains("structure_found")); }
}
