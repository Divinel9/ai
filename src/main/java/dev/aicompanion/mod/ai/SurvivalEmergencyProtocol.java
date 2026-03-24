package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class SurvivalEmergencyProtocol {
    private static final float CRITICAL_HEALTH_PCT = 0.10F;
    private static final int SURROUNDED_THRESHOLD = 4;
    private static final double SURROUNDED_RANGE = 5.0D;
    private static final int TICK_INTERVAL = 5;
    private int tickCounter;

    public String execute(CompanionEntity companion) {
        try {
            this.tickCounter++;
            if (this.tickCounter % TICK_INTERVAL != 0) {
                return "emergency:skip";
            }

            float maxHealth = companion.getMaxHealth();
            if (maxHealth <= 0.0F) {
                return "emergency:invalid";
            }
            float healthPct = companion.getHealth() / maxHealth;

            if (companion.isOnFire() && !isNearWater(companion)) {
                return "emergency:on_fire_no_water:dig_down";
            }

            if (companion.getVelocity().y < -1.5D) {
                return "emergency:falling:attempt_clutch";
            }

            ServerPlayerEntity owner = companion.getOwnerPlayer();

            if (healthPct <= CRITICAL_HEALTH_PCT) {
                if (owner != null && owner.isAlive()) {
                    companion.getNavigation().startMovingTo(
                        owner.getX(), owner.getY(), owner.getZ(), 1.8D);
                    return "emergency:critical_health:flee_to_owner";
                }
                return "emergency:critical_health:no_owner:flee";
            }

            int nearbyHostiles = countSurroundingHostiles(companion);
            if (nearbyHostiles >= SURROUNDED_THRESHOLD) {
                return "emergency:surrounded:" + nearbyHostiles + ":request_teleport";
            }

            if (owner != null && !owner.isAlive()) {
                return "emergency:owner_dead:guard_items";
            }

            return "emergency:none";
        } catch (Exception e) {
            return "emergency:error";
        }
    }

    private int countSurroundingHostiles(CompanionEntity companion) {
        Box scanBox = companion.getBoundingBox().expand(SURROUNDED_RANGE);
        List<HostileEntity> hostiles = companion.getWorld().getEntitiesByClass(
            HostileEntity.class, scanBox, HostileEntity::isAlive);
        return hostiles.size();
    }

    private boolean isNearWater(CompanionEntity companion) {
        return companion.isTouchingWater() || companion.isSubmergedInWater();
    }

    public boolean isEmergency(CompanionEntity companion) {
        float maxHealth = companion.getMaxHealth();
        if (maxHealth <= 0.0F) return false;
        float healthPct = companion.getHealth() / maxHealth;
        if (healthPct <= CRITICAL_HEALTH_PCT) return true;
        if (companion.isOnFire()) return true;
        return countSurroundingHostiles(companion) >= SURROUNDED_THRESHOLD;
    }
}
