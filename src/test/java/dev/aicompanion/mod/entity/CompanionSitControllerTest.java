package dev.aicompanion.mod.entity;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class CompanionSitControllerTest {
    @Test void startsStanding() {
        assertFalse(new CompanionSitController().isSitting());
    }

    @Test void sitAndStand() {
        CompanionSitController c = new CompanionSitController();
        c.sit();
        assertTrue(c.isSitting());
        c.stand();
        assertFalse(c.isSitting());
    }

    @Test void toggleWorks() {
        CompanionSitController c = new CompanionSitController();
        c.toggle();
        assertTrue(c.isSitting());
        c.toggle();
        assertFalse(c.isSitting());
    }

    @Test void statusCodeReflectsState() {
        CompanionSitController c = new CompanionSitController();
        assertTrue(c.statusCode().contains("false"));
        c.sit();
        assertTrue(c.statusCode().contains("true"));
    }
}
