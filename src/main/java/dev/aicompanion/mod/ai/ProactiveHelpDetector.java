package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Optional;

/**
 * Detect when player needs help without asking.
 * Player mining without torch -> place torch. Player fighting -> join combat.
 */
public final class ProactiveHelpDetector {

    private static final int DETECTION_INTERVAL = 40;
    private static final float PLAYER_LOW_HEALTH_THRESHOLD = 8.0F;
    private static final int PLAYER_LOW_FOOD_THRESHOLD = 6;
    private static final double HELP_RANGE = 16.0;

    private int cooldown;
    private String lastDetectedNeed = "";
    private long lastDetectionTick;

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) {
                this.cooldown--;
                return;
            }
            this.cooldown = DETECTION_INTERVAL;

            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null || companion.isInFirstContactSequence()) {
                return;
            }

            if (companion.squaredDistanceTo(owner) > HELP_RANGE * HELP_RANGE) {
                return;
            }

            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            if (snapshot == null) {
                return;
            }

            String need = detectNeed(snapshot, owner, companion);
            if (!need.isEmpty() && !need.equals(this.lastDetectedNeed)) {
                this.lastDetectedNeed = need;
                this.lastDetectionTick = companion.getWorld().getTime();
                companion.getBehaviorSettings().setLastWorkCycleSummary("proactive:" + need);
            }
        } catch (Exception e) {
            this.cooldown = DETECTION_INTERVAL;
        }
    }

    private String detectNeed(CompanionPerceptionSnapshot snapshot, ServerPlayerEntity owner,
                              CompanionEntity companion) {
        // Player in combat - join fight
        if (snapshot.nearbyHostileCount() > 0 && owner.getHealth() < owner.getMaxHealth()) {
            return "join_combat";
        }

        // Player low health - suggest healing
        Optional<PlayerStateSnapshot> playerState = snapshot.playerState();
        if (playerState.isPresent()) {
            if (playerState.get().health() < PLAYER_LOW_HEALTH_THRESHOLD) {
                return "player_needs_healing";
            }
            if (playerState.get().foodLevel() < PLAYER_LOW_FOOD_THRESHOLD) {
                return "player_needs_food";
            }
        }

        // Dark area - player might need light
        if (snapshot.isNight() && snapshot.nearbyHazardBlocks() > 0) {
            return "needs_light";
        }

        // Many dropped items nearby - help collect
        if (snapshot.nearbyDroppedItemCount() > 3) {
            return "help_collect_items";
        }

        // Player near crops - help farm
        if (snapshot.nearbyCropBlocks() > 5) {
            return "help_farming";
        }

        return "";
    }

    public String evaluate(CompanionEntity companion) {
        tick(companion);
        return this.lastDetectedNeed.isEmpty() ? "proactive:none" : "proactive:" + this.lastDetectedNeed;
    }

    public String getLastDetectedNeed() {
        return this.lastDetectedNeed;
    }

    public long getLastDetectionTick() {
        return this.lastDetectionTick;
    }

    public void reset() {
        this.lastDetectedNeed = "";
        this.cooldown = 0;
    }
}
