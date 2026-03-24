package dev.aicompanion.mod.entity;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class CompanionKillTrackerTest {
    @Test void recordIncrementsCount() {
        CompanionKillTracker t = new CompanionKillTracker();
        t.record("zombie");
        t.record("zombie");
        assertEquals(2, t.getCount("zombie"));
    }

    @Test void totalKillsSumsAll() {
        CompanionKillTracker t = new CompanionKillTracker();
        t.record("zombie");
        t.record("skeleton");
        assertEquals(2, t.totalKills());
    }

    @Test void unknownMobReturnsZero() {
        assertEquals(0, new CompanionKillTracker().getCount("dragon"));
    }

    @Test void uniqueTypesCount() {
        CompanionKillTracker t = new CompanionKillTracker();
        t.record("zombie");
        t.record("skeleton");
        assertEquals(2, t.uniqueTypes());
    }

    @Test void nullIgnored() {
        CompanionKillTracker t = new CompanionKillTracker();
        t.record(null);
        assertEquals(0, t.totalKills());
    }
}
