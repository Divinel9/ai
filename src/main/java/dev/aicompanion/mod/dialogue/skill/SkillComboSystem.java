package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.memory.SkillExperienceSystem;
import java.util.ArrayList;
import java.util.List;

public final class SkillComboSystem {
    public static final int COMBO_MIN_LEVEL = 10;
    public static final float COMBO_BONUS_MULTIPLIER = 1.25F;

    private String lastStatus = "skill.combo:idle";

    public List<SkillCombo> getActiveComboList(SkillExperienceSystem xpSystem) {
        List<SkillCombo> active = new ArrayList<>();
        try {
            if (xpSystem == null) {
                return active;
            }
            for (SkillCombo combo : ALL_COMBOS) {
                if (isComboActive(combo, xpSystem)) {
                    active.add(combo);
                }
            }
            this.lastStatus = "skill.combo:active=" + active.size();
        } catch (Exception e) {
            this.lastStatus = "skill.combo:error=" + e.getMessage();
        }
        return active;
    }

    public boolean isComboActive(SkillCombo combo, SkillExperienceSystem xpSystem) {
        try {
            if (combo == null || xpSystem == null) {
                return false;
            }
            SkillExperienceSystem.SkillType typeA = resolveType(combo.skillA);
            SkillExperienceSystem.SkillType typeB = resolveType(combo.skillB);
            if (typeA == null || typeB == null) {
                return false;
            }
            return xpSystem.getLevel(typeA) >= COMBO_MIN_LEVEL
                && xpSystem.getLevel(typeB) >= COMBO_MIN_LEVEL;
        } catch (Exception e) {
            return false;
        }
    }

    public float getTaskEfficiencyBonus(String taskType, SkillExperienceSystem xpSystem) {
        try {
            if (taskType == null || xpSystem == null) {
                return 1.0F;
            }
            float bonus = 1.0F;
            for (SkillCombo combo : ALL_COMBOS) {
                if (isComboActive(combo, xpSystem) && combo.appliesTo(taskType)) {
                    bonus *= COMBO_BONUS_MULTIPLIER;
                }
            }
            this.lastStatus = "skill.combo:bonus=" + String.format("%.2f", bonus) + ":task=" + taskType;
            return bonus;
        } catch (Exception e) {
            this.lastStatus = "skill.combo:bonus_error=" + e.getMessage();
            return 1.0F;
        }
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    private static SkillExperienceSystem.SkillType resolveType(String code) {
        for (SkillExperienceSystem.SkillType type : SkillExperienceSystem.SkillType.values()) {
            if (type.code().equals(code)) {
                return type;
            }
        }
        return null;
    }

    public record SkillCombo(
        String name,
        String skillA,
        String skillB,
        String description,
        String bonusEffect,
        String[] applicableTasks
    ) {
        public boolean appliesTo(String taskType) {
            if (taskType == null || this.applicableTasks == null) {
                return false;
            }
            for (String task : this.applicableTasks) {
                if (task.equalsIgnoreCase(taskType)) {
                    return true;
                }
            }
            return false;
        }
    }

    private static final List<SkillCombo> ALL_COMBOS = List.of(
        new SkillCombo(
            "Armed Miner",
            "mining", "combat",
            "Fight while mining",
            "Can defend during mining tasks",
            new String[]{"mining", "gather", "cave_exploration"}
        ),
        new SkillCombo(
            "Chef",
            "farming", "crafting",
            "Auto cook harvests",
            "Automatically cooks harvested crops",
            new String[]{"farming", "harvest", "cooking"}
        ),
        new SkillCombo(
            "Battle Medic",
            "combat", "crafting",
            "Heal during fights",
            "Uses potions and food during combat",
            new String[]{"combat", "fighting", "defense"}
        ),
        new SkillCombo(
            "Explorer Scout",
            "exploration", "combat",
            "Safe exploration",
            "Better threat awareness while exploring",
            new String[]{"exploration", "exploring", "scouting"}
        ),
        new SkillCombo(
            "Trade Master",
            "trading", "farming",
            "Better emerald income",
            "Produces optimal trade goods",
            new String[]{"trading", "farming", "selling"}
        ),
        new SkillCombo(
            "Architect",
            "building", "mining",
            "Efficient construction",
            "Gathers materials and builds faster",
            new String[]{"building", "construction", "mining"}
        )
    );
}
