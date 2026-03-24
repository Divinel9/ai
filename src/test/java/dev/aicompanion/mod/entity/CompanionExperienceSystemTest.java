package dev.aicompanion.mod.entity;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class CompanionExperienceSystemTest {
    @Test void startsAtZero() {
        assertEquals(0, new CompanionExperienceSystem().getLevel());
    }

    @Test void levelUpAtHundred() {
        CompanionExperienceSystem sys = new CompanionExperienceSystem();
        sys.addXp(100);
        assertEquals(1, sys.getLevel());
    }

    @Test void xpInCurrentLevel() {
        CompanionExperienceSystem sys = new CompanionExperienceSystem();
        sys.addXp(150);
        assertEquals(50, sys.getXpInCurrentLevel());
    }

    @Test void xpToNextLevel() {
        CompanionExperienceSystem sys = new CompanionExperienceSystem();
        sys.addXp(80);
        assertEquals(20, sys.xpToNextLevel());
    }

    @Test void killActionGivesXp() {
        assertTrue(CompanionExperienceSystem.xpForAction("kill") > 0);
    }
}
