package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

import java.util.LinkedHashSet;
import java.util.Set;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Announces achievements: companion's own achievements (100 kills, etc.),
 * player achievement detection, celebratory messages.
 */
public final class AchievementAnnouncer {
    private static final int ANNOUNCE_COOLDOWN = 400;

    private final Set<String> announced = new LinkedHashSet<>();
    private int killCount;
    private int blocksPlaced;
    private int itemsCrafted;
    private int cooldown;

    public String onKill(CompanionEntity companion) {
        try {
            killCount++;
            return checkKillMilestone(companion);
        } catch (Exception e) {
            return "achievement:error:" + e.getMessage();
        }
    }

    public String onBlockPlaced(CompanionEntity companion) {
        try {
            blocksPlaced++;
            return checkBlockMilestone(companion);
        } catch (Exception e) {
            return "achievement:error:" + e.getMessage();
        }
    }

    public String onItemCrafted(CompanionEntity companion) {
        try {
            itemsCrafted++;
            return checkCraftMilestone(companion);
        } catch (Exception e) {
            return "achievement:error:" + e.getMessage();
        }
    }

    public String announcePlayerAchievement(CompanionEntity companion, String achievementId) {
        try {
            if (companion == null || achievementId == null) return "achievement:error:invalid";
            if (cooldown > 0) return "achievement:cooldown:" + cooldown;
            String key = "player:" + achievementId;
            if (announced.contains(key)) return "achievement:already:" + key;
            announced.add(key);
            cooldown = ANNOUNCE_COOLDOWN;
            companion.getBehaviorSettings().setLastWorkCycleSummary("achievement:player:" + achievementId);
            return "achievement:announced:player:" + achievementId;
        } catch (Exception e) {
            return "achievement:error:" + e.getMessage();
        }
    }

    public void tick() {
        try {
            if (cooldown > 0) cooldown--;
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[AchievementAnnouncer] Swallowed exception", ignored);
        }
    }

    public String statusCode() {
        return "achievement:kills=" + killCount + ":blocks=" + blocksPlaced
            + ":crafted=" + itemsCrafted + ":announced=" + announced.size();
    }

    private String checkKillMilestone(CompanionEntity companion) {
        int[] milestones = {10, 50, 100, 500, 1000};
        for (int m : milestones) {
            if (killCount == m) {
                String key = "kills_" + m;
                if (!announced.contains(key)) {
                    announced.add(key);
                    if (companion != null) {
                        companion.getBehaviorSettings().setLastWorkCycleSummary("achievement:kills:" + m);
                    }
                    return "achievement:kills:" + m;
                }
            }
        }
        return "achievement:none";
    }

    private String checkBlockMilestone(CompanionEntity companion) {
        int[] milestones = {100, 500, 1000, 5000};
        for (int m : milestones) {
            if (blocksPlaced == m) {
                String key = "blocks_" + m;
                if (!announced.contains(key)) {
                    announced.add(key);
                    if (companion != null) {
                        companion.getBehaviorSettings().setLastWorkCycleSummary("achievement:blocks:" + m);
                    }
                    return "achievement:blocks:" + m;
                }
            }
        }
        return "achievement:none";
    }

    private String checkCraftMilestone(CompanionEntity companion) {
        int[] milestones = {50, 100, 500};
        for (int m : milestones) {
            if (itemsCrafted == m) {
                String key = "crafted_" + m;
                if (!announced.contains(key)) {
                    announced.add(key);
                    if (companion != null) {
                        companion.getBehaviorSettings().setLastWorkCycleSummary("achievement:crafted:" + m);
                    }
                    return "achievement:crafted:" + m;
                }
            }
        }
        return "achievement:none";
    }
}
