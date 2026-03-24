package dev.aicompanion.mod.ai.confidence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class ConfidenceBehaviorTest {
    @Test void testHighConfidenceSpeed() {
        assertEquals(0.7D, new ConfidenceBehaviorModifier().getActionDelayMultiplier(0.8D), 1.0E-9D);
    }

    @Test void delayMultiplierFollowsConfidenceCurve() {
        ConfidenceBehaviorModifier modifier = new ConfidenceBehaviorModifier();
        assertEquals(0.8D, modifier.getDelayMultiplier(1.0D), 1.0E-9D);
        assertEquals(1.2D, modifier.getDelayMultiplier(0.0D), 1.0E-9D);
        assertEquals(1.0D, modifier.getDelayMultiplier(0.5D), 1.0E-9D);
    }

    @Test void combatDecisionUsesConfidenceBuckets() {
        ConfidenceCombatDecision decision = new ConfidenceCombatDecision();
        assertTrue(decision.shouldEngage(0.8D, 3));
        assertFalse(decision.shouldEngage(0.2D, 2));
        assertTrue(decision.shouldEngage(0.5D, 2));
    }

    @Test void testLowConfidenceAsk() {
        assertTrue(new ConfidenceAskRate().shouldAskConfirmation(0.2D));
    }

    @Test void confidenceSerializerClampsAndDefaults() {
        ConfidenceNbtSerializer serializer = new ConfidenceNbtSerializer();
        NbtCompound nbt = new NbtCompound();
        assertEquals(0.5D, serializer.readNbt(nbt), 1.0E-9D);
        serializer.writeNbt(nbt, 1.7D);
        assertEquals(1.0D, serializer.readNbt(nbt), 1.0E-9D);
    }

    @Test void testNbtRoundTrip() {
        ConfidenceTracker tracker = new ConfidenceTracker();
        tracker.recordSuccess();
        ConfidenceNbtSerializer serializer = new ConfidenceNbtSerializer();
        NbtCompound nbt = new NbtCompound();
        serializer.writeNbt(nbt, tracker);
        ConfidenceTracker restored = new ConfidenceTracker();
        serializer.readNbt(nbt, restored);
        assertEquals(tracker.getConfidence(), restored.getConfidence(), 1.0E-9D);
    }

    @Test void testHighConfidenceEngage() {
        assertTrue(new ConfidenceCombatDecision().shouldEngageCombat(0.8D));
    }

    @Test void testSuggestionFrequency() {
        assertEquals(2.0D, new ConfidenceAskRate().getSuggestionFrequency(0.8D), 1.0E-9D);
    }

    @Test void testMasterySpeed() {
        assertEquals(1.3D, new ConfidenceBehaviorModifier().getMasterySpeedMultiplier("SKILLED"), 1.0E-9D);
    }
}
