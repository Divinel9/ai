package dev.aicompanion.mod.ai.personality;

import java.util.EnumMap;
import java.util.Map;

public final class PersonalityTraitScorer {
    public TraitScores score(int combatExperience, int exploreExperience, int commandExperience) {
        Map<PersonalityType, Integer> scores = new EnumMap<>(PersonalityType.class);
        scores.put(PersonalityType.BRAVE, Math.max(0, combatExperience));
        scores.put(PersonalityType.CURIOUS, Math.max(0, exploreExperience));
        scores.put(PersonalityType.LOYAL, Math.max(0, commandExperience));
        scores.put(PersonalityType.CAUTIOUS, Math.max(0, (combatExperience + commandExperience) / 2 - exploreExperience / 4));
        PersonalityType dominant = scores.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse(PersonalityType.CURIOUS);
        return new TraitScores(Map.copyOf(scores), dominant);
    }

    public record TraitScores(Map<PersonalityType, Integer> scores, PersonalityType dominant) {
    }
}
