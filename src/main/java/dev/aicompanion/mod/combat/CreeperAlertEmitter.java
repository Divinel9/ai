package dev.aicompanion.mod.combat;

import java.util.Optional;

public final class CreeperAlertEmitter {
    static final double CREEPER_ALERT_RANGE = 12.0D;
    static final String CREEPER_ALERT_CODE = "combat.creeper_alert";
    static final String CREEPER_CHARGED_CODE = "combat.creeper_charged";
    static final double CREEPER_ALERT_DISTANCE = 8.0D;
    private static final float DANGER_CLOSE_DISTANCE = 4.0F;
    private static final String CREEPER_ALERT_FUSE = "combat.creeper_fuse";
    private static final String CREEPER_ALERT_PLAYER = "combat.creeper_player_danger";
    private static final String CREEPER_ALERT_DISTANCE_CODE = "combat.creeper_distance";

    public Optional<String> checkCreeper(String targetTypeKey, double distance) {
        return "creeper".equals(targetTypeKey) && distance <= CREEPER_ALERT_RANGE
            ? Optional.of("combat:alert:creeper:" + distance)
            : Optional.empty();
    }

    public boolean isCreeperFusing(boolean targetFusing) {
        return targetFusing;
    }

    public String emitFusingCode() {
        return "combat:alert:creeper_fusing";
    }

    public String emitCreeperAlert(double distance, boolean isCharged) {
        return (isCharged ? CREEPER_CHARGED_CODE : CREEPER_ALERT_CODE) + ":distance=" + Math.round(distance);
    }

    public String emitAlert(float distance, boolean isFusing, boolean playerNearby) {
        if (isFusing) {
            return CREEPER_ALERT_FUSE;
        }
        if (playerNearby && distance <= DANGER_CLOSE_DISTANCE) {
            return CREEPER_ALERT_PLAYER;
        }
        return CREEPER_ALERT_DISTANCE_CODE + ":distance=" + Math.round(distance);
    }
}
