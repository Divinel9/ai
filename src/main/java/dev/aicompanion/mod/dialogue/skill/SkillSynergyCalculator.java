package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.memory.SkillExperienceSystem;
import java.util.ArrayList;
import java.util.List;

public final class SkillSynergyCalculator {
    public static final int SYNERGY_THRESHOLD = 15;
    public static final float BASE_SYNERGY_BONUS = 0.1F;
    public static final float MAX_SYNERGY_BONUS = 0.5F;

    private String lastStatus = "skill.synergy:idle";

    public float calculateTaskEfficiency(String taskType, SkillExperienceSystem xpSystem) {
        try {
            if (taskType == null || xpSystem == null) {
                return 1.0F;
            }
            float totalBonus = 1.0F;
            for (SynergyRule rule : ALL_SYNERGIES) {
                if (rule.appliesTo(taskType)) {
                    float synergy = computeSynergy(rule, xpSystem);
                    totalBonus += synergy;
                }
            }
            float capped = Math.min(1.0F + MAX_SYNERGY_BONUS, totalBonus);
            this.lastStatus = "skill.synergy:task=" + taskType + ":bonus=" + String.format("%.2f", capped);
            return capped;
        } catch (Exception e) {
            this.lastStatus = "skill.synergy:error=" + e.getMessage();
            return 1.0F;
        }
    }

    public List<SynergyInfo> getActiveSynergies(SkillExperienceSystem xpSystem) {
        List<SynergyInfo> active = new ArrayList<>();
        try {
            if (xpSystem == null) {
                return active;
            }
            for (SynergyRule rule : ALL_SYNERGIES) {
                float synergy = computeSynergy(rule, xpSystem);
                if (synergy > 0.0F) {
                    active.add(new SynergyInfo(
                        rule.name,
                        rule.skillA,
                        rule.skillB,
                        synergy,
                        rule.description
                    ));
                }
            }
            this.lastStatus = "skill.synergy:active=" + active.size();
        } catch (Exception e) {
            this.lastStatus = "skill.synergy:list_error=" + e.getMessage();
        }
        return active;
    }

    public float getSynergyBonus(String skillA, String skillB, SkillExperienceSystem xpSystem) {
        try {
            if (skillA == null || skillB == null || xpSystem == null) {
                return 0.0F;
            }
            SkillExperienceSystem.SkillType typeA = resolveType(skillA);
            SkillExperienceSystem.SkillType typeB = resolveType(skillB);
            if (typeA == null || typeB == null) {
                return 0.0F;
            }
            int levelA = xpSystem.getLevel(typeA);
            int levelB = xpSystem.getLevel(typeB);
            if (levelA < SYNERGY_THRESHOLD || levelB < SYNERGY_THRESHOLD) {
                return 0.0F;
            }
            int combinedExcess = (levelA - SYNERGY_THRESHOLD) + (levelB - SYNERGY_THRESHOLD);
            return Math.min(MAX_SYNERGY_BONUS, BASE_SYNERGY_BONUS * (1 + combinedExcess * 0.02F));
        } catch (Exception e) {
            return 0.0F;
        }
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    private float computeSynergy(SynergyRule rule, SkillExperienceSystem xpSystem) {
        SkillExperienceSystem.SkillType typeA = resolveType(rule.skillA);
        SkillExperienceSystem.SkillType typeB = resolveType(rule.skillB);
        if (typeA == null || typeB == null) {
            return 0.0F;
        }
        int levelA = xpSystem.getLevel(typeA);
        int levelB = xpSystem.getLevel(typeB);
        if (levelA < SYNERGY_THRESHOLD || levelB < SYNERGY_THRESHOLD) {
            return 0.0F;
        }
        int combinedExcess = (levelA - SYNERGY_THRESHOLD) + (levelB - SYNERGY_THRESHOLD);
        return Math.min(MAX_SYNERGY_BONUS, BASE_SYNERGY_BONUS * (1 + combinedExcess * 0.02F));
    }

    private static SkillExperienceSystem.SkillType resolveType(String code) {
        for (SkillExperienceSystem.SkillType type : SkillExperienceSystem.SkillType.values()) {
            if (type.code().equals(code)) {
                return type;
            }
        }
        return null;
    }

    public record SynergyInfo(
        String name,
        String skillA,
        String skillB,
        float bonus,
        String description
    ) {}

    private record SynergyRule(
        String name,
        String skillA,
        String skillB,
        String description,
        String[] applicableTasks
    ) {
        boolean appliesTo(String taskType) {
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

    private static final List<SynergyRule> ALL_SYNERGIES = List.of(
        new SynergyRule(
            "Cave Clearer",
            "combat", "mining",
            "Better cave clearing efficiency",
            new String[]{"mining", "cave_exploration", "gather"}
        ),
        new SynergyRule(
            "Emerald Farmer",
            "farming", "trading",
            "Better emerald income from crops",
            new String[]{"trading", "farming", "selling"}
        ),
        new SynergyRule(
            "Fortress Builder",
            "building", "combat",
            "Better defensive structures",
            new String[]{"building", "defense", "fortification"}
        ),
        new SynergyRule(
            "Resource Master",
            "mining", "crafting",
            "More efficient resource processing",
            new String[]{"crafting", "mining", "smelting"}
        ),
        new SynergyRule(
            "Wilderness Expert",
            "exploration", "farming",
            "Better survival in the wild",
            new String[]{"exploration", "survival", "foraging"}
        ),
        new SynergyRule(
            "War Engineer",
            "combat", "crafting",
            "Better combat equipment crafting",
            new String[]{"combat", "crafting", "equipment"}
        )
    );
}
