package dev.aicompanion.mod.task.actionloop;

import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.build.BuildController;
import dev.aicompanion.mod.build.DigController;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class DecidePhase {
    public ActionDecision execute(
        CompanionEntity companion,
        ScanPhase.ScanResult scanResult,
        DigController digController,
        BuildController buildController
    ) {
        if (companion == null || scanResult == null) {
            return ActionDecision.idle("loop:decide:none");
        }
        Optional<ScanPhase.VisibleBlock> lava = scanResult.nearestBlockOfKind("lava");
        if (lava.isPresent()) {
            BlockPos retreat = retreatFrom(companion.getPos(), lava.get().pos());
            return ActionDecision.of(ActionType.EVADE, retreat, null, null, "loop:danger:lava");
        }
        CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();
        if (directive != CompanionDirective.COMBAT_SUPPORT && scanResult.nearestHostile().isPresent()) {
            HostileEntity hostile = scanResult.nearestHostile().get();
            return ActionDecision.of(ActionType.ATTACK, hostile.getBlockPos(), hostile, null, "loop:danger:hostile");
        }
        if (directive == CompanionDirective.COMBAT_SUPPORT) {
            return scanResult.nearestHostile()
                .map(hostile -> ActionDecision.of(ActionType.ATTACK, hostile.getBlockPos(), hostile, null, "loop:combat:engage"))
                .orElse(ActionDecision.idle("loop:combat:idle"));
        }
        if (directive == CompanionDirective.DIG_TERRAIN) {
            String requestedTask = companion.getBehaviorSettings().getRequestedTerrainTask();
            Optional<ScanPhase.VisibleBlock> digTarget = scanResult.blocks().stream()
                .filter(block -> DigController.matchesRequestedTerrain(block.state(), requestedTask))
                .findFirst();
            if (digTarget.isPresent()) {
                return ActionDecision.of(ActionType.MINE, digTarget.get().pos(), null, digTarget.get().state(), "loop:dig:target");
            }
            return ActionDecision.idle("loop:dig:no_target");
        }
        if (directive == CompanionDirective.BUILD_STRUCTURE) {
            BlockPos nextPos = buildController == null ? null : buildController.peekNextPlacementPosition();
            BlockState nextState = buildController == null ? null : buildController.peekNextPlacementState();
            if (nextPos != null && nextState != null && !nextState.isAir()) {
                return ActionDecision.of(ActionType.BUILD, nextPos, null, nextState, "loop:build:next");
            }
            return ActionDecision.idle("loop:build:idle");
        }
        if (directive == CompanionDirective.GATHER_RESOURCE) {
            Optional<ItemEntity> drop = scanResult.nearestDrop();
            if (drop.isPresent()) {
                return ActionDecision.of(ActionType.PICKUP, drop.get().getBlockPos(), drop.get(), null, "loop:gather:pickup");
            }
            String requested = normalize(companion.getBehaviorSettings().getRequestedResource());
            Optional<ScanPhase.VisibleBlock> crop = scanResult.nearestBlockOfKind("crop");
            if ((requested.contains("crop") || requested.contains("wheat") || requested.contains("carrot") || requested.contains("potato")) && crop.isPresent()) {
                return ActionDecision.of(ActionType.FARM, crop.get().pos(), null, crop.get().state(), "loop:gather:crop");
            }
            Optional<ScanPhase.VisibleBlock> wood = scanResult.nearestBlockOfKind("wood");
            if ((requested.contains("wood") || requested.contains("log") || requested.contains("tree")) && wood.isPresent()) {
                return ActionDecision.of(ActionType.MINE, wood.get().pos(), null, wood.get().state(), "loop:gather:wood");
            }
            Optional<ScanPhase.VisibleBlock> ore = scanResult.nearestBlockOfKind("ore");
            if (ore.isPresent()) {
                return ActionDecision.of(ActionType.MINE, ore.get().pos(), null, ore.get().state(), "loop:gather:ore");
            }
            return ActionDecision.idle("loop:gather:idle");
        }
        if (directive == CompanionDirective.FARMING_ASSIST) {
            Optional<ScanPhase.VisibleBlock> crop = scanResult.nearestBlockOfKind("crop");
            if (crop.isPresent()) {
                return ActionDecision.of(ActionType.FARM, crop.get().pos(), null, crop.get().state(), "loop:farm:crop");
            }
            Optional<ScanPhase.VisibleBlock> ground = scanResult.nearestBlockOfKind("farm_ground");
            if (ground.isPresent()) {
                return ActionDecision.of(ActionType.FARM, ground.get().pos(), null, ground.get().state(), "loop:farm:ground");
            }
            return ActionDecision.idle("loop:farm:idle");
        }
        return ActionDecision.idle("loop:idle");
    }

    private static BlockPos retreatFrom(Vec3d current, BlockPos hazard) {
        Vec3d away = current.subtract(Vec3d.ofCenter(hazard));
        if (away.lengthSquared() <= 0.01D) {
            away = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        return BlockPos.ofFloored(current.add(away.normalize().multiply(4.0D)));
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }

    public enum ActionType {
        IDLE,
        MOVE,
        ATTACK,
        MINE,
        BUILD,
        PICKUP,
        FARM,
        EVADE
    }

    public record ActionDecision(
        ActionType actionType,
        BlockPos targetPos,
        net.minecraft.entity.Entity targetEntity,
        BlockState targetState,
        String reason
    ) {
        public static ActionDecision idle(String reason) {
            return new ActionDecision(ActionType.IDLE, null, null, null, reason == null ? "" : reason);
        }

        public static ActionDecision of(ActionType actionType, BlockPos targetPos, net.minecraft.entity.Entity targetEntity, BlockState targetState, String reason) {
            return new ActionDecision(actionType, targetPos == null ? null : targetPos.toImmutable(), targetEntity, targetState, reason == null ? "" : reason);
        }

        public boolean requiresMovement(CompanionEntity companion) {
            if (companion == null || this.actionType == ActionType.IDLE) {
                return false;
            }
            if (this.targetEntity != null) {
                return companion.squaredDistanceTo(this.targetEntity) > 6.25D;
            }
            if (this.targetPos == null) {
                return false;
            }
            return companion.squaredDistanceTo(this.targetPos.getX() + 0.5D, this.targetPos.getY(), this.targetPos.getZ() + 0.5D) > 6.25D;
        }
    }
}
