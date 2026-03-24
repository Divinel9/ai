package dev.aicompanion.mod.ai.personality;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

final class PersonalityIdleBehaviorTest {
    @Test void curiousPrefersExplore() { PersonalityIdleBehavior b = new PersonalityIdleBehavior(); int explore=0; int wait=0; Random r = new Random(0L); for(int i=0;i<1000;i++){String a=b.selectIdleAction(PersonalityType.CURIOUS,r); if(a.equals("idle:explore")) explore++; if(a.equals("idle:wait")) wait++;} assertTrue(explore > wait); }
    @Test void cautiousPrefersWait() { PersonalityIdleBehavior b = new PersonalityIdleBehavior(); int wait=0; int explore=0; Random r = new Random(0L); for(int i=0;i<1000;i++){String a=b.selectIdleAction(PersonalityType.CAUTIOUS,r); if(a.equals("idle:wait")) wait++; if(a.equals("idle:explore")) explore++;} assertTrue(wait > explore); }
    @Test void weightsSumToOne() { Map<String,Double> weights = new PersonalityIdleBehavior().getIdleWeights(PersonalityType.LOYAL); assertEquals(1.0D, weights.values().stream().mapToDouble(Double::doubleValue).sum(), 1.0e-9); }
    @Test void testBraveScanFrequency() { assertEquals(2.0D, new PersonalityIdleBehavior().getHostileScanFrequency(PersonalityType.BRAVE)); }
    @Test void testCautiousPlayerDistance() { assertEquals(8.0D, new PersonalityIdleBehavior().getMaxPlayerDistance(PersonalityType.CAUTIOUS)); }
    @Test void testCautiousNewAreaPause() { assertEquals(30, new PersonalityIdleBehavior().getNewAreaPauseTicks(PersonalityType.CAUTIOUS)); }
    @Test void testCuriousWanderFrequency() { assertEquals(2.0D, new PersonalityIdleBehavior().getWanderFrequencyMultiplier(PersonalityType.CURIOUS)); }
    @Test void testCuriousWanderRadius() { assertEquals(1.5D, new PersonalityIdleBehavior().getWanderRadiusMultiplier(PersonalityType.CURIOUS)); }
    @Test void testCuriousApproachNew() { assertTrue(new PersonalityIdleBehavior().shouldApproachNewEntity(PersonalityType.CURIOUS)); }
    @Test void testLoyalFollowDistance() { assertEquals(5.0D, new PersonalityIdleBehavior().getFollowDistance(PersonalityType.LOYAL)); }
    @Test void testPreferredAction() {
        PersonalityIdleBehavior idle = new PersonalityIdleBehavior();
        assertEquals(PersonalityIdleBehavior.PreferredAction.EXPLORE, idle.getPreferredAction(PersonalityType.CURIOUS));
        assertEquals(PersonalityIdleBehavior.PreferredAction.COMBAT, idle.getPreferredAction(PersonalityType.BRAVE));
    }
    @Test void testFatigueResistance() {
        PersonalityIdleBehavior idle = new PersonalityIdleBehavior();
        assertEquals(700L, idle.getFatigueResistanceTicks(PersonalityType.BRAVE));
        assertEquals(500L, idle.getFatigueResistanceTicks(PersonalityType.CAUTIOUS));
    }
}
