package dev.aicompanion.mod.task.actionloop;

import dev.aicompanion.mod.build.BuildController;
import dev.aicompanion.mod.build.DigController;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class ActPhase {
    private final DigController digController;
    private final BuildController buildController;

    public ActPhase(DigController digController, BuildController buildController) {
        this.digController = digController;
        this.buildController = buildController;
    }

    public boolean execute(CompanionEntity companion, DecidePhase.ActionDecision decision) {
        if (companion == null || decision == null || companion.getWorld() == null) {
            return false;
        }
        return switch (decision.actionType()) {
            case IDLE -> true;
            case ATTACK -> attack(companion, decision.targetEntity());
            case MINE -> mine(companion, decision.targetPos());
            case BUILD -> build(companion, decision.targetPos(), decision.targetState());
            case PICKUP -> pickup(companion, decision.targetEntity());
            case FARM -> farm(companion, decision.targetPos());
            case EVADE, MOVE -> evade(companion, decision.targetPos());
        };
    }

    private boolean attack(CompanionEntity companion, Entity targetEntity) {
        if (!(targetEntity instanceof LivingEntity target) || !target.isAlive() || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            companion.setTarget(null);
            return true;
        }
        companion.setTarget(target);
        companion.getLookControl().lookAt(target, 30.0F, 30.0F);
        if (companion.squaredDistanceTo(target) > 12.25D) {
            companion.getNavigation().startMovingTo(target, 1.15D);
            return false;
        }
        companion.swingHand(Hand.MAIN_HAND);
        companion.tryAttack(serverWorld, target);
        return !target.isAlive() || companion.squaredDistanceTo(target) <= 16.0D;
    }

    private boolean mine(CompanionEntity companion, BlockPos pos) {
        if (pos == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return true;
        }
        if (companion.squaredDistanceTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D) > 12.25D) {
            companion.getNavigation().startMovingTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 1.0D);
            return false;
        }
        if (this.digController != null) {
            this.digController.startMining(companion, pos);
            this.digController.tick(companion);
            return serverWorld.getBlockState(pos).isAir() || this.digController.isMining();
        }
        companion.swingHand(Hand.MAIN_HAND);
        return serverWorld.breakBlock(pos, true, companion);
    }

    private boolean build(CompanionEntity companion, BlockPos pos, BlockState state) {
        if (pos == null || state == null || state.isAir()) {
            return true;
        }
        if (this.buildController == null) {
            companion.getWorld().setBlockState(pos, state);
            companion.swingHand(Hand.MAIN_HAND);
            return true;
        }
        return this.buildController.placeSingleBlock(companion, pos, state);
    }

    private boolean pickup(CompanionEntity companion, Entity targetEntity) {
        if (!(targetEntity instanceof ItemEntity item) || !item.isAlive()) {
            return true;
        }
        if (companion.squaredDistanceTo(item) > 4.0D) {
            companion.getNavigation().startMovingTo(item, 1.0D);
            return false;
        }
        companion.getInventoryController().add(item.getStack().copy());
        item.discard();
        companion.swingHand(Hand.MAIN_HAND);
        return true;
    }

    private boolean farm(CompanionEntity companion, BlockPos pos) {
        if (pos == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return true;
        }
        if (companion.squaredDistanceTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D) > 12.25D) {
            companion.getNavigation().startMovingTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 1.0D);
            return false;
        }
        companion.swingHand(Hand.MAIN_HAND);
        BlockState current = serverWorld.getBlockState(pos);
        if (current.getBlock() instanceof net.minecraft.block.CropBlock crop) {
            Integer age = current.contains(net.minecraft.state.property.Properties.AGE_7) ? current.get(net.minecraft.state.property.Properties.AGE_7) : null;
            if (age != null && age >= crop.getMaxAge()) {
                List<net.minecraft.item.ItemStack> drops = net.minecraft.block.Block.getDroppedStacks(current, serverWorld, pos, serverWorld.getBlockEntity(pos), companion, companion.getMainHandStack());
                serverWorld.breakBlock(pos, false, companion);
                drops.forEach(companion.getInventoryController()::add);
                serverWorld.setBlockState(pos, crop.getDefaultState());
                damageMainHand(companion);
                return true;
            }
            return true;
        }
        if (current.isOf(Blocks.DIRT) || current.isOf(Blocks.GRASS_BLOCK)) {
            serverWorld.setBlockState(pos, Blocks.FARMLAND.getDefaultState());
            return true;
        }
        if (current.isOf(Blocks.FARMLAND) && serverWorld.getBlockState(pos.up()).isAir()) {
            companion.getInventoryController().extractPlantableCrop("wheat")
                .ifPresent(planting -> serverWorld.setBlockState(pos.up(), planting.cropState()));
            return true;
        }
        return true;
    }

    private boolean evade(CompanionEntity companion, BlockPos targetPos) {
        if (targetPos == null) {
            return true;
        }
        companion.getNavigation().startMovingTo(targetPos.getX() + 0.5D, targetPos.getY(), targetPos.getZ() + 0.5D, 1.2D);
        return companion.squaredDistanceTo(targetPos.getX() + 0.5D, targetPos.getY(), targetPos.getZ() + 0.5D) <= 6.25D;
    }

    private static void damageMainHand(CompanionEntity companion) {
        if (companion == null) {
            return;
        }
        net.minecraft.item.ItemStack tool = companion.getMainHandStack();
        if (tool.isEmpty() || !tool.isDamageable()) {
            return;
        }
        tool.damage(1, companion, EquipmentSlot.MAINHAND);
    }
}
