package dev.aicompanion.mod.dialogue.curriculum;

import dev.aicompanion.mod.dialogue.skill.SkillLibrary;
import java.util.List;

public final class CombatCurriculum {
    private final SkillLevel skillLevel = new SkillLevel();
    private final List<String> path = List.of(
        "zombie_combat",
        "skeleton_combat",
        "spider_combat",
        "creeper_combat",
        "enderman_combat",
        "wither_boss",
        "ender_dragon_boss",
        "warden_boss"
    );

    public LearningObjective nextObjective(SkillLibrary library, WorldState state) {
        for (String skillName : this.path) {
            if (canLearn(skillName, library, state)) {
                return objectiveFor(skillName);
            }
        }
        return objectiveFor("group_combat");
    }

    public boolean canLearn(String skillName, SkillLibrary library, WorldState state) {
        SkillLevel.Level level = this.skillLevel.getLevelFor(skillName, library);
        if (level == SkillLevel.Level.EXPERT) {
            return false;
        }
        if ("skeleton_combat".equals(skillName)) {
            return this.skillLevel.getLevelFor("zombie_combat", library).ordinal() >= SkillLevel.Level.INTERMEDIATE.ordinal();
        }
        if ("creeper_combat".equals(skillName)) {
            return state != null && state.availableResources().containsKey("shield");
        }
        if (skillName.endsWith("_boss")) {
            return bossRequirementsMet(library, state);
        }
        return true;
    }

    public String bossRequirementStatus(SkillLibrary library, WorldState state) {
        if (bossRequirementsMet(library, state)) {
            return "curriculum:combat:boss_ready";
        }
        return "curriculum:combat:boss_requirements_missing";
    }

    public LearningObjective teamCombatObjective() {
        return new LearningObjective("team_combat_support", dev.aicompanion.mod.dialogue.skill.SkillCategory.COMBAT, SkillLevel.Level.ADVANCED, List.of("group_combat"), 4);
    }

    public LearningObjective environmentObjective(WorldState state) {
        String biome = state == null ? "" : state.biome();
        String name = biome.contains("desert") ? "creeper_combat" : biome.contains("nether") ? "wither_boss" : "group_combat";
        return objectiveFor(name);
    }

    public LearningObjective weaponObjective(WorldState state) {
        String equipment = state == null ? "" : state.equipmentTier();
        if (equipment.contains("bow") || equipment.contains("crossbow")) {
            return new LearningObjective("skeleton_combat", dev.aicompanion.mod.dialogue.skill.SkillCategory.COMBAT, SkillLevel.Level.BEGINNER, List.of("zombie_combat"), 3);
        }
        if (equipment.contains("trident")) {
            return new LearningObjective("group_combat", dev.aicompanion.mod.dialogue.skill.SkillCategory.COMBAT, SkillLevel.Level.INTERMEDIATE, List.of("zombie_combat"), 4);
        }
        return objectiveFor("zombie_combat");
    }

    private boolean bossRequirementsMet(SkillLibrary library, WorldState state) {
        return this.skillLevel.getLevelFor("zombie_combat", library).ordinal() >= SkillLevel.Level.ADVANCED.ordinal()
            && this.skillLevel.getLevelFor("skeleton_combat", library).ordinal() >= SkillLevel.Level.ADVANCED.ordinal()
            && this.skillLevel.getLevelFor("spider_combat", library).ordinal() >= SkillLevel.Level.ADVANCED.ordinal()
            && this.skillLevel.getLevelFor("creeper_combat", library).ordinal() >= SkillLevel.Level.ADVANCED.ordinal()
            && state != null
            && (state.equipmentTier().contains("diamond") || state.equipmentTier().contains("netherite"));
    }

    private static LearningObjective objectiveFor(String skillName) {
        return new LearningObjective(skillName, dev.aicompanion.mod.dialogue.skill.SkillCategory.COMBAT, SkillLevel.Level.BEGINNER, List.of(), 3);
    }
}
