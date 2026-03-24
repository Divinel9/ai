package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatExperienceBraggerTest {
    @Test void emitsAboveThreshold() { assertEquals("combat:experience:confident:zombie:12", new CombatExperienceBragger().checkConfidence("zombie",12).orElseThrow()); }
    @Test void emptyBelowThreshold() { assertTrue(new CombatExperienceBragger().checkConfidence("skeleton",5).isEmpty()); }
    @Test void exactThresholdWorks() { assertTrue(new CombatExperienceBragger().checkConfidence("creeper",10).isPresent()); }
}
