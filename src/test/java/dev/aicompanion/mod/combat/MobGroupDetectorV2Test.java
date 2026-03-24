package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class MobGroupDetectorV2Test {
    @Test
    void testGroupWarningEmission() {
        assertEquals("combat.group_warning:large:zombie", MobGroupDetector.emitGroupWarning(6, "zombie"));
    }
}
