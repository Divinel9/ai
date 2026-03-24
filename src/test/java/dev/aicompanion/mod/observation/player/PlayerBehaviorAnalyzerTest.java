package dev.aicompanion.mod.observation.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PlayerBehaviorAnalyzerTest {
    private final PlayerBehaviorAnalyzer analyzer = new PlayerBehaviorAnalyzer();

    @Test
    void pickaxeWhileStationaryLooksLikeMining() {
        assertEquals("mining", analyzer.analyze("diamond_pickaxe", false, false, false));
    }

    @Test
    void sprintingLooksLikeExploring() {
        assertEquals("exploring", analyzer.analyze(null, true, false, true));
    }

    @Test
    void blockAndSneakLooksLikeBuilding() {
        assertEquals("building", analyzer.analyze("cobblestone", false, true, false));
    }

    @Test
    void supportsCombatFarmingAndDurationObservation() {
        assertEquals("combat", analyzer.analyze("iron_sword", true, false, true, true, false));
        assertEquals("farming", analyzer.analyze("iron_hoe", false, false, false, false, true));
        assertTrue(analyzer.observe("combat", 0L).isEmpty());
        assertEquals("observation:player_behavior:state=combat:duration=40", analyzer.observe("combat", 40L).orElseThrow());
    }
}
