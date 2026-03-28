package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.vehicle.AbstractMinecartEntity;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Comparator;
import java.util.Locale;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Ride in minecarts.
 * Enter, ride, exit. Track rail paths.
 */
public final class CompanionMinecartRider {

    public enum MinecartState {
        NOT_IN_CART, APPROACHING, RIDING, EXITING
    }

    private static final double CART_DETECT_RANGE = 5.0;
    private static final int CHECK_INTERVAL = 15;

    private MinecartState state = MinecartState.NOT_IN_CART;
    private int checkCooldown;

    public void tick(CompanionEntity companion) {
        try {
            if (companion.hasVehicle() && companion.getVehicle() instanceof AbstractMinecartEntity) {
                this.state = MinecartState.RIDING;
                return;
            }

            if (this.state == MinecartState.RIDING && !companion.hasVehicle()) {
                this.state = MinecartState.EXITING;
                this.checkCooldown = 15;
            }

            if (this.state == MinecartState.EXITING) {
                this.checkCooldown--;
                if (this.checkCooldown <= 0) this.state = MinecartState.NOT_IN_CART;
                return;
            }

            if (this.checkCooldown > 0) {
                this.checkCooldown--;
                return;
            }
            this.checkCooldown = CHECK_INTERVAL;

            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return;

            if (owner.hasVehicle() && owner.getVehicle() instanceof AbstractMinecartEntity) {
                tryEnterMinecart(companion);
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionMinecartRider] Swallowed exception", ignored); // safety
        }
    }

    private void tryEnterMinecart(CompanionEntity companion) {
        AbstractMinecartEntity cart = companion.getWorld().getEntitiesByClass(
                AbstractMinecartEntity.class,
                companion.getBoundingBox().expand(CART_DETECT_RANGE),
                c -> c.getPassengerList().isEmpty()
        ).stream().min(Comparator.comparingDouble(companion::squaredDistanceTo)).orElse(null);

        if (cart != null) {
            double dist = companion.squaredDistanceTo(cart);
            if (dist < 2.0 * 2.0) {
                companion.startRiding(cart);
                this.state = MinecartState.RIDING;
            } else {
                this.state = MinecartState.APPROACHING;
                companion.getNavigation().startMovingTo(
                        cart.getX(), cart.getY(), cart.getZ(), 1.0);
            }
        }
    }

    public void exitMinecart(CompanionEntity companion) {
        try {
            if (companion.hasVehicle()) {
                companion.stopRiding();
                this.state = MinecartState.EXITING;
                this.checkCooldown = 15;
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionMinecartRider] Swallowed exception", ignored); // safety
        }
    }

    public MinecartState state() {
        return this.state;
    }

    public boolean isRiding() {
        return this.state == MinecartState.RIDING;
    }

    public String statusCode() {
        return "minecart:state=" + this.state.name().toLowerCase(Locale.ROOT);
    }
}
