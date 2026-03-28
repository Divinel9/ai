package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.vehicle.AbstractMinecartEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Follow the owner with formation positioning, teleport-when-far,
 * boat auto-boarding, and progressive stuck recovery.
 */
public final class FollowSkill implements Skill {

    // --- distance thresholds (adapted dynamically based on player speed) ---
    private static final double CLOSE_DISTANCE_SQ_WALK = 9.0D;      // 3 blocks - player walking
    private static final double CLOSE_DISTANCE_SQ_SNEAK = 4.0D;     // 2 blocks - player sneaking
    private static final double CLOSE_DISTANCE_SQ_SPRINT = 49.0D;   // 7 blocks - player sprinting
    private static final double FAR_DISTANCE_SQ = 144.0D;           // 12 blocks - sprint
    private static final double TELEPORT_DISTANCE_SQ = 576.0D;      // 24 blocks - teleport

    // --- formation ---
    private static final float FORMATION_ANGLE_OFFSET = -135.0F; // behind-left
    private static final double FORMATION_DISTANCE = 3.0;
    private static final int FORMATION_UPDATE_INTERVAL = 10;

    // --- stuck recovery thresholds ---
    private static final int STUCK_REROUTE_TICKS = 20;
    private static final int STUCK_JUMP_TICKS = 35;
    private static final int STUCK_BREAK_TICKS = 50;
    private static final int STUCK_SWEEP_TICKS = 80;

    // --- boat / minecart ---
    private static final double BOAT_DETECT_RANGE_SQ = 36.0D; // 6 blocks
    private static final double MINECART_DETECT_RANGE_SQ = 25.0D; // 5 blocks
    private static final int BOAT_CHECK_INTERVAL = 10;
    private static final int MINECART_CHECK_INTERVAL = 15;

    // --- path recalculation throttle ---
    private static final double PATH_RETARGET_THRESHOLD_SQ = 4.0D; // 2 blocks^2

    private Vec3d lastPos = Vec3d.ZERO;
    private int stationaryTicks;
    private int formationCooldown;
    private int boatCheckCooldown;
    private int minecartCheckCooldown;
    private Vec3d lastOwnerPos = Vec3d.ZERO;
    private double ownerSpeedSq;
    private double lastPathTargetX;
    private double lastPathTargetY;
    private double lastPathTargetZ;

    @Override
    public String name() {
        return "follow";
    }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("follow")
            .controls(ControlLane.MOVE, ControlLane.LOOK)
            .timeoutTicks(Integer.MAX_VALUE)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.STUCK, FailureCode.NO_PATH, FailureCode.TARGET_GONE)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            return SkillResult.failed(FailureCode.TARGET_GONE, "no_owner", true);
        }

        // --- boat auto-boarding ---
        if (tickBoatLogic(companion, owner)) {
            return SkillResult.running("riding boat with owner", 0.80f);
        }

        // --- minecart auto-boarding ---
        if (tickMinecartLogic(companion, owner)) {
            return SkillResult.running("riding minecart with owner", 0.80f);
        }

        // --- detect player movement speed ---
        Vec3d ownerPos = owner.getPos();
        this.ownerSpeedSq = ownerPos.squaredDistanceTo(this.lastOwnerPos);
        this.lastOwnerPos = ownerPos;
        boolean ownerSprinting = owner.isSprinting();
        boolean ownerSneaking = owner.isSneaking();

        // Adapt close distance based on player movement
        double closeDistSq;
        if (ownerSneaking) {
            closeDistSq = CLOSE_DISTANCE_SQ_SNEAK;
            companion.setSneaking(true);
            companion.setSprinting(false);
        } else if (ownerSprinting) {
            closeDistSq = CLOSE_DISTANCE_SQ_SPRINT;
            companion.setSneaking(false);
            companion.setSprinting(true);
        } else {
            closeDistSq = CLOSE_DISTANCE_SQ_WALK;
            companion.setSneaking(false);
            companion.setSprinting(false);
        }

        double distSq = companion.squaredDistanceTo(owner);

        // --- teleport when too far ---
        if (distSq > TELEPORT_DISTANCE_SQ) {
            teleportNearOwner(companion, owner);
            return SkillResult.running("teleported to owner", 0.90f);
        }

        // --- close enough: idle but stay in follow ---
        if (distSq <= closeDistSq) {
            companion.getNavigation().stop();
            resetStuck(companion);
            return SkillResult.running("near owner", computeProgress(distSq));
        }

        // --- stuck detection ---
        if (companion.getPos().squaredDistanceTo(this.lastPos) < 0.01D) {
            this.stationaryTicks++;
        } else {
            this.stationaryTicks = 0;
            this.lastPos = companion.getPos();
        }

        // --- progressive stuck recovery ---
        Vec3d moveTarget = computeFormationTarget(owner);
        if (this.stationaryTicks == STUCK_REROUTE_TICKS) {
            companion.getNavigation().startMovingTo(moveTarget.x, moveTarget.y, moveTarget.z, 1.08);
            return SkillResult.running("stuck recovery: reroute", computeProgress(distSq));
        } else if (this.stationaryTicks == STUCK_JUMP_TICKS) {
            companion.jump();
            companion.getNavigation().startMovingTo(moveTarget.x, moveTarget.y, moveTarget.z, 1.12);
            return SkillResult.running("stuck recovery: jump", computeProgress(distSq));
        } else if (this.stationaryTicks == STUCK_BREAK_TICKS) {
            tryBreakObstacleToward(companion, owner.getBlockPos());
            companion.getNavigation().startMovingTo(moveTarget.x, moveTarget.y, moveTarget.z, 1.16);
            return SkillResult.running("stuck recovery: break obstacle", computeProgress(distSq));
        } else if (this.stationaryTicks >= STUCK_SWEEP_TICKS) {
            // sweep for walkable or just teleport
            if (!sweepToWalkable(companion)) {
                teleportNearOwner(companion, owner);
            }
            resetStuck(companion);
            return SkillResult.running("stuck recovery: sweep/teleport", computeProgress(distSq));
        }

        // --- formation following ---
        this.formationCooldown--;
        if (this.formationCooldown <= 0) {
            this.formationCooldown = FORMATION_UPDATE_INTERVAL;
            Vec3d formPos = computeFormationTarget(owner);
            double formDistSq = companion.getPos().squaredDistanceTo(formPos);
            if (formDistSq > 2.25) { // 1.5^2
                // Only recalculate path if the target has moved more than 2 blocks
                double dxPath = formPos.x - this.lastPathTargetX;
                double dyPath = formPos.y - this.lastPathTargetY;
                double dzPath = formPos.z - this.lastPathTargetZ;
                boolean targetMoved = (dxPath * dxPath + dyPath * dyPath + dzPath * dzPath) > PATH_RETARGET_THRESHOLD_SQ;
                if (targetMoved) {
                    double speed;
                    if (ownerSprinting) {
                        speed = 1.4; // sprint to keep up
                    } else if (ownerSneaking) {
                        speed = 0.5; // slow sneak
                    } else {
                        speed = distSq > FAR_DISTANCE_SQ ? 1.3 : (formDistSq > 36.0 ? 1.0 : 0.7);
                    }
                    companion.getNavigation().startMovingTo(formPos.x, formPos.y, formPos.z, speed);
                    this.lastPathTargetX = formPos.x;
                    this.lastPathTargetY = formPos.y;
                    this.lastPathTargetZ = formPos.z;
                }
            }
        } else {
            // fallback: just move toward owner
            double speed;
            if (ownerSprinting) {
                speed = 1.4;
            } else if (ownerSneaking) {
                speed = 0.5;
            } else {
                speed = distSq > FAR_DISTANCE_SQ ? 1.3 : 1.0;
            }
            companion.getNavigation().startMovingTo(owner, speed);
        }

        return SkillResult.running("following dist=" + Math.round(Math.sqrt(distSq)), computeProgress(distSq));
    }

    // ──────────────── formation ────────────────

    private Vec3d computeFormationTarget(ServerPlayerEntity owner) {
        float yaw = owner.getYaw() + FORMATION_ANGLE_OFFSET;
        float rad = yaw * ((float) Math.PI / 180.0F);
        double offsetX = -MathHelper.sin(rad) * FORMATION_DISTANCE;
        double offsetZ = MathHelper.cos(rad) * FORMATION_DISTANCE;
        return owner.getPos().add(offsetX, 0, offsetZ);
    }

    // ──────────────── teleport ────────────────

    private void teleportNearOwner(CompanionEntity companion, ServerPlayerEntity owner) {
        // Find a safe spot near the owner
        BlockPos ownerPos = owner.getBlockPos();
        for (BlockPos candidate : BlockPos.iterate(
                ownerPos.add(-2, -1, -2), ownerPos.add(2, 1, 2))) {
            BlockState feet = companion.getWorld().getBlockState(candidate);
            BlockState head = companion.getWorld().getBlockState(candidate.up());
            BlockState ground = companion.getWorld().getBlockState(candidate.down());
            if (!feet.blocksMovement() && !head.blocksMovement() && ground.blocksMovement()) {
                companion.teleport(candidate.getX() + 0.5, candidate.getY(), candidate.getZ() + 0.5, true);
                resetStuck(companion);
                return;
            }
        }
        // fallback: teleport directly to owner
        companion.teleport(owner.getX(), owner.getY(), owner.getZ(), true);
        resetStuck(companion);
    }

    // ──────────────── boat auto-boarding ────────────────

    private boolean tickBoatLogic(CompanionEntity companion, ServerPlayerEntity owner) {
        // Already riding a boat
        if (companion.hasVehicle() && companion.getVehicle() instanceof BoatEntity) {
            // Exit if owner is no longer in a boat
            if (!owner.hasVehicle() || !(owner.getVehicle() instanceof BoatEntity)) {
                companion.stopRiding();
                return false;
            }
            return true;
        }

        // Owner is in a boat but companion is not
        if (owner.hasVehicle() && owner.getVehicle() instanceof BoatEntity ownerBoat) {
            this.boatCheckCooldown--;
            if (this.boatCheckCooldown > 0) return false;
            this.boatCheckCooldown = BOAT_CHECK_INTERVAL;

            if (companion.squaredDistanceTo(ownerBoat) < BOAT_DETECT_RANGE_SQ) {
                // Find a nearby empty boat
                BoatEntity nearbyBoat = companion.getWorld().getEntitiesByClass(
                        BoatEntity.class,
                        companion.getBoundingBox().expand(6.0),
                        b -> b != ownerBoat && b.getPassengerList().isEmpty()
                ).stream().min(Comparator.comparingDouble(companion::squaredDistanceTo)).orElse(null);

                if (nearbyBoat != null) {
                    double boatDist = companion.squaredDistanceTo(nearbyBoat);
                    if (boatDist < 4.0) {
                        companion.startRiding(nearbyBoat);
                        return true;
                    } else {
                        companion.getNavigation().startMovingTo(
                                nearbyBoat.getX(), nearbyBoat.getY(), nearbyBoat.getZ(), 1.0);
                    }
                }
            }
        }
        return false;
    }

    // ──────────────── minecart auto-boarding ────────────────

    private boolean tickMinecartLogic(CompanionEntity companion, ServerPlayerEntity owner) {
        // Already riding a minecart
        if (companion.hasVehicle() && companion.getVehicle() instanceof AbstractMinecartEntity) {
            // Exit if owner is no longer in a minecart
            if (!owner.hasVehicle() || !(owner.getVehicle() instanceof AbstractMinecartEntity)) {
                companion.stopRiding();
                return false;
            }
            return true;
        }

        // Owner is in a minecart but companion is not
        if (owner.hasVehicle() && owner.getVehicle() instanceof AbstractMinecartEntity) {
            this.minecartCheckCooldown--;
            if (this.minecartCheckCooldown > 0) return false;
            this.minecartCheckCooldown = MINECART_CHECK_INTERVAL;

            if (companion.squaredDistanceTo(owner.getVehicle()) < MINECART_DETECT_RANGE_SQ) {
                // Find a nearby empty minecart
                AbstractMinecartEntity nearbyCart = companion.getWorld().getEntitiesByClass(
                        AbstractMinecartEntity.class,
                        companion.getBoundingBox().expand(5.0),
                        c -> c != owner.getVehicle() && c.getPassengerList().isEmpty()
                ).stream().min(Comparator.comparingDouble(companion::squaredDistanceTo)).orElse(null);

                if (nearbyCart != null) {
                    double cartDist = companion.squaredDistanceTo(nearbyCart);
                    if (cartDist < 4.0) {
                        companion.startRiding(nearbyCart);
                        return true;
                    } else {
                        companion.getNavigation().startMovingTo(
                                nearbyCart.getX(), nearbyCart.getY(), nearbyCart.getZ(), 1.0);
                    }
                }
            }
        }
        return false;
    }

    // ──────────────── obstacle breaking ────────────────

    private void tryBreakObstacleToward(CompanionEntity companion, BlockPos targetPos) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) return;
        Vec3d offset = new Vec3d(
                targetPos.getX() + 0.5 - companion.getX(),
                0.0,
                targetPos.getZ() + 0.5 - companion.getZ());
        if (offset.lengthSquared() < 0.25) return;
        Vec3d normalized = offset.normalize();
        BlockPos feetPos = BlockPos.ofFloored(
                companion.getX() + normalized.x * 0.9,
                companion.getY(),
                companion.getZ() + normalized.z * 0.9);
        if (!tryBreakBlock(companion, serverWorld, feetPos)) {
            tryBreakBlock(companion, serverWorld, feetPos.up());
        }
    }

    private boolean tryBreakBlock(CompanionEntity companion, ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.isAir() || !state.blocksMovement()
                || !state.getFluidState().isEmpty()
                || state.isOf(Blocks.BEDROCK)) {
            return false;
        }
        // If it's a door or fence gate, open it instead of breaking it
        if (state.getBlock() instanceof DoorBlock door) {
            if (!state.getBlock().getTranslationKey().contains("iron")) {
                try {
                    if (!state.get(DoorBlock.OPEN)) {
                        world.setBlockState(pos, state.with(DoorBlock.OPEN, true));
                        BlockPos other = state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos.up() : pos.down();
                        BlockState otherState = world.getBlockState(other);
                        if (otherState.getBlock() instanceof DoorBlock) {
                            world.setBlockState(other, otherState.with(DoorBlock.OPEN, true));
                        }
                        return true;
                    }
                } catch (Exception ignored) {
                    AiCompanionMod.LOGGER.debug("[FollowSkill] Swallowed exception", ignored);
                }
            }
            return false;
        }
        if (state.getBlock() instanceof FenceGateBlock) {
            try {
                if (!state.get(FenceGateBlock.OPEN)) {
                    world.setBlockState(pos, state.with(FenceGateBlock.OPEN, true));
                    return true;
                }
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[FollowSkill] Swallowed exception", ignored);
            }
            return false;
        }
        companion.swingHand(Hand.MAIN_HAND);
        return world.breakBlock(pos, false, companion);
    }

    // ──────────────── sweep for walkable ────────────────

    private boolean sweepToWalkable(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        for (BlockPos candidate : BlockPos.iterate(
                center.add(-3, -1, -3), center.add(3, 1, 3))) {
            BlockState feet = companion.getWorld().getBlockState(candidate);
            BlockState head = companion.getWorld().getBlockState(candidate.up());
            BlockState ground = companion.getWorld().getBlockState(candidate.down());
            if (!feet.blocksMovement() && !head.blocksMovement() && ground.blocksMovement()) {
                companion.getNavigation().startMovingTo(
                        candidate.getX() + 0.5, candidate.getY(), candidate.getZ() + 0.5, 1.16);
                return true;
            }
        }
        return false;
    }

    /** Distance-based progress: close to owner => high progress, far => low. Clamped [0.01, 0.99]. */
    private static float computeProgress(double distSq) {
        // Map distance: 0 => 0.99, TELEPORT_DISTANCE_SQ => 0.01
        float raw = 1.0f - (float)(distSq / TELEPORT_DISTANCE_SQ);
        return Math.max(0.01f, Math.min(0.99f, raw));
    }

    private void resetStuck(CompanionEntity companion) {
        this.stationaryTicks = 0;
        this.lastPos = companion.getPos();
    }
}
