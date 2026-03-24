package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.memory.SkillExperienceSystem;
import dev.aicompanion.mod.memory.SkillMasteryTracker;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SkillTreeRenderer {
    private static final Map<String, List<SkillDependency>> DEPENDENCIES = new LinkedHashMap<>();

    static {
        DEPENDENCIES.put("diamond_mining", List.of(new SkillDependency("mining", 5)));
        DEPENDENCIES.put("nether_combat", List.of(new SkillDependency("combat", 10)));
        DEPENDENCIES.put("auto_farm", List.of(new SkillDependency("farming", 8)));
        DEPENDENCIES.put("advanced_trade", List.of(new SkillDependency("trading", 10)));
        DEPENDENCIES.put("redstone_build", List.of(new SkillDependency("building", 15)));
        DEPENDENCIES.put("cave_exploration", List.of(
            new SkillDependency("mining", 5),
            new SkillDependency("combat", 5)
        ));
        DEPENDENCIES.put("master_craft", List.of(
            new SkillDependency("crafting", 20),
            new SkillDependency("mining", 10)
        ));
    }

    private String lastStatus = "skill.tree:idle";

    public List<SkillNodeData> buildTreeData(SkillExperienceSystem xpSystem, SkillMasteryTracker masteryTracker) {
        List<SkillNodeData> nodes = new ArrayList<>();
        try {
            if (xpSystem == null || masteryTracker == null) {
                return nodes;
            }
            for (SkillExperienceSystem.SkillType type : SkillExperienceSystem.SkillType.values()) {
                int level = xpSystem.getLevel(type);
                int xp = xpSystem.getXp(type);
                int xpRequired = xpSystem.xpForNextLevel(level);
                float progress = xpRequired > 0 ? (float) xp / xpRequired : 0.0F;
                SkillMasteryTracker.MasteryLevel mastery = masteryTracker.getMastery(type);
                String nextUnlock = getNextUnlockPreview(type.code(), level);
                nodes.add(new SkillNodeData(
                    type.code(),
                    level,
                    mastery.code(),
                    progress,
                    true,
                    nextUnlock
                ));
            }
            for (Map.Entry<String, List<SkillDependency>> entry : DEPENDENCIES.entrySet()) {
                boolean unlocked = true;
                for (SkillDependency dep : entry.getValue()) {
                    SkillExperienceSystem.SkillType depType = resolveType(dep.skillCode);
                    if (depType == null || xpSystem.getLevel(depType) < dep.requiredLevel) {
                        unlocked = false;
                        break;
                    }
                }
                String depDescription = entry.getValue().stream()
                    .map(d -> d.skillCode + " Lv." + d.requiredLevel)
                    .reduce((a, b) -> a + " + " + b)
                    .orElse("");
                nodes.add(new SkillNodeData(
                    entry.getKey(),
                    0,
                    unlocked ? "unlocked" : "locked",
                    0.0F,
                    unlocked,
                    unlocked ? "Available!" : "Requires: " + depDescription
                ));
            }
            this.lastStatus = "skill.tree:built:nodes=" + nodes.size();
        } catch (Exception e) {
            this.lastStatus = "skill.tree:error=" + e.getMessage();
        }
        return nodes;
    }

    public boolean isSkillUnlocked(String advancedSkill, SkillExperienceSystem xpSystem) {
        try {
            List<SkillDependency> deps = DEPENDENCIES.get(advancedSkill);
            if (deps == null) {
                return true;
            }
            for (SkillDependency dep : deps) {
                SkillExperienceSystem.SkillType type = resolveType(dep.skillCode);
                if (type == null || xpSystem.getLevel(type) < dep.requiredLevel) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    private static String getNextUnlockPreview(String skillCode, int currentLevel) {
        return switch (skillCode) {
            case "mining" -> currentLevel < 5 ? "Diamond Mining at Lv.5" : currentLevel < 10 ? "Cave Expert at Lv.10" : "Master Miner";
            case "combat" -> currentLevel < 10 ? "Nether Combat at Lv.10" : currentLevel < 25 ? "Boss Fighter at Lv.25" : "Combat Master";
            case "farming" -> currentLevel < 8 ? "Auto Farm at Lv.8" : currentLevel < 20 ? "Crop Master at Lv.20" : "Farm Master";
            case "building" -> currentLevel < 15 ? "Redstone Build at Lv.15" : "Build Master";
            case "trading" -> currentLevel < 10 ? "Advanced Trade at Lv.10" : "Trade Master";
            case "crafting" -> currentLevel < 20 ? "Master Craft at Lv.20" : "Craft Master";
            default -> "Keep leveling up!";
        };
    }

    private static SkillExperienceSystem.SkillType resolveType(String code) {
        for (SkillExperienceSystem.SkillType type : SkillExperienceSystem.SkillType.values()) {
            if (type.code().equals(code)) {
                return type;
            }
        }
        return null;
    }

    public record SkillNodeData(
        String skillCode,
        int level,
        String masteryOrStatus,
        float progressToNext,
        boolean unlocked,
        String nextUnlockPreview
    ) {}

    public record SkillDependency(String skillCode, int requiredLevel) {}
}
