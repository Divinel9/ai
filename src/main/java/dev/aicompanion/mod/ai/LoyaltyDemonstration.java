package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Shows loyalty through actions: rush to defend player, share food,
 * stay close during dangerous situations, express worry when player is far.
 */
public final class LoyaltyDemonstration {
    private static final double DANGER_CLOSE_DISTANCE = 3.0;
    private static final double WORRY_DISTANCE = 30.0;
    private static final int ACTION_COOLDOWN = 200;
    private static final float SHARE_FOOD_HEALTH_THRESHOLD = 8.0f;

    private int cooldown;
    private int loyaltyActions;

    public String onPlayerInDanger(CompanionEntity companion, double distanceToPlayer) {
        try {
            if (companion == null) return "loyalty:error:no_companion";
            if (cooldown > 0) return "loyalty:cooldown:" + cooldown;
            if (distanceToPlayer > DANGER_CLOSE_DISTANCE) {
                cooldown = ACTION_COOLDOWN;
                loyaltyActions++;
                companion.getBehaviorSettings().setLastWorkCycleSummary("loyalty:rush_to_defend");
                return "loyalty:rush_to_defend:distance=" + String.format("%.1f", distanceToPlayer);
            }
            return "loyalty:already_close";
        } catch (Exception e) {
            return "loyalty:error:" + e.getMessage();
        }
    }

    public String checkFoodShare(CompanionEntity companion, float playerHealth) {
        try {
            if (companion == null) return "loyalty:error:no_companion";
            if (cooldown > 0) return "loyalty:cooldown:" + cooldown;
            if (playerHealth <= SHARE_FOOD_HEALTH_THRESHOLD) {
                cooldown = ACTION_COOLDOWN;
                loyaltyActions++;
                return "loyalty:share_food:player_health=" + String.format("%.1f", playerHealth);
            }
            return "loyalty:food_not_needed";
        } catch (Exception e) {
            return "loyalty:error:" + e.getMessage();
        }
    }

    public String checkProximityLoyalty(double distanceToPlayer, boolean dangerNearby) {
        try {
            if (dangerNearby && distanceToPlayer > DANGER_CLOSE_DISTANCE) {
                return "loyalty:stay_close:danger_nearby";
            }
            if (distanceToPlayer > WORRY_DISTANCE) {
                return "loyalty:worry:player_far:distance=" + String.format("%.1f", distanceToPlayer);
            }
            return "loyalty:ok";
        } catch (Exception e) {
            return "loyalty:error:" + e.getMessage();
        }
    }

    public void tick() {
        try {
            if (cooldown > 0) cooldown--;
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[LoyaltyDemonstration] Swallowed exception", ignored);
        }
    }

    public int loyaltyActions() {
        return loyaltyActions;
    }

    public String statusCode() {
        return "loyalty:actions=" + loyaltyActions + ":cooldown=" + cooldown;
    }
}
