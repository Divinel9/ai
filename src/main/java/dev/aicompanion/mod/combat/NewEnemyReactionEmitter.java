package dev.aicompanion.mod.combat;

import java.util.Set;

public final class NewEnemyReactionEmitter {
    static final String NEW_ENEMY_CODE = "combat.new_enemy";
    static final String NEW_ENEMY_CURIOUS_CODE = "combat.new_enemy_curious";
    private static final float HIGH_CONFIDENCE_THRESHOLD = 0.7F;
    private static final String NEW_ENEMY_HESITANT_CODE = "combat.new_enemy_hesitant";
    private static final String NEW_ENEMY_CONFIDENT_CODE = "combat.new_enemy_confident";

    public boolean isNewEnemy(String targetTypeKey, Set<String> encounteredTypes) {
        return targetTypeKey != null && !targetTypeKey.isBlank() && (encounteredTypes == null || !encounteredTypes.contains(targetTypeKey));
    }

    public String emitNewEnemyCode(String targetTypeKey, String personality) {
        String mode = "CURIOUS".equals(personality) ? "curious" : "cautious";
        return "combat:new_enemy:" + mode + ":" + targetTypeKey;
    }

    public void registerEncounter(String targetTypeKey, Set<String> encounteredTypes) {
        if (targetTypeKey != null && encounteredTypes != null) {
            encounteredTypes.add(targetTypeKey);
        }
    }

    public String emitNewEnemyReaction(String enemyType, boolean firstEverEncounter) {
        return (firstEverEncounter ? NEW_ENEMY_CURIOUS_CODE : NEW_ENEMY_CODE) + ":" + (enemyType == null ? "unknown" : enemyType);
    }

    public String emitReaction(String enemyType, boolean firstEncounter, float confidence) {
        String normalizedEnemy = enemyType == null || enemyType.isBlank() ? "unknown" : enemyType;
        if (firstEncounter) {
            return NEW_ENEMY_HESITANT_CODE + ":" + normalizedEnemy;
        }
        if (confidence >= HIGH_CONFIDENCE_THRESHOLD) {
            return NEW_ENEMY_CONFIDENT_CODE + ":" + normalizedEnemy;
        }
        return NEW_ENEMY_CODE + ":" + normalizedEnemy;
    }
}
