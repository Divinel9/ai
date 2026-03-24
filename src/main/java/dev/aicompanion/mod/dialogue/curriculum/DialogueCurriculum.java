package dev.aicompanion.mod.dialogue.curriculum;

import dev.aicompanion.mod.dialogue.skill.SkillLibrary;
import java.util.List;

public final class DialogueCurriculum {
    public static final double BASIC_DIALOGUE_PASS_RATE = 0.6D;
    public static final RelationshipLevel HUMOR_MIN_RELATIONSHIP = RelationshipLevel.FRIENDLY;
    public static final int RESPONSE_ANALYSIS_WINDOW = 20;

    public LearningObjective nextObjective(SkillLibrary library, String relationshipCode) {
        if (!basicPassed(library)) {
            return new LearningObjective("greeting_dialogue", dev.aicompanion.mod.dialogue.skill.SkillCategory.DIALOGUE, SkillLevel.Level.BEGINNER, List.of(), 3);
        }
        if (emotionalStageNeeded(library)) {
            return new LearningObjective("comfort_dialogue", dev.aicompanion.mod.dialogue.skill.SkillCategory.DIALOGUE, SkillLevel.Level.INTERMEDIATE, List.of("greeting_dialogue", "status_report_dialogue"), 4);
        }
        if (RelationshipLevel.fromCode(relationshipCode).ordinal() >= HUMOR_MIN_RELATIONSHIP.ordinal() && library.getSuccessRate("humor_dialogue") < BASIC_DIALOGUE_PASS_RATE) {
            return new LearningObjective("humor_dialogue", dev.aicompanion.mod.dialogue.skill.SkillCategory.DIALOGUE, SkillLevel.Level.INTERMEDIATE, List.of("comfort_dialogue"), 5);
        }
        if (library.getSuccessRate("memory_reference_dialogue") < BASIC_DIALOGUE_PASS_RATE) {
            return new LearningObjective("memory_reference_dialogue", dev.aicompanion.mod.dialogue.skill.SkillCategory.DIALOGUE, SkillLevel.Level.ADVANCED, List.of("comfort_dialogue"), 5);
        }
        return new LearningObjective("status_report_dialogue", dev.aicompanion.mod.dialogue.skill.SkillCategory.DIALOGUE, SkillLevel.Level.ADVANCED, List.of("memory_reference_dialogue"), 3);
    }

    public boolean basicPassed(SkillLibrary library) {
        return library.getSuccessRate("greeting_dialogue") >= BASIC_DIALOGUE_PASS_RATE
            && library.getSuccessRate("status_report_dialogue") >= BASIC_DIALOGUE_PASS_RATE
            && library.getSuccessRate("danger_warning_dialogue") >= BASIC_DIALOGUE_PASS_RATE
            && library.getSuccessRate("discovery_dialogue") >= BASIC_DIALOGUE_PASS_RATE;
    }

    public boolean emotionalStageNeeded(SkillLibrary library) {
        return library.getSuccessRate("comfort_dialogue") < BASIC_DIALOGUE_PASS_RATE;
    }

    public boolean memoryStageNeeded(SkillLibrary library) {
        return library.getSuccessRate("memory_reference_dialogue") < BASIC_DIALOGUE_PASS_RATE;
    }

    public double preferredDialogueFrequency(int responseCount) {
        int safeResponses = Math.max(0, responseCount);
        if (safeResponses >= RESPONSE_ANALYSIS_WINDOW) {
            return 1.2D;
        }
        if (safeResponses <= RESPONSE_ANALYSIS_WINDOW / 4) {
            return 0.6D;
        }
        return 1.0D;
    }
}
