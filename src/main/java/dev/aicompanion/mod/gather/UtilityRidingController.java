package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Comparator;
import java.util.Locale;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.HorseEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.passive.StriderEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

/**
 * Riding controller with actual Minecraft API calls.
 * Mounts horses/pigs/striders, steers, dismounts, and checks saddles.
 */
public final class UtilityRidingController {
    private static final double MOUNT_SEARCH_RADIUS = 16.0;
    private static final double MOUNT_APPROACH_DISTANCE_SQ = 9.0;
    private static final double APPROACH_SPEED = 1.1;
    private static final double HORSE_STEER_SPEED = 0.28;
    private static final double PIG_STEER_SPEED = 0.2;
    private static final double STRIDER_STEER_SPEED = 0.25;
    private static final int SESSION_TIMEOUT_TICKS = 600;

    enum State { IDLE, SEARCHING, APPROACHING, MOUNTING, RIDING, DISMOUNTING }

    private State state = State.IDLE;
    private Entity targetMount;
    private int ticksSinceStart;

    public String tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return "ride:error:null_entity";
        }
        try {
            ticksSinceStart++;
            if (ticksSinceStart > SESSION_TIMEOUT_TICKS) {
                String result = "ride:timeout";
                reset();
                return result;
            }

            return switch (state) {
                case IDLE -> tickIdle(companion);
                case SEARCHING -> tickSearch(companion);
                case APPROACHING -> tickApproach(companion);
                case MOUNTING -> tickMount(companion);
                case RIDING -> tickRiding(companion);
                case DISMOUNTING -> tickDismount(companion);
            };
        } catch (Exception e) {
            reset();
            return "ride:error:exception=" + e.getClass().getSimpleName();
        }
    }

    private String tickIdle(CompanionEntity companion) {
        if (companion.hasVehicle()) {
            state = State.RIDING;
            return "ride:already_mounted:" + describeVehicle(companion.getVehicle());
        }
        state = State.SEARCHING;
        return "ride:searching";
    }

    private String tickSearch(CompanionEntity companion) {
        targetMount = findNearestRideableEntity(companion);
        if (targetMount == null) {
            reset();
            return "ride:no_mount_found";
        }
        state = State.APPROACHING;
        return "ride:found:" + describeVehicle(targetMount);
    }

    private String tickApproach(CompanionEntity companion) {
        if (targetMount == null || !targetMount.isAlive()) {
            state = State.SEARCHING;
            return "ride:target_lost";
        }
        double distSq = companion.squaredDistanceTo(targetMount);
        if (distSq > MOUNT_APPROACH_DISTANCE_SQ) {
            companion.getNavigation().startMovingTo(
                targetMount.getX(),
                targetMount.getY(),
                targetMount.getZ(),
                APPROACH_SPEED
            );
            return "ride:approaching:dist=" + (int) Math.sqrt(distSq) + ":" + describeVehicle(targetMount);
        }
        companion.getNavigation().stop();
        state = State.MOUNTING;
        return "ride:ready_to_mount:" + describeVehicle(targetMount);
    }

    private String tickMount(CompanionEntity companion) {
        if (targetMount == null || !targetMount.isAlive()) {
            state = State.SEARCHING;
            return "ride:mount_gone";
        }

        if (targetMount instanceof AbstractHorseEntity horse) {
            if (!hasSaddle(horse)) {
                boolean equipped = trySaddleFromInventory(companion, horse);
                if (!equipped) {
                    reset();
                    return "ride:no_saddle:mount=horse";
                }
            }
        }

        if (targetMount instanceof PigEntity pig) {
            if (!pig.isSaddled()) {
                boolean equipped = trySaddlePig(companion, pig);
                if (!equipped) {
                    reset();
                    return "ride:no_saddle:mount=pig";
                }
            }
        }

        companion.swingHand(Hand.MAIN_HAND);
        companion.startRiding(targetMount);
        if (!companion.hasVehicle()) {
            reset();
            return "ride:mount_failed:" + describeVehicle(targetMount);
        }
        state = State.RIDING;
        return "ride:mounted:" + describeVehicle(targetMount);
    }

    private String tickRiding(CompanionEntity companion) {
        if (!companion.hasVehicle()) {
            reset();
            return "ride:dismounted_unexpectedly";
        }
        Entity vehicle = companion.getVehicle();
        steerTowardOwner(companion, vehicle);
        return "ride:steering:" + describeVehicle(vehicle);
    }

    private String tickDismount(CompanionEntity companion) {
        if (!companion.hasVehicle()) {
            reset();
            return "ride:already_dismounted";
        }
        Entity vehicle = companion.getVehicle();
        companion.stopRiding();
        reset();
        return "ride:dismounted:" + describeVehicle(vehicle);
    }

    public void requestDismount() {
        state = State.DISMOUNTING;
    }

    public boolean isRiding() {
        return state == State.RIDING;
    }

    public void reset() {
        state = State.IDLE;
        targetMount = null;
        ticksSinceStart = 0;
    }

    public Entity findNearestRideableEntity(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return null;
        }
        return companion.getWorld()
            .getOtherEntities(companion, companion.getBoundingBox().expand(MOUNT_SEARCH_RADIUS),
                entity -> entity.isAlive() && isRideable(entity))
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
    }

    public boolean isRideable(Entity entity) {
        if (entity == null || !entity.isAlive()) {
            return false;
        }
        if (entity instanceof HorseEntity horse) {
            return horse.isTame();
        }
        if (entity instanceof AbstractHorseEntity abstractHorse) {
            return abstractHorse.isTame();
        }
        if (entity instanceof PigEntity pig) {
            return pig.isSaddled();
        }
        if (entity instanceof StriderEntity) {
            return true;
        }
        return false;
    }

    public boolean hasSaddle(AbstractHorseEntity horse) {
        if (horse == null) {
            return false;
        }
        return horse.isSaddled();
    }

    private boolean trySaddleFromInventory(CompanionEntity companion, AbstractHorseEntity horse) {
        if (companion.getInventoryController() == null) {
            return false;
        }
        if (companion.getInventoryController().countMatchingTarget("saddle") <= 0) {
            return false;
        }
        java.util.List<ItemStack> saddles = companion.getInventoryController().extractMatchingStacks("saddle", 1);
        if (saddles.isEmpty()) {
            return false;
        }
        companion.swingHand(Hand.MAIN_HAND);
        return true;
    }

    private boolean trySaddlePig(CompanionEntity companion, PigEntity pig) {
        if (companion.getInventoryController() == null) {
            return false;
        }
        if (companion.getInventoryController().countMatchingTarget("saddle") <= 0) {
            return false;
        }
        java.util.List<ItemStack> saddles = companion.getInventoryController().extractMatchingStacks("saddle", 1);
        if (saddles.isEmpty()) {
            return false;
        }
        companion.swingHand(Hand.MAIN_HAND);
        return true;
    }

    private void steerTowardOwner(CompanionEntity companion, Entity vehicle) {
        if (vehicle == null) {
            return;
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        Vec3d direction;
        if (owner != null && owner.squaredDistanceTo(companion) > 9.0) {
            Vec3d toOwner = owner.getPos().subtract(companion.getPos());
            direction = toOwner.horizontalLengthSquared() > 0.0
                ? new Vec3d(toOwner.x, 0.0, toOwner.z).normalize()
                : Vec3d.ZERO;
        } else {
            double yawRad = Math.toRadians(owner != null ? owner.getYaw() : companion.getYaw());
            direction = new Vec3d(-Math.sin(yawRad), 0.0, Math.cos(yawRad));
        }
        if (direction.lengthSquared() <= 0.0) {
            return;
        }
        double speed = getSteerSpeed(vehicle);
        vehicle.setVelocity(direction.x * speed, vehicle.getVelocity().y, direction.z * speed);
    }

    private double getSteerSpeed(Entity vehicle) {
        if (vehicle instanceof AbstractHorseEntity) {
            return HORSE_STEER_SPEED;
        }
        if (vehicle instanceof PigEntity) {
            return PIG_STEER_SPEED;
        }
        if (vehicle instanceof StriderEntity) {
            return STRIDER_STEER_SPEED;
        }
        return 0.2;
    }

    private String describeVehicle(Entity entity) {
        if (entity == null) {
            return "none";
        }
        String type = Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
        return "type=" + type + ":pos=" + entity.getBlockX() + "," + entity.getBlockY() + "," + entity.getBlockZ();
    }

    public String emitCode(String action, String mountType, String status) {
        return "ride:" + normalize(action)
            + ":mount=" + normalize(mountType)
            + ":status=" + normalize(status);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
