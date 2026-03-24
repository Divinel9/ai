package dev.aicompanion.mod.combat.skill;

import dev.aicompanion.mod.dialogue.skill.Skill;
import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import dev.aicompanion.mod.dialogue.skill.SkillLibrary;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.mob.ZombieEntity;

public final class CombatSkillSelector {
    public Skill selectFor(SkillLibrary library, HostileEntity hostile) {
        SkillLibrary effectiveLibrary = library == null ? SkillLibrary.getInstance() : library;
        if (hostile instanceof CreeperEntity) {
            return effectiveLibrary.getSkill("creeper_combat").orElse(null);
        }
        if (hostile instanceof SkeletonEntity) {
            return effectiveLibrary.getSkill("skeleton_combat").orElse(null);
        }
        if (hostile instanceof ZombieEntity) {
            return effectiveLibrary.getSkill("zombie_combat").orElse(null);
        }
        if (hostile instanceof SpiderEntity) {
            return effectiveLibrary.getSkill("spider_combat").orElse(null);
        }
        if (hostile instanceof EndermanEntity) {
            return effectiveLibrary.getSkill("enderman_combat").orElse(null);
        }
        if (hostile instanceof WardenEntity) {
            return effectiveLibrary.getSkill("warden_boss").orElse(null);
        }
        return effectiveLibrary.searchSkillsByCategory(SkillCategory.COMBAT).stream().findFirst().orElse(null);
    }

    public Skill selectFor(HostileEntity hostile) {
        return selectFor(SkillLibrary.getInstance(), hostile);
    }
}
