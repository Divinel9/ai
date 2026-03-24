package dev.aicompanion.mod.ai.personality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PersonalityCompatibilityTest {
    @Test
    void ratesExploreBehaviorHighlyForCuriousType() {
        PersonalityCompatibility compatibility = new PersonalityCompatibility();
        assertTrue(compatibility.compare(PersonalityType.CURIOUS, "explore", SocialStyle.ADAPTIVE).score() > 0.8D);
    }
}
