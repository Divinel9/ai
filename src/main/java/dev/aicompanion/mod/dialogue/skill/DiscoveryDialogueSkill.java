package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.entity.CompanionEntity;

public final class DiscoveryDialogueSkill extends AbstractSkill {
    public DiscoveryDialogueSkill() {
        super("discovery_dialogue", "skill:dialogue:discovery", SkillCategory.DIALOGUE, 1);
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        long startedAt = startedAt();
        companion.getEmotionController().requestTransition(EmotionState.EXCITED, "skill.discovery", companion.getWorld().getTime());
        emitDialogue(companion, "proactive_rare_item", "dialogue:skill:discovery");
        return output("dialogue:skill:discovery", startedAt, mapOutput("emotion", EmotionState.EXCITED.name().toLowerCase(java.util.Locale.ROOT)));
    }
}
