package dev.aicompanion.mod.entity;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class CompanionDamageTrackerTest {
    @Test void recordAndRetrieve() {
        CompanionDamageTracker t = new CompanionDamageTracker();
        t.record("zombie", 4.0F, 100L);
        assertEquals(1, t.size());
    }

    @Test void limitToFive() {
        CompanionDamageTracker t = new CompanionDamageTracker();
        for (int i = 0; i < 8; i++) t.record("mob" + i, 1.0F, i);
        assertEquals(5, t.size());
    }

    @Test void totalDamageSum() {
        CompanionDamageTracker t = new CompanionDamageTracker();
        t.record("a", 3.0F, 0L);
        t.record("b", 2.0F, 1L);
        assertEquals(5.0F, t.totalDamage(), 0.001F);
    }

    @Test void clearWorks() {
        CompanionDamageTracker t = new CompanionDamageTracker();
        t.record("x", 1.0F, 0L);
        t.clear();
        assertEquals(0, t.size());
    }

    @Test void maxRecordsIsFive() {
        assertEquals(5, CompanionDamageTracker.maxRecords());
    }
}
