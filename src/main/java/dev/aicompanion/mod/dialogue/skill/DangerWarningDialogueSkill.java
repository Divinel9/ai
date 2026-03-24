package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.mob.HostileEntity;

public final class DangerWarningDialogueSkill extends AbstractSkill {
    public static final int THREAT_LEVELS = 3;

    public DangerWarningDialogueSkill() {
        super("danger_warning_dialogue", "skill:dialogue:danger_warning", SkillCategory.DIALOGUE, 1);
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        long startedAt = startedAt();
        int nearbyHostiles = companion.getWorld().getEntitiesByClass(HostileEntity.class, companion.getBoundingBox().expand(12.0D), hostile -> hostile.isAlive()).size();
        int threatLevel = Math.min(THREAT_LEVELS, Math.max(1, nearbyHostiles >= 5 ? 3 : nearbyHostiles >= 2 ? 2 : 1));
        String key = threatLevel >= 3 ? "proactive.danger_zone" : "proactive.enemy_warning";
        emitDialogue(companion, key, "dialogue:skill:danger_warning:level=" + threatLevel);
        return output("dialogue:skill:danger_warning", startedAt, mapOutput("threat_level", threatLevel, "hostiles", nearbyHostiles));
    }
}
