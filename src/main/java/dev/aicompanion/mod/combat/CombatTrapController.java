package dev.aicompanion.mod.combat;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class CombatTrapController {
    private static final int TRAP_COOLDOWN_TICKS = 200;
    private static final int MOB_GROUP_THRESHOLD = 4;
    private static final double TRAP_SCAN_RANGE = 8.0D;
    private static final int PIT_DEPTH = 2;
    private int cooldown;

    public TrapPlan plan(
        boolean inCombat,
        int nearbyHostiles,
        boolean existingTrapNearby,
        boolean nearbyLava,
        boolean nearbyWater,
        boolean nearbySoulSand,
        boolean canDigPit,
        int tntCount,
        int cobwebCount
    ) {
        if (!inCombat) {
            return TrapPlan.none("trap:no_target");
        }
        if (this.cooldown > 0) {
            return TrapPlan.none("trap:cooldown");
        }
        if (existingTrapNearby) {
            return new TrapPlan(true, false, "", "combat:trap:avoid_existing");
        }
        if (nearbyHostiles >= MOB_GROUP_THRESHOLD && tntCount > 0) {
            return new TrapPlan(false, true, "tnt", "combat:trap:deploy_tnt");
        }
        if (nearbyLava) {
            return new TrapPlan(false, true, "", "combat:trap:lure_lava");
        }
        if (nearbyWater && nearbySoulSand) {
            return new TrapPlan(false, true, "", "combat:trap:slow_field");
        }
        if (canDigPit && cobwebCount > 0) {
            return new TrapPlan(false, true, "cobweb", "combat:trap:pit_web");
        }
        return TrapPlan.none("combat:trap:idle");
    }

    public String tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) {
                this.cooldown--;
                return "trap:cooldown";
            }
            if (companion.getTarget() == null) {
                return "trap:no_target";
            }

            World world = companion.getWorld();
            BlockPos pos = companion.getBlockPos();

            if (detectExistingTrap(world, pos)) {
                return "trap:detected:avoid";
            }

            int nearbyHostiles = countNearbyHostiles(companion);

            if (nearbyHostiles >= MOB_GROUP_THRESHOLD) {
                if (hasBlock(companion, Blocks.TNT)) {
                    this.cooldown = TRAP_COOLDOWN_TICKS;
                    return "trap:suggest:tnt:group_" + nearbyHostiles;
                }
            }

            if (hasNearbyLava(world, pos)) {
                this.cooldown = TRAP_COOLDOWN_TICKS;
                return "trap:suggest:lure_to_lava";
            }

            if (hasNearbyWater(world, pos) && hasSoulSand(world, pos)) {
                this.cooldown = TRAP_COOLDOWN_TICKS;
                return "trap:suggest:slowness_trap";
            }

            if (canDigPit(world, pos)) {
                this.cooldown = TRAP_COOLDOWN_TICKS;
                return "trap:suggest:pit_trap";
            }

            return "trap:idle";
        } catch (Exception e) {
            return "trap:error";
        }
    }

    public String execute(CompanionEntity companion, TrapPlan plan) {
        if (companion == null || plan == null) {
            return "combat:trap:idle";
        }
        if (plan.shouldAvoid()) {
            BlockPos retreat = companion.getBlockPos().add(2, 0, 2);
            companion.getNavigation().startMovingTo(retreat.getX(), retreat.getY(), retreat.getZ(), 1.1D);
            return plan.summaryCode();
        }
        if (plan.shouldDeploy()) {
            this.cooldown = TRAP_COOLDOWN_TICKS;
            if (!plan.inventoryTarget().isBlank()) {
                ItemStack extracted = companion.getInventoryController().extractMatchingStacks(plan.inventoryTarget(), 1).stream()
                    .findFirst()
                    .orElse(ItemStack.EMPTY);
                if (!extracted.isEmpty()) {
                    companion.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, extracted.copy());
                    companion.swingHand(net.minecraft.util.Hand.MAIN_HAND);
                }
            }
            return plan.summaryCode();
        }
        return plan.summaryCode();
    }

    private boolean detectExistingTrap(World world, BlockPos pos) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                BlockPos check = pos.add(dx, -1, dz);
                if (world.getBlockState(check).isAir() && world.getBlockState(check.down()).isAir()) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hasBlock(CompanionEntity companion, net.minecraft.block.Block block) {
        if (companion == null || block == null) {
            return false;
        }
        String blockId = net.minecraft.registry.Registries.BLOCK.getId(block).getPath();
        return companion.getInventoryController().countMatchingTarget(blockId) > 0;
    }

    private boolean hasNearbyLava(World world, BlockPos pos) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    if (world.getBlockState(pos.add(dx, dy, dz)).isOf(Blocks.LAVA)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean hasNearbyWater(World world, BlockPos pos) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    if (world.getBlockState(pos.add(dx, dy, dz)).isOf(Blocks.WATER)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean hasSoulSand(World world, BlockPos pos) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (world.getBlockState(pos.add(dx, -1, dz)).isOf(Blocks.SOUL_SAND)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean canDigPit(World world, BlockPos pos) {
        BlockPos below = pos.down();
        for (int i = 0; i < PIT_DEPTH; i++) {
            if (world.getBlockState(below.down(i)).getHardness(world, below.down(i)) < 0) {
                return false;
            }
        }
        return true;
    }

    private int countNearbyHostiles(CompanionEntity companion) {
        return (int) companion.getWorld().getOtherEntities(companion,
            companion.getBoundingBox().expand(TRAP_SCAN_RANGE),
            e -> e instanceof net.minecraft.entity.mob.HostileEntity).size();
    }

    public record TrapPlan(boolean shouldAvoid, boolean shouldDeploy, String inventoryTarget, String summaryCode) {
        public static TrapPlan none(String summaryCode) {
            return new TrapPlan(false, false, "", summaryCode);
        }
    }
}
