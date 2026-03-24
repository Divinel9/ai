package dev.aicompanion.mod.combat;

import java.util.Optional;

public final class CombatModeTransitionEmitter {
    static final String WEAPON_DRAW_CODE = "combat.weapon_draw";
    static final String WEAPON_DRAW_SWORD = "combat.draw_sword";
    static final String WEAPON_DRAW_BOW = "combat.draw_bow";
    static final String SHIELD_RAISE_CODE = "combat.shield_raise";
    static final String STANCE_CHANGE_CODE = "combat.stance_change";
    static final String STANCE_AGGRESSIVE_CODE = "combat.stance_aggressive";
    static final String STANCE_DEFENSIVE_CODE = "combat.stance_defensive";
    static final String COMBAT_START_CODE = "combat.start";
    static final String COMBAT_START_MULTI_CODE = "combat.start_multi";
    static final String COMBAT_END_VICTORY_CODE = "combat.end_victory";
    static final String COMBAT_END_RETREAT_CODE = "combat.end_retreat";
    private static final String TRANSITION_GENERIC_CODE = "combat.transition";
    private static final String TRANSITION_LOW_HEALTH_CODE = "combat.transition_low_health";
    private static final String TRANSITION_PLAYER_PROTECT_CODE = "combat.transition_player_protect";
    private static final String TRANSITION_RANGED_PRESSURE_CODE = "combat.transition_ranged_pressure";
    private static final String TRANSITION_ADVANTAGE_CODE = "combat.transition_advantage";
    private static final String TRANSITION_BOSS_CODE = "combat.transition_boss";

    public Optional<String> emitModeChange(CombatMode oldMode, CombatMode newMode) {
        if (newMode == null) return Optional.empty();
        if (oldMode == newMode) return Optional.empty();
        return Optional.of("combat:mode_change:" + newMode.name());
    }

    public String emitWeaponDraw(String weaponType) {
        return switch (weaponType == null ? "" : weaponType) {
            case "sword" -> WEAPON_DRAW_SWORD;
            case "bow" -> WEAPON_DRAW_BOW;
            default -> WEAPON_DRAW_CODE;
        };
    }

    public String emitShieldRaise() {
        return SHIELD_RAISE_CODE;
    }

    public String emitStanceChange(String fromStance, String toStance) {
        if ("aggressive".equalsIgnoreCase(toStance)) {
            return STANCE_AGGRESSIVE_CODE;
        }
        if ("defensive".equalsIgnoreCase(toStance)) {
            return STANCE_DEFENSIVE_CODE;
        }
        return STANCE_CHANGE_CODE + ":" + (fromStance == null ? "none" : fromStance) + "->" + (toStance == null ? "none" : toStance);
    }

    public String emitCombatStart(int enemyCount, String primaryEnemyType) {
        return (enemyCount > 1 ? COMBAT_START_MULTI_CODE : COMBAT_START_CODE) + ":" + (primaryEnemyType == null ? "unknown" : primaryEnemyType);
    }

    public String emitCombatEnd(boolean victory) {
        return victory ? COMBAT_END_VICTORY_CODE : COMBAT_END_RETREAT_CODE;
    }

    public String emitTransition(CombatMode from, CombatMode to, String reason) {
        if (to == null || from == to) {
            return TRANSITION_GENERIC_CODE + ":steady";
        }
        String transition = (from == null ? "none" : from.name().toLowerCase()) + "_to_" + to.name().toLowerCase();
        String normalizedReason = reason == null ? "" : reason.toLowerCase();
        String prefix = switch (normalizedReason) {
            case "low_health", "injured", "damage_taken" -> TRANSITION_LOW_HEALTH_CODE;
            case "player_low", "protect_player", "cover_player" -> TRANSITION_PLAYER_PROTECT_CODE;
            case "ranged_threat", "projectile", "skeleton" -> TRANSITION_RANGED_PRESSURE_CODE;
            case "boss", "boss_detected" -> TRANSITION_BOSS_CODE;
            case "advantage", "pressure", "finish" -> TRANSITION_ADVANTAGE_CODE;
            default -> TRANSITION_GENERIC_CODE;
        };
        return prefix + ":" + transition;
    }
}
