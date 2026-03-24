package dev.aicompanion.mod.entity;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class CompanionPointControllerTest {
    @Test void notPointingInitially() {
        assertFalse(new CompanionPointController().isPointing());
    }

    @Test void pointingAfterPointAt() {
        CompanionPointController c = new CompanionPointController();
        c.pointAt(10, 20, 30);
        assertTrue(c.isPointing());
    }

    @Test void targetCoordinatesStored() {
        CompanionPointController c = new CompanionPointController();
        c.pointAt(1.5, 2.5, 3.5);
        assertEquals(1.5, c.getTargetX());
        assertEquals(2.5, c.getTargetY());
        assertEquals(3.5, c.getTargetZ());
    }

    @Test void pointEndsAfterDuration() {
        CompanionPointController c = new CompanionPointController();
        c.pointAt(0, 0, 0);
        for (int i = 0; i < CompanionPointController.pointDuration(); i++) c.tick();
        assertFalse(c.isPointing());
    }
}
