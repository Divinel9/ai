package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Override any current task for emergencies.
 * Player death, companion critical health, creeper near build.
 */
public final class EmergencyOverrideSystem {

    private static final float CRITICAL_HEALTH_THRESHOLD = 4.0F;
    private static final float PLAYER_CRITICAL_HEALTH = 4.0F;
    private static final int CHECK_INTERVAL = 10;
    private static final int OVERRIDE_COOLDOWN = 200;

    private int cooldown;
    private int checkTimer;
    private boolean overrideActive;
    private String currentEmergency = "";
    private long overrideStartTick;

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) {
                this.cooldown--;
            }

            this.checkTimer++;
            if (this.checkTimer < CHECK_INTERVAL) {
                return;
            }
            this.checkTimer = 0;

            if (this.overrideActive) {
                long elapsed = companion.getWorld().getTime() - this.overrideStartTick;
                if (elapsed > OVERRIDE_COOLDOWN) {
                    clearOverride(companion);
                }
                return;
            }

            if (this.cooldown > 0) {
                return;
            }

            EmergencyType emergency = detectEmergency(companion);
            if (emergency != EmergencyType.NONE) {
                activateOverride(companion, emergency);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[EmergencyOverrideSystem] Swallowed exception", e); // silently handle
        }
    }

    private EmergencyType detectEmergency(CompanionEntity companion) {
        // Companion critical health
        if (companion.getHealth() <= CRITICAL_HEALTH_THRESHOLD) {
            return EmergencyType.COMPANION_CRITICAL;
        }

        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        if (snapshot == null) {
            return EmergencyType.NONE;
        }

        // Critically dangerous environment
        if (snapshot.isCriticallyDangerous()) {
            return EmergencyType.CRITICAL_DANGER;
        }

        // Player critical health
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null && owner.getHealth() <= PLAYER_CRITICAL_HEALTH) {
            return EmergencyType.PLAYER_CRITICAL;
        }

        // Player dead
        if (owner != null && owner.isDead()) {
            return EmergencyType.PLAYER_DEATH;
        }

        // Many hostiles converging
        if (snapshot.nearbyHostileCount() >= 5) {
            return EmergencyType.SWARM_ATTACK;
        }

        return EmergencyType.NONE;
    }

    private void activateOverride(CompanionEntity companion, EmergencyType emergency) {
        this.overrideActive = true;
        this.currentEmergency = emergency.name().toLowerCase();
        this.overrideStartTick = companion.getWorld().getTime();

        companion.getBehaviorSettings().setLastWorkCycleSummary(
            "emergency:" + this.currentEmergency);
        companion.getBehaviorSettings().setLastAutonomousDecision(
            "emergency-override:" + this.currentEmergency);
    }

    private void clearOverride(CompanionEntity companion) {
        this.overrideActive = false;
        this.currentEmergency = "";
        this.cooldown = OVERRIDE_COOLDOWN;
        companion.getBehaviorSettings().setLastWorkCycleSummary("emergency:cleared");
    }

    public String evaluate(CompanionEntity companion) {
        tick(companion);
        return this.overrideActive ? "emergency:active:" + this.currentEmergency : "emergency:none";
    }

    public boolean isOverrideActive() {
        return this.overrideActive;
    }

    public String getCurrentEmergency() {
        return this.currentEmergency;
    }

    public void forceOverride(CompanionEntity companion, String reason) {
        this.overrideActive = true;
        this.currentEmergency = reason;
        this.overrideStartTick = companion.getWorld().getTime();
        companion.getBehaviorSettings().setLastWorkCycleSummary("emergency:forced:" + reason);
    }

    public void forceClear(CompanionEntity companion) {
        clearOverride(companion);
    }

    public enum EmergencyType {
        NONE,
        COMPANION_CRITICAL,
        PLAYER_CRITICAL,
        PLAYER_DEATH,
        CRITICAL_DANGER,
        SWARM_ATTACK,
        CREEPER_NEAR_BUILD
    }
}
