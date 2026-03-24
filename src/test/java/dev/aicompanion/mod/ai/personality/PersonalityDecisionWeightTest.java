package dev.aicompanion.mod.ai.personality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PersonalityDecisionWeightTest {
    @Test
    void boostsBraveRiskTaking() {
        PersonalityDecisionWeight weight = new PersonalityDecisionWeight();
        assertTrue(weight.weigh("engage", PersonalityType.BRAVE, 0.8D, 0.1D).score() > 0.8D);
    }
}
