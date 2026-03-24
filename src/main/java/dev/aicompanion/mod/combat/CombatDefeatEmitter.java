package dev.aicompanion.mod.combat;

public final class CombatDefeatEmitter {
    static final String DEFEAT_CODE = "combat.defeat";
    static final String DEFEAT_REVENGE_CODE = "combat.defeat_revenge";
    private static final String DEFEAT_RETREAT_CODE = "combat.defeat_retreat";
    private static final String DEFEAT_OVERWHELMED_CODE = "combat.defeat_overwhelmed";
    private static final String DEFEAT_DEATH_CODE = "combat.defeat_death";
    private static final int LONG_FIGHT_TICKS = 600;
    private static final float ZERO_HEALTH = 0.0F;
    private static final float RETREAT_HEALTH_THRESHOLD = 0.15F;

    public String emitDefeatCode(String abandonReason) {
        return "combat:dialogue:defeat:" + abandonReason;
    }

    public boolean isValidReason(String reason) {
        return "overwhelming".equals(reason) || "low_health".equals(reason) || "too_far".equals(reason);
    }

    public String emitDefeatStatus(String causeEntity) {
        return (causeEntity == null || causeEntity.isBlank() ? DEFEAT_CODE : DEFEAT_REVENGE_CODE) + ":" + (causeEntity == null ? "unknown" : causeEntity);
    }

    public String emitDefeat(String enemyType, float healthRemaining, int fightDurationTicks) {
        String normalizedEnemy = normalizeEnemy(enemyType);
        if (healthRemaining <= ZERO_HEALTH) {
            return DEFEAT_DEATH_CODE + ":" + normalizedEnemy;
        }
        if (fightDurationTicks >= LONG_FIGHT_TICKS) {
            return DEFEAT_OVERWHELMED_CODE + ":" + normalizedEnemy;
        }
        if (healthRemaining <= RETREAT_HEALTH_THRESHOLD) {
            return DEFEAT_RETREAT_CODE + ":" + normalizedEnemy;
        }
        return DEFEAT_CODE + ":" + normalizedEnemy;
    }

    private String normalizeEnemy(String enemyType) {
        return enemyType == null || enemyType.isBlank() ? "unknown" : enemyType;
    }
}
