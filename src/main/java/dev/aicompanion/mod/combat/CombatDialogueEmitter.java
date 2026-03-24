package dev.aicompanion.mod.combat;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.dialogue.EmotionToneMapper;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;

public final class CombatDialogueEmitter {
    static final String BATTLE_CRY_CODE = "combat.battle_cry";
    static final String BATTLE_CRY_BOSS = "combat.battle_cry_boss";
    static final long BATTLE_CRY_COOLDOWN_TICKS = 600L;
    static final String PAIN_LIGHT_CODE = "combat.pain_light";
    static final String PAIN_HEAVY_CODE = "combat.pain_heavy";
    static final String PAIN_CRITICAL_CODE = "combat.pain_critical";
    static final double HEAVY_DAMAGE_THRESHOLD = 0.2D;
    static final String CLOSE_CALL_CODE = "combat.close_call";
    static final double CLOSE_CALL_THRESHOLD = 0.1D;
    static final String FEAR_LEVEL_1_CODE = "combat.fear_1";
    static final String FEAR_LEVEL_2_CODE = "combat.fear_2";
    static final String FEAR_LEVEL_3_CODE = "combat.fear_3";
    static final double FEAR_LEVEL_1_HP = 0.3D;
    static final double FEAR_LEVEL_2_HP = 0.15D;
    static final double FEAR_LEVEL_3_HP = 0.05D;
    static final String DODGE_SUCCESS_CODE = "combat.dodge_success";
    static final String DODGE_FAIL_CODE = "combat.dodge_fail";
    static final String CRIT_DEAL_CODE = "combat.crit_deal";
    static final String CRIT_RECEIVE_CODE = "combat.crit_receive";
    static final String FRIENDLY_FIRE_CODE = "combat.friendly_fire";
    static final String FRIENDLY_FIRE_FORGIVE_CODE = "combat.ff_forgive";
    static final String POTION_USE_CODE = "combat.potion_use";
    static final String POTION_THANKS_CODE = "combat.potion_thanks";
    static final String TARGET_SWITCH_CODE = "combat.target_switch";
    static final String RETREAT_CODE = "combat.retreat";
    static final String RETREAT_LOW_HP_CODE = "combat.retreat_low_hp";
    static final String RETREAT_OVERWHELMED_CODE = "combat.retreat_overwhelmed";
    static final String RALLY_CALL_CODE = "combat.rally";
    static final long RALLY_COOLDOWN_TICKS = 400L;
    static final String THREAT_LOW_CODE = "combat.threat_low";
    static final String THREAT_MEDIUM_CODE = "combat.threat_medium";
    static final String THREAT_HIGH_CODE = "combat.threat_high";
    static final String THREAT_EXTREME_CODE = "combat.threat_extreme";
    static final String TIP_CREEPER_CODE = "combat.tip_creeper";
    static final String TIP_ENDERMAN_CODE = "combat.tip_enderman";
    static final String TIP_SKELETON_CODE = "combat.tip_skeleton";
    static final long TIP_COOLDOWN_TICKS = 6000L;
    static final double DAMAGE_WARNING_THRESHOLD = 0.5D;
    static final String DAMAGE_WARNING_CODE = "combat.damage_warning";
    static final String WEAKNESS_DISCOVERY_CODE = "combat.weakness_found";
    static final String WEAKNESS_FIRE_CODE = "weakness.fire";
    static final String WEAKNESS_WATER_CODE = "weakness.water";
    static final String ENV_WARNING_LAVA = "combat.env_lava";
    static final String ENV_WARNING_CLIFF = "combat.env_cliff";
    static final String ENV_WARNING_WATER = "combat.env_water";
    static final String ENCOURAGE_CODE = "combat.encourage";
    static final String ENCOURAGE_KILL_CODE = "combat.encourage_kill";
    static final long ENCOURAGE_COOLDOWN_TICKS = 300L;
    static final int COMBAT_EXPRESSION_TICK_INTERVAL = 5;
    static final double LOW_HP_THRESHOLD = 0.3D;
    static final int MANY_ENEMIES_THRESHOLD = 3;
    static final int VICTORY_HAPPY_DURATION = 600;
    static final int DEFEAT_SAD_DURATION = 1200;
    static final int[] STREAK_LEVELS = new int[]{3, 5, 10};
    static final double SIGNIFICANT_DAMAGE_THRESHOLD = 0.2D;
    static final long COMBAT_DIALOGUE_COOLDOWN = 100L;
    private static final double LOW_HEALTH_PHASE_THRESHOLD = 0.25D;
    private static final String PHASE_ENGAGE = "combat.phase_engage";
    private static final String PHASE_PRESSURE = "combat.phase_pressure";
    private static final String PHASE_VICTORY = "combat.phase_victory";
    private static final String PHASE_RETREAT = "combat.phase_retreat";
    private static final String PHASE_LOW_HEALTH = "combat.phase_low_health";
    private static final String DAMAGE_MINOR_CODE = "combat.damage_minor";
    private static final String DAMAGE_SIGNIFICANT_CODE = "combat.damage_significant";
    private static final String KILL_STREAK_PREFIX = "combat.kill_streak.";
    private String lastEngageTargetType = "";
    private long lastBattleCryTick = Long.MIN_VALUE;
    private long lastRallyTick = Long.MIN_VALUE;
    private long lastTipTick = Long.MIN_VALUE;
    private long lastEncourageTick = Long.MIN_VALUE;
    private long lastEmitTick = Long.MIN_VALUE;

    public String emitEngageCode(String targetTypeKey) {
        this.lastEngageTargetType = targetTypeKey == null ? "" : targetTypeKey;
        return "combat:dialogue:engage:" + this.lastEngageTargetType;
    }

    public boolean shouldEmit(String targetTypeKey) {
        String normalized = targetTypeKey == null ? "" : targetTypeKey;
        return !normalized.isBlank() && !normalized.equals(this.lastEngageTargetType);
    }

    public void resetTracking() {
        this.lastEngageTargetType = "";
    }

    public String emitBattleCry(String enemyType, int enemyCount) {
        if (enemyCount >= 1 && ("boss".equals(enemyType) || enemyCount >= 8)) {
            return BATTLE_CRY_BOSS + ":" + enemyType;
        }
        return BATTLE_CRY_CODE + ":" + (enemyType == null ? "unknown" : enemyType);
    }

    public String emitBossEncounterLine(String bossType) {
        return "combat:dialogue:boss_encounter:" + (bossType == null ? "unknown" : bossType);
    }

    public EmotionState resolveEmotionFromCombat(double companionHpRatio, int enemyCount) {
        if (companionHpRatio <= LOW_HP_THRESHOLD) {
            return EmotionState.AFRAID;
        }
        if (enemyCount >= MANY_ENEMIES_THRESHOLD) {
            return EmotionState.ALERT;
        }
        if (companionHpRatio >= 0.8D && enemyCount <= 1) {
            return EmotionState.EXCITED;
        }
        return EmotionState.CALM;
    }

    public String emitVictoryEmotion(CompanionEntity companion) {
        if (companion == null) {
            return EmotionState.HAPPY.name();
        }
        EmotionState state = companion.getHealth() / Math.max(1.0D, companion.getMaxHealth()) >= 0.75D
            ? EmotionState.EXCITED
            : EmotionState.HAPPY;
        companion.getEmotionController().forceEmotion(state, VICTORY_HAPPY_DURATION, companion.getWorld().getTime());
        return "combat:emotion:victory:" + state.name().toLowerCase(java.util.Locale.ROOT);
    }

    public String emitDefeatEmotion(CompanionEntity companion) {
        if (companion == null) {
            return EmotionState.SAD.name();
        }
        EmotionState state = companion.getHealth() / Math.max(1.0D, companion.getMaxHealth()) <= LOW_HP_THRESHOLD
            ? EmotionState.AFRAID
            : EmotionState.SAD;
        companion.getEmotionController().forceEmotion(state, DEFEAT_SAD_DURATION, companion.getWorld().getTime());
        return "combat:emotion:defeat:" + state.name().toLowerCase(java.util.Locale.ROOT);
    }

    public String emitBossEncounter(String bossName) {
        String normalizedBoss = bossName == null || bossName.isBlank() ? "unknown" : bossName;
        String fallback = emitBossEncounterLine(normalizedBoss);
        return ResponseTemplateLoader.get("combat.boss_encounter", fallback) + "|boss=" + normalizedBoss;
    }

    public String emitKillStreak(int killCount) {
        int level = resolveStreakLevel(killCount);
        if (level <= 0) {
            return "combat.kill_streak.none";
        }
        String key = KILL_STREAK_PREFIX + level;
        return ResponseTemplateLoader.get(key, key) + ":count=" + killCount;
    }

    public String emitDamageTaken(double damageRatio) {
        return damageRatio >= SIGNIFICANT_DAMAGE_THRESHOLD ? DAMAGE_SIGNIFICANT_CODE : DAMAGE_MINOR_CODE;
    }

    public boolean canEmitDialogue(long currentTick) {
        if (currentTick - this.lastEmitTick < COMBAT_DIALOGUE_COOLDOWN) {
            return false;
        }
        this.lastEmitTick = currentTick;
        return true;
    }

    public String emitPainReaction(double damage, double healthPct) {
        if (healthPct <= CLOSE_CALL_THRESHOLD) {
            return PAIN_CRITICAL_CODE;
        }
        if (damage >= HEAVY_DAMAGE_THRESHOLD) {
            return PAIN_HEAVY_CODE;
        }
        return PAIN_LIGHT_CODE;
    }

    public String emitCloseCallReaction(double lowestHealthPct) {
        return lowestHealthPct <= CLOSE_CALL_THRESHOLD ? CLOSE_CALL_CODE : "combat.close_call.none";
    }

    public String emitFearEscalation(double healthPct, int escapeAttempts) {
        if (healthPct <= FEAR_LEVEL_3_HP || escapeAttempts >= 3) {
            return FEAR_LEVEL_3_CODE;
        }
        if (healthPct <= FEAR_LEVEL_2_HP || escapeAttempts >= 2) {
            return FEAR_LEVEL_2_CODE;
        }
        if (healthPct <= FEAR_LEVEL_1_HP || escapeAttempts >= 1) {
            return FEAR_LEVEL_1_CODE;
        }
        return "combat.fear.none";
    }

    public String emitDodgeAttempt(boolean success) {
        return success ? DODGE_SUCCESS_CODE : DODGE_FAIL_CODE;
    }

    public String emitCriticalHitReaction(boolean isDealer, double damage) {
        return (isDealer ? CRIT_DEAL_CODE : CRIT_RECEIVE_CODE) + ":damage=" + Math.round(damage);
    }

    public String emitFriendlyFireReaction(String attackerName, double damage) {
        return damage <= 2.0D ? FRIENDLY_FIRE_FORGIVE_CODE + ":" + (attackerName == null ? "unknown" : attackerName) : FRIENDLY_FIRE_CODE + ":" + (attackerName == null ? "unknown" : attackerName);
    }

    public String emitHealthPotionUse(double healthBefore, double healthAfter) {
        return healthAfter > healthBefore ? POTION_USE_CODE : POTION_THANKS_CODE;
    }

    public String emitTargetSwitch(String oldTarget, String newTarget) {
        return TARGET_SWITCH_CODE + ":" + (oldTarget == null ? "none" : oldTarget) + "->" + (newTarget == null ? "none" : newTarget);
    }

    public String emitRetreatAnnouncement(String reason) {
        return switch (reason == null ? "" : reason) {
            case "low_hp" -> RETREAT_LOW_HP_CODE;
            case "overwhelmed" -> RETREAT_OVERWHELMED_CODE;
            default -> RETREAT_CODE;
        };
    }

    public String emitRallyCall(int nearbyAllies) {
        return RALLY_CALL_CODE + ":allies=" + Math.max(0, nearbyAllies);
    }

    public String emitThreatAssessment(int enemyCount, boolean hasBoss, double estimatedDifficulty) {
        if (hasBoss || estimatedDifficulty >= 0.9D) {
            return THREAT_EXTREME_CODE;
        }
        if (enemyCount >= 6 || estimatedDifficulty >= 0.7D) {
            return THREAT_HIGH_CODE;
        }
        if (enemyCount >= 3 || estimatedDifficulty >= 0.4D) {
            return THREAT_MEDIUM_CODE;
        }
        return THREAT_LOW_CODE;
    }

    public String emitCombatTip(String enemyType) {
        return switch (enemyType == null ? "" : enemyType) {
            case "creeper" -> TIP_CREEPER_CODE;
            case "enderman" -> TIP_ENDERMAN_CODE;
            case "skeleton" -> TIP_SKELETON_CODE;
            default -> "combat.tip_general";
        };
    }

    public String emitDamageAccumulationWarning(double totalDamageTaken, double maxHealth) {
        return maxHealth > 0.0D && totalDamageTaken / maxHealth >= DAMAGE_WARNING_THRESHOLD ? DAMAGE_WARNING_CODE : "combat.damage_ok";
    }

    public String emitWeaknessDiscovery(String enemyType, String weakness) {
        return WEAKNESS_DISCOVERY_CODE + ":" + (enemyType == null ? "unknown" : enemyType) + ":" + (weakness == null ? WEAKNESS_FIRE_CODE : weakness);
    }

    public String emitEnvironmentWarning(String hazardType) {
        return switch (hazardType == null ? "" : hazardType) {
            case "lava" -> ENV_WARNING_LAVA;
            case "cliff" -> ENV_WARNING_CLIFF;
            case "water" -> ENV_WARNING_WATER;
            default -> "combat.env_none";
        };
    }

    public String emitEncouragement(double playerHealthPct, int playerKillStreak) {
        if (playerKillStreak >= 3) {
            return ENCOURAGE_KILL_CODE;
        }
        return playerHealthPct <= 0.5D ? ENCOURAGE_CODE : "combat.encourage.none";
    }

    public String tickCombatExpressions(CompanionEntity companion, long gameTick) {
        if (gameTick % COMBAT_EXPRESSION_TICK_INTERVAL != 0L) {
            return "combat.expression.skip";
        }
        if (this.lastEngageTargetType.isBlank()) {
            return emitThreatAssessment(0, false, 0.1D);
        }
        return emitBattleCry(this.lastEngageTargetType, 1);
    }

    public String emitCombatDialogue(String phase, String enemyType, double companionHealth) {
        return emitCombatDialogue(phase, enemyType, companionHealth, resolveEmotionFromCombat(companionHealth, 1));
    }

    public String emitCombatDialogue(String phase, String enemyType, double companionHealth, EmotionState emotion) {
        String normalizedEnemy = enemyType == null || enemyType.isBlank() ? "unknown" : enemyType;
        if (companionHealth <= LOW_HEALTH_PHASE_THRESHOLD && !"victory".equalsIgnoreCase(phase)) {
            return withTone(PHASE_LOW_HEALTH + ":" + normalizedEnemy, emotion);
        }
        String code = switch (phase == null ? "" : phase.toLowerCase()) {
            case "engage" -> PHASE_ENGAGE + ":" + normalizedEnemy;
            case "mid", "pressure" -> PHASE_PRESSURE + ":" + normalizedEnemy;
            case "victory" -> PHASE_VICTORY + ":" + normalizedEnemy;
            case "retreat" -> PHASE_RETREAT + ":" + normalizedEnemy;
            default -> PHASE_PRESSURE + ":" + normalizedEnemy;
        };
        return withTone(code, emotion);
    }

    private static String withTone(String code, EmotionState emotion) {
        return code + "|" + EmotionToneMapper.getTone(emotion);
    }

    private static int resolveStreakLevel(int killCount) {
        int resolved = 0;
        for (int level : STREAK_LEVELS) {
            if (killCount >= level) {
                resolved = level;
            }
        }
        return resolved;
    }
}
