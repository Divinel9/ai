package dev.aicompanion.mod.ai.personality;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class PersonalityTraitScorerTest {
    @Test
    void findsBraveAsDominantTrait() {
        PersonalityTraitScorer scorer = new PersonalityTraitScorer();
        assertEquals(PersonalityType.BRAVE, scorer.score(10, 2, 1).dominant());
    }
}
