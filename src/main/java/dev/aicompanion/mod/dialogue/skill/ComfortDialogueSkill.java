package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.entity.CompanionEntity;

public final class ComfortDialogueSkill extends AbstractSkill {
    public ComfortDialogueSkill() {
        super("comfort_dialogue", "skill:dialogue:comfort", SkillCategory.DIALOGUE, 1);
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        long startedAt = startedAt();
        companion.getEmotionController().requestTransition(EmotionState.SAD, "skill.comfort", companion.getWorld().getTime());
        emitDialogue(companion, "proactive_post_combat", "dialogue:skill:comfort");
        return output("dialogue:skill:comfort", startedAt, mapOutput("emotion", EmotionState.SAD.name().toLowerCase(java.util.Locale.ROOT)));
    }
}
