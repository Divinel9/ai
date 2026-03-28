package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.HorseEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.passive.StriderEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.List;

/**
 * Horse/pig/strider mounting, steering toward owner, and dismounting.
 * Ported from UtilityRidingController.
 */
public final class RideSkill implements Skill {
    private static final double MOUNT_SEARCH_RADIUS = 16.0;
    private static final double MOUNT_APPROACH_DISTANCE_SQ = 9.0;
    private static final double APPROACH_SPEED = 1.1;
    private static final double HORSE_STEER_SPEED = 0.28;
    private static final double PIG_STEER_SPEED = 0.2;
    private static final double STRIDER_STEER_SPEED = 0.25;
    private static final int SESSION_TIMEOUT_TICKS = 600;

    private enum State { SEARCHING, APPROACHING, MOUNTING, RIDING }

    private final boolean dismountRequested;
    private State state = State.SEARCHING;
    private Entity targetMount;
    private int ticksSinceStart;

    public RideSkill() {
        this(false);
    }

    public RideSkill(boolean dismount) {
        this.dismountRequested = dismount;
    }

    @Override
    public String name() { return "ride"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("ride")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(600)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.TARGET_GONE, FailureCode.NO_PATH)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        // Read dismount flag from ctx.args if present
        if (ctx != null && ctx.args() != null && ctx.args().has("dismount")) {
            boolean dismount = ctx.args().get("dismount").getAsBoolean();
            if (dismount) {
                if (!companion.hasVehicle()) {
                    return SkillResult.success("already dismounted");
                }
                String vehicle = describeVehicle(companion.getVehicle());
                companion.stopRiding();
                return SkillResult.success("dismounted from " + vehicle);
            }
        }
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        // Dismount request
        if (this.dismountRequested) {
            if (!companion.hasVehicle()) {
                return SkillResult.success("already dismounted");
            }
            String vehicle = describeVehicle(companion.getVehicle());
            companion.stopRiding();
            return SkillResult.success("dismounted from " + vehicle);
        }

        this.ticksSinceStart++;
        if (this.ticksSinceStart > SESSION_TIMEOUT_TICKS) {
            return SkillResult.failed(FailureCode.TIMEOUT, "ride timeout", true);
        }

        // Already mounted
        if (companion.hasVehicle() && this.state != State.RIDING) {
            this.state = State.RIDING;
        }

        return switch (this.state) {
            case SEARCHING -> tickSearch(companion);
            case APPROACHING -> tickApproach(companion);
            case MOUNTING -> tickMount(companion);
            case RIDING -> tickRiding(companion);
        };
    }

    private SkillResult tickSearch(CompanionEntity companion) {
        if (companion.hasVehicle()) {
            this.state = State.RIDING;
            return SkillResult.running("already mounted on " + describeVehicle(companion.getVehicle()), 0.5f);
        }
        this.targetMount = findNearestRideableEntity(companion);
        if (this.targetMount == null) {
            return SkillResult.failed(FailureCode.TARGET_GONE, "no rideable mount nearby", true);
        }
        this.state = State.APPROACHING;
        return SkillResult.running("found mount: " + describeVehicle(this.targetMount), 0.1f);
    }

    private SkillResult tickApproach(CompanionEntity companion) {
        if (this.targetMount == null || !this.targetMount.isAlive()) {
            this.state = State.SEARCHING;
            return SkillResult.running("target lost, searching again", 0.1f);
        }
        double distSq = companion.squaredDistanceTo(this.targetMount);
        if (distSq > MOUNT_APPROACH_DISTANCE_SQ) {
            companion.getNavigation().startMovingTo(
                this.targetMount.getX(),
                this.targetMount.getY(),
                this.targetMount.getZ(),
                APPROACH_SPEED
            );
            return SkillResult.running("approaching mount, dist=" + (int) Math.sqrt(distSq), 0.2f);
        }
        companion.getNavigation().stop();
        this.state = State.MOUNTING;
        return SkillResult.running("ready to mount", 0.3f);
    }

    private SkillResult tickMount(CompanionEntity companion) {
        if (this.targetMount == null || !this.targetMount.isAlive()) {
            this.state = State.SEARCHING;
            return SkillResult.running("mount gone, searching again", 0.1f);
        }

        // Check saddle for horse (instanceof check before cast)
        if (this.targetMount instanceof AbstractHorseEntity horse) {
            if (!horse.isSaddled()) {
                boolean equipped = trySaddleFromInventory(companion);
                if (!equipped) {
                    return SkillResult.failed(FailureCode.NO_ITEM, "no saddle for horse", true);
                }
            }
        } else if (this.targetMount instanceof PigEntity pig) {
            // Check saddle for pig
            if (!pig.isSaddled()) {
                boolean equipped = trySaddleFromInventory(companion);
                if (!equipped) {
                    return SkillResult.failed(FailureCode.NO_ITEM, "no saddle for pig", true);
                }
            }
        }

        companion.swingHand(Hand.MAIN_HAND);
        companion.startRiding(this.targetMount);
        if (!companion.hasVehicle()) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "mount failed: " + describeVehicle(this.targetMount), true);
        }
        this.state = State.RIDING;
        return SkillResult.running("mounted " + describeVehicle(this.targetMount), 0.45f + 0.05f * (this.ticksSinceStart % 10));
    }

    private SkillResult tickRiding(CompanionEntity companion) {
        if (!companion.hasVehicle()) {
            return SkillResult.success("dismounted");
        }
        Entity vehicle = companion.getVehicle();
        steerTowardOwner(companion, vehicle);
        return SkillResult.running("riding " + describeVehicle(vehicle), 0.45f + 0.05f * (this.ticksSinceStart % 10));
    }

    // --- Mount detection ---

    private Entity findNearestRideableEntity(CompanionEntity companion) {
        return companion.getWorld()
            .getOtherEntities(companion, companion.getBoundingBox().expand(MOUNT_SEARCH_RADIUS),
                entity -> entity.isAlive() && isRideable(entity))
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
    }

    private boolean isRideable(Entity entity) {
        if (entity == null || !entity.isAlive()) return false;
        if (entity instanceof HorseEntity horse) return horse.isTame();
        if (entity instanceof AbstractHorseEntity abstractHorse) return abstractHorse.isTame();
        if (entity instanceof PigEntity pig) return pig.isSaddled();
        if (entity instanceof StriderEntity) return true;
        return false;
    }

    // --- Saddle handling ---

    private boolean trySaddleFromInventory(CompanionEntity companion) {
        var inv = companion.getInventoryController();
        if (inv == null) return false;
        if (inv.countMatchingTarget("saddle") <= 0) return false;
        List<ItemStack> saddles = inv.extractMatchingStacks("saddle", 1);
        if (saddles.isEmpty()) return false;

        // Actually equip the saddle on the mount
        if (this.targetMount instanceof AbstractHorseEntity horse) {
            horse.saddle(saddles.getFirst().copy(), null);
        } else if (this.targetMount instanceof PigEntity pig) {
            pig.saddle(saddles.getFirst().copy(), null);
        }

        companion.swingHand(Hand.MAIN_HAND);
        return true;
    }

    // --- Steering ---

    private void steerTowardOwner(CompanionEntity companion, Entity vehicle) {
        if (vehicle == null) return;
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
        if (direction.lengthSquared() <= 0.0) return;
        double speed = getSteerSpeed(vehicle);
        vehicle.setVelocity(direction.x * speed, vehicle.getVelocity().y, direction.z * speed);
    }

    private double getSteerSpeed(Entity vehicle) {
        if (vehicle instanceof AbstractHorseEntity) return HORSE_STEER_SPEED;
        if (vehicle instanceof PigEntity) return PIG_STEER_SPEED;
        if (vehicle instanceof StriderEntity) return STRIDER_STEER_SPEED;
        return 0.2;
    }

    private String describeVehicle(Entity entity) {
        if (entity == null) return "none";
        return Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
    }

    @Override
    public void cancel() {
        this.targetMount = null;
        this.state = State.SEARCHING;
        this.ticksSinceStart = 0;
    }
}
