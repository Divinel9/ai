package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/**
 * 낚시 스킬.
 * - 근처 물 탐색 → 낚싯대 장비 → 물 접근 → 캐스트 → 대기 → 릴 인
 * - 잡은 물고기는 인벤토리에 직접 추가
 */
public final class FishSkill implements Skill {
    private static final int WATER_SEARCH_RADIUS = 12;
    private static final double APPROACH_DIST_SQ = 9.0D;
    private static final long BASE_BITE_DELAY = 120L;
    private static final long MAX_BITE_DELAY = 300L;
    private static final long CAST_TIMEOUT = 400L;
    private static final int SESSION_TIMEOUT = 1200;

    private enum State { IDLE, APPROACHING, CASTING, WAITING, REELING }

    private State state = State.IDLE;
    private BlockPos waterPos;
    private long castTick;
    private long biteDelay;
    private int totalCatches;
    private int tickCount;

    @Override
    public String name() { return "fish"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("fish")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(2400)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        this.tickCount++;
        if (this.tickCount > SESSION_TIMEOUT) {
            String result = "caught " + this.totalCatches + " fish (timeout)";
            return this.totalCatches > 0 ? SkillResult.success(result) : SkillResult.failed(FailureCode.TIMEOUT, "fishing_timeout", true);
        }

        long currentTick = serverWorld.getTime();

        return switch (this.state) {
            case IDLE -> tickIdle(companion, serverWorld);
            case APPROACHING -> tickApproach(companion);
            case CASTING -> tickCast(companion, currentTick);
            case WAITING -> tickWait(companion, currentTick);
            case REELING -> tickReel(companion, serverWorld, currentTick);
        };
    }

    @Override
    public void cancel() {
        this.state = State.IDLE;
        this.waterPos = null;
    }

    private SkillResult tickIdle(CompanionEntity companion, ServerWorld world) {
        // Find water
        this.waterPos = findFishableWater(companion, world);
        if (this.waterPos == null) {
            return SkillResult.failed(FailureCode.TARGET_GONE, "no_water_nearby", true);
        }

        // Check for fishing rod
        if (!hasFishingRod(companion)) {
            return SkillResult.failed(FailureCode.NO_ITEM, "no_fishing_rod", true);
        }

        // Equip rod
        equipFishingRod(companion);
        this.state = State.APPROACHING;
        return SkillResult.running("found water, approaching", 0.1f);
    }

    private SkillResult tickApproach(CompanionEntity companion) {
        if (this.waterPos == null) {
            return SkillResult.failed(FailureCode.TARGET_GONE, "lost_water_target", true);
        }
        double distSq = companion.getBlockPos().getSquaredDistance(this.waterPos);
        if (distSq > APPROACH_DIST_SQ) {
            companion.getNavigation().startMovingTo(
                waterPos.getX() + 0.5, waterPos.getY(), waterPos.getZ() + 0.5, 1.0);
            return SkillResult.running("approaching water", 0.2f);
        }
        companion.getNavigation().stop();
        this.state = State.CASTING;
        return SkillResult.running("arrived at water", 0.25f);
    }

    private SkillResult tickCast(CompanionEntity companion, long currentTick) {
        companion.getLookControl().lookAt(
            waterPos.getX() + 0.5, waterPos.getY() + 0.25, waterPos.getZ() + 0.5);
        companion.swingHand(Hand.MAIN_HAND);
        this.castTick = currentTick;
        this.biteDelay = calculateBiteDelay(companion, currentTick);
        this.state = State.WAITING;
        return SkillResult.running("casting line", 0.3f);
    }

    private SkillResult tickWait(CompanionEntity companion, long currentTick) {
        long elapsed = currentTick - this.castTick;
        if (elapsed >= this.biteDelay) {
            this.state = State.REELING;
            return SkillResult.running("fish bite!", 0.7f);
        }
        if (elapsed > CAST_TIMEOUT) {
            this.state = State.CASTING;
            return SkillResult.running("recasting, no bite", 0.4f);
        }
        companion.getLookControl().lookAt(
            waterPos.getX() + 0.5, waterPos.getY() + 0.25, waterPos.getZ() + 0.5);
        return SkillResult.running("waiting for bite", 0.3f + 0.4f * Math.min(1.0f, (float) elapsed / Math.max(1, this.biteDelay)));
    }

    private SkillResult tickReel(CompanionEntity companion, ServerWorld world, long currentTick) {
        companion.swingHand(Hand.MAIN_HAND);
        ItemStack catchStack = createCatch(currentTick);
        if (catchStack.isEmpty()) {
            this.state = State.CASTING;
            return SkillResult.running("empty reel, recasting", 0.35f);
        }

        var inv = companion.getInventoryController();
        if (inv != null) {
            inv.add(catchStack);
        }
        this.totalCatches++;
        String itemName = Registries.ITEM.getId(catchStack.getItem()).getPath();
        this.state = State.CASTING;
        return SkillResult.running("caught " + itemName + " (total: " + this.totalCatches + ")", 0.8f);
    }

    private BlockPos findFishableWater(CompanionEntity companion, ServerWorld world) {
        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(
                center.add(-WATER_SEARCH_RADIUS, -3, -WATER_SEARCH_RADIUS),
                center.add(WATER_SEARCH_RADIUS, 3, WATER_SEARCH_RADIUS))) {
            if (world.getBlockState(pos).isOf(Blocks.WATER)
                && world.getBlockState(pos.up()).isAir()) {
                double dist = center.getSquaredDistance(pos);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = pos.toImmutable();
                }
            }
        }
        return best;
    }

    private boolean hasFishingRod(CompanionEntity companion) {
        var inv = companion.getInventoryController();
        if (inv == null) return false;
        return inv.countMatchingTarget("fishing_rod") > 0
            || isFishingRodEquipped(companion);
    }

    private boolean isFishingRodEquipped(CompanionEntity companion) {
        ItemStack mainhand = companion.getEquippedStack(EquipmentSlot.MAINHAND);
        return !mainhand.isEmpty()
            && Registries.ITEM.getId(mainhand.getItem()).getPath().contains("fishing_rod");
    }

    private void equipFishingRod(CompanionEntity companion) {
        if (isFishingRodEquipped(companion)) return;
        var inv = companion.getInventoryController();
        if (inv == null) return;
        var rods = inv.extractMatchingStacks("fishing_rod", 1);
        if (!rods.isEmpty()) {
            companion.equipStack(EquipmentSlot.MAINHAND, rods.getFirst());
        }
    }

    private long calculateBiteDelay(CompanionEntity companion, long currentTick) {
        long base = BASE_BITE_DELAY + Math.floorMod(currentTick * 11L + companion.getId() * 7L, 160L);
        if (companion.getWorld().isRaining()) base -= 20L;
        if (companion.getWorld().isThundering()) base -= 30L;
        return Math.max(40L, Math.min(MAX_BITE_DELAY, base));
    }

    private ItemStack createCatch(long currentTick) {
        int roll = Math.floorMod((int) currentTick, 100);
        if (roll >= 94) {
            return switch (Math.floorMod((int) currentTick, 3)) {
                case 0 -> new ItemStack(Items.NAME_TAG);
                case 1 -> new ItemStack(Items.NAUTILUS_SHELL);
                default -> new ItemStack(Items.ENCHANTED_BOOK);
            };
        }
        if (roll >= 82) {
            return switch (Math.floorMod((int) currentTick, 3)) {
                case 0 -> new ItemStack(Items.BOWL);
                case 1 -> new ItemStack(Items.LEATHER);
                default -> new ItemStack(Items.STICK);
            };
        }
        return switch (Math.floorMod((int) currentTick, 4)) {
            case 0 -> new ItemStack(Items.COD);
            case 1 -> new ItemStack(Items.SALMON);
            case 2 -> new ItemStack(Items.TROPICAL_FISH);
            default -> new ItemStack(Items.PUFFERFISH);
        };
    }
}
