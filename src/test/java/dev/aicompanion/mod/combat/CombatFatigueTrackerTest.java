package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatFatigueTrackerTest {
    @Test void tiredAfterFive() { CombatFatigueTracker t = new CombatFatigueTracker(); for(int i=0;i<5;i++) t.recordCombat(i); assertEquals("combat:fatigue:tired", t.checkFatigue(5L).orElseThrow()); }
    @Test void exhaustedAfterTen() { CombatFatigueTracker t = new CombatFatigueTracker(); for(int i=0;i<10;i++) t.recordCombat(i); assertEquals("combat:fatigue:exhausted", t.checkFatigue(10L).orElseThrow()); }
    @Test void resetsAfterRest() { CombatFatigueTracker t = new CombatFatigueTracker(); for(int i=0;i<5;i++) t.recordCombat(i); assertTrue(t.checkFatigue(7000L).isEmpty()); }
}
