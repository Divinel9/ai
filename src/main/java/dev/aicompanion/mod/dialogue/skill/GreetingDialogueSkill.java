package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.dialogue.skill.SkillResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Locale;

public final class GreetingDialogueSkill extends AbstractSkill {
    public GreetingDialogueSkill() {
        super("greeting_dialogue", "skill:dialogue:greeting", SkillCategory.DIALOGUE, 1);
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        long startedAt = startedAt();
        long time = companion.getWorld().getTimeOfDay();
        String relationship = companion.getRelationshipState().relationshipLevel();
        String key = time < 4000L ? "greeting_morning" : time < 12000L ? "greeting_general" : "greeting_return";
        emitDialogue(companion, key, "dialogue:skill:greeting:" + relationship.toLowerCase(Locale.ROOT));
        return output("dialogue:skill:greeting", startedAt, mapOutput("relationship", relationship, "time", time));
    }
}
