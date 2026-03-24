package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class BiomeExperienceTrackerTest {

    @Test
    void biomeVisitRecordingAccumulatesDuration() {
        BiomeExperienceTracker tracker = new BiomeExperienceTracker();
        tracker.recordBiomeVisit("plains", 1000L);
        tracker.recordBiomeVisit("plains", 23000L);

        assertEquals("env:biome_familiarity:familiar", tracker.getFamiliarity("plains"));
    }

    @Test
    void biomeFamiliarityReachesExpertThreshold() {
        BiomeExperienceTracker tracker = new BiomeExperienceTracker();
        tracker.recordBiomeVisit("jungle", 72000L);

        assertEquals("env:biome_familiarity:expert", tracker.getFamiliarity("jungle"));
    }

    @Test
    void unknownBiomeDefaultsToCautious() {
        assertEquals("env:biome_familiarity:cautious", new BiomeExperienceTracker().getFamiliarity("unknown"));
    }
}
