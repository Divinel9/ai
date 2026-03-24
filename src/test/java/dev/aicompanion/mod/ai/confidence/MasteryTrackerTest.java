package dev.aicompanion.mod.ai.confidence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class MasteryTrackerTest {
    @Test void testRecordAction() {
        MasteryTracker tracker = new MasteryTracker();
        for (int i = 0; i < 5; i++) tracker.recordAction("mining");
        assertEquals(5, tracker.getExperience("mining"));
    }

    @Test void levelsAdvanceWithExperience() {
        MasteryTracker tracker = new MasteryTracker();
        for (int i = 0; i < 10; i++) tracker.recordAction("mining");
        assertEquals(MasteryTracker.MasteryLevel.APPRENTICE, tracker.getLevel("mining"));
        for (int i = 0; i < 40; i++) tracker.recordAction("mining");
        assertEquals(MasteryTracker.MasteryLevel.SKILLED, tracker.getLevel("mining"));
    }

    @Test void noviceIsDefaultLevel() {
        assertEquals(MasteryTracker.MasteryLevel.NOVICE, new MasteryTracker().getLevel("combat"));
    }

    @Test void mistakeRateDropsWithMastery() {
        MasteryMistakeReduction reduction = new MasteryMistakeReduction();
        assertEquals(0.02D, reduction.getAdjustedMistakeRate(0.02D, 0), 1.0E-9D);
        assertEquals(0.01D, reduction.getAdjustedMistakeRate(0.02D, 10), 1.0E-9D);
        assertTrue(reduction.getAdjustedMistakeRate(0.02D, 100) >= 0.002D);
    }

    @Test void testMasteryLevel() {
        MasteryTracker tracker = new MasteryTracker();
        assertEquals("NOVICE", tracker.getMasteryLevel(3));
        assertEquals("INTERMEDIATE", tracker.getMasteryLevel(10));
        assertEquals("SKILLED", tracker.getMasteryLevel(20));
    }

    @Test void testMasteryReduction() {
        assertEquals(0.5D, new MasteryMistakeReduction().getMistakeMultiplier(12), 1.0E-9D);
    }

    @Test void testMasteryStatus() {
        assertEquals("mastery:mining=12", new MasteryStatusEmitter().emitMasteryStatus("mining", 12));
    }

    @Test void testProgressReport() {
        assertEquals("mining:mastery=12:level=skilled", new MasteryStatusEmitter().emitProgressReport("mining", 12, "SKILLED"));
    }

    @Test void testMasteryNbtRoundTrip() {
        MasteryTracker tracker = new MasteryTracker();
        for (int i = 0; i < 3; i++) tracker.recordAction("mining");
        ConfidenceNbtSerializer serializer = new ConfidenceNbtSerializer();
        net.minecraft.nbt.NbtCompound nbt = new net.minecraft.nbt.NbtCompound();
        serializer.writeMasteryNbt(nbt, tracker);
        MasteryTracker restored = new MasteryTracker();
        serializer.readMasteryNbt(nbt, restored);
        assertEquals(3, restored.getExperience("mining"));
    }
}
