package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Box;

import java.util.Comparator;
import java.util.Locale;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Ride in boats.
 * Enter boat with player, sit properly, exit at destination.
 */
public final class CompanionBoatPassenger {

    public enum BoatState {
        NOT_IN_BOAT, APPROACHING, RIDING, EXITING
    }

    private static final double BOAT_DETECT_RANGE = 6.0;
    private static final int CHECK_INTERVAL = 10;

    private BoatState state = BoatState.NOT_IN_BOAT;
    private int checkCooldown;

    public void tick(CompanionEntity companion) {
        try {
            if (companion.hasVehicle() && companion.getVehicle() instanceof BoatEntity) {
                this.state = BoatState.RIDING;
                return;
            }

            if (this.state == BoatState.RIDING && !companion.hasVehicle()) {
                this.state = BoatState.EXITING;
                this.checkCooldown = 20;
            }

            if (this.state == BoatState.EXITING) {
                this.checkCooldown--;
                if (this.checkCooldown <= 0) this.state = BoatState.NOT_IN_BOAT;
                return;
            }

            if (this.checkCooldown > 0) {
                this.checkCooldown--;
                return;
            }
            this.checkCooldown = CHECK_INTERVAL;

            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return;

            if (owner.hasVehicle() && owner.getVehicle() instanceof BoatEntity ownerBoat) {
                if (!companion.hasVehicle()) {
                    tryEnterBoat(companion, ownerBoat);
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionBoatPassenger] Swallowed exception", ignored); // safety
        }
    }

    private void tryEnterBoat(CompanionEntity companion, BoatEntity ownerBoat) {
        double dist = companion.squaredDistanceTo(ownerBoat);
        if (dist < BOAT_DETECT_RANGE * BOAT_DETECT_RANGE) {
            // Find a nearby empty boat
            BoatEntity nearbyBoat = companion.getWorld().getEntitiesByClass(
                    BoatEntity.class,
                    companion.getBoundingBox().expand(BOAT_DETECT_RANGE),
                    b -> b != ownerBoat && b.getPassengerList().isEmpty()
            ).stream().min(Comparator.comparingDouble(companion::squaredDistanceTo)).orElse(null);

            if (nearbyBoat != null) {
                this.state = BoatState.APPROACHING;
                double boatDist = companion.squaredDistanceTo(nearbyBoat);
                if (boatDist < 2.0 * 2.0) {
                    companion.startRiding(nearbyBoat);
                    this.state = BoatState.RIDING;
                } else {
                    companion.getNavigation().startMovingTo(
                            nearbyBoat.getX(), nearbyBoat.getY(), nearbyBoat.getZ(), 1.0);
                }
            }
        }
    }

    public void exitBoat(CompanionEntity companion) {
        try {
            if (companion.hasVehicle()) {
                companion.stopRiding();
                this.state = BoatState.EXITING;
                this.checkCooldown = 20;
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionBoatPassenger] Swallowed exception", ignored); // safety
        }
    }

    public BoatState state() {
        return this.state;
    }

    public boolean isRiding() {
        return this.state == BoatState.RIDING;
    }

    public String statusCode() {
        return "boat:state=" + this.state.name().toLowerCase(Locale.ROOT);
    }
}
