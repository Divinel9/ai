package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Detects wow moments: first diamond, first boss kill, first house,
 * 1000 blocks mined, max level, rare mob encountered.
 */
public final class WowMomentDetector {
    private static final int BLOCKS_MINED_MILESTONE = 1000;

    private final Set<String> detectedMoments = new LinkedHashSet<>();
    private int blocksMined;

    public String onBlockMined(String blockId) {
        try {
            blocksMined++;
            if (blocksMined == BLOCKS_MINED_MILESTONE && !detectedMoments.contains("blocks_mined_1000")) {
                detectedMoments.add("blocks_mined_1000");
                return "wow:blocks_mined_1000";
            }
            if (blockId != null && blockId.contains("diamond_ore") && !detectedMoments.contains("first_diamond")) {
                detectedMoments.add("first_diamond");
                return "wow:first_diamond";
            }
            return "wow:none";
        } catch (Exception e) {
            return "wow:error:" + e.getMessage();
        }
    }

    public String onBossKilled(String bossType) {
        try {
            String key = "boss_killed:" + bossType;
            if (detectedMoments.contains(key)) return "wow:already:" + key;
            detectedMoments.add(key);
            if (!detectedMoments.contains("first_boss")) {
                detectedMoments.add("first_boss");
                return "wow:first_boss:" + bossType;
            }
            return "wow:boss_killed:" + bossType;
        } catch (Exception e) {
            return "wow:error:" + e.getMessage();
        }
    }

    public String onHouseCompleted() {
        try {
            if (detectedMoments.contains("first_house")) return "wow:already:first_house";
            detectedMoments.add("first_house");
            return "wow:first_house";
        } catch (Exception e) {
            return "wow:error:" + e.getMessage();
        }
    }

    public String onPlayerMaxLevel() {
        try {
            if (detectedMoments.contains("max_level")) return "wow:already:max_level";
            detectedMoments.add("max_level");
            return "wow:max_level";
        } catch (Exception e) {
            return "wow:error:" + e.getMessage();
        }
    }

    public String onRareMobEncountered(String mobType) {
        try {
            String key = "rare_mob:" + mobType;
            if (detectedMoments.contains(key)) return "wow:already:" + key;
            detectedMoments.add(key);
            return "wow:rare_mob:" + mobType;
        } catch (Exception e) {
            return "wow:error:" + e.getMessage();
        }
    }

    public boolean isWowMoment(String result) {
        try {
            return result != null && result.startsWith("wow:") && !result.startsWith("wow:none")
                && !result.startsWith("wow:already") && !result.startsWith("wow:error");
        } catch (Exception e) {
            return false;
        }
    }

    public Set<String> allDetected() {
        return Set.copyOf(detectedMoments);
    }

    public String statusCode() {
        return "wow:detected=" + detectedMoments.size() + ":blocks_mined=" + blocksMined;
    }
}
