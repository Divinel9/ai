package dev.aicompanion.mod.ai.personality;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class PersonalityRelationshipModifierTest {
    @Test void loyalModifier() { assertEquals(15, new PersonalityRelationshipModifier().applyModifier(PersonalityType.LOYAL, 10)); }
    @Test void cautiousModifier() { assertEquals(7, new PersonalityRelationshipModifier().applyModifier(PersonalityType.CAUTIOUS, 10)); }
    @Test void braveModifier() { assertEquals(10, new PersonalityRelationshipModifier().applyModifier(PersonalityType.BRAVE, 10)); }
    @Test void testLoyalTrustGain() { assertEquals(1.5D, new PersonalityRelationshipModifier().getTrustGainMultiplier(PersonalityType.LOYAL)); }
}
