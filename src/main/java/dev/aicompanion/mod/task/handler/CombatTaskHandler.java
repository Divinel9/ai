package dev.aicompanion.mod.task.handler;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class CombatTaskHandler extends AbstractSimpleTaskHandler {
    private static final boolean PVP_MODE_DEFAULT = false;
    private static final boolean PVP_FRIENDLY_FIRE_BLOCK = true;
    private static final boolean PLAYER_TARGET_BLOCK = true;

    public CombatTaskHandler() {
        super("COMBAT", 120.0D, List.of("weapon"));
    }

    @Override
    public boolean canHandle(String taskType) {
        String normalized = taskType == null ? "" : taskType.toLowerCase(Locale.ROOT);
        return normalized.contains("combat") || normalized.contains("defend");
    }

    @Override
    public String handle(String taskType, Map<String, Object> params) {
        String status = requiredParamStatus(params, "target");
        if (!getBoolean(params, "weapon", true)) {
            status = "missing_weapon";
        } else if (isBlockedPlayerTarget(params)) {
            status = "blocked_player_target";
        } else if (getInt(params, "health", 20) <= 6 && getInt(params, "enemy_count", 1) >= 3) {
            status = "retreat";
        }
        return "task:combat:status=" + status
            + ":target=" + getString(params, "target", "unknown")
            + ":risk=" + assessRisk(params);
    }

    public String assessRisk(Map<String, Object> params) {
        int enemies = Math.max(1, getInt(params, "enemy_count", 1));
        int health = Math.max(1, getInt(params, "health", 20));
        if (enemies >= 5 || health <= 6) {
            return "high";
        }
        if (enemies >= 3 || health <= 12) {
            return "medium";
        }
        return "low";
    }

    private boolean isBlockedPlayerTarget(Map<String, Object> params) {
        String targetType = getString(params, "target_type", "mob").toLowerCase(Locale.ROOT);
        boolean targetingPlayer = targetType.contains("player");
        boolean pvpEnabled = getBoolean(params, "pvp_enabled", PVP_MODE_DEFAULT);
        boolean friendlyFire = getBoolean(params, "friendly_fire", false);
        return targetingPlayer && (PLAYER_TARGET_BLOCK || !pvpEnabled || (PVP_FRIENDLY_FIRE_BLOCK && friendlyFire));
    }
}
