package dev.aicompanion.mod.combat.skill;

import dev.aicompanion.mod.dialogue.skill.CompositeSkill;
import dev.aicompanion.mod.dialogue.skill.Skill;
import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import java.util.List;

public final class CombatComboSkill extends CompositeSkill {
    public static final int COMBO_INTERVAL_TICKS = 10;

    public CombatComboSkill() {
        super(
            "combat_combo",
            "skill:combat:combo",
            SkillCategory.COMBAT,
            1,
            ExecutionMode.SEQUENTIAL,
            List.<Skill>of(new DefensiveRetreatSkill(), new CreeperCombatSkill())
        );
    }

    @Override
    public long cooldownTicks() {
        return COMBO_INTERVAL_TICKS;
    }
}
