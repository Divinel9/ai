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
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

import java.util.Comparator;

/**
 * 소에게서 우유를 짜는 스킬.
 * - CowEntity 탐색
 * - 빈 양동이(BUCKET) 필요
 * - 양동이 소모 → 우유 양동이(MILK_BUCKET) 인벤토리 추가
 */
public final class MilkSkill implements Skill {
    private static final double REACH_SQ = 9.0D;
    private static final double SCAN_RADIUS = 12.0D;

    private int milked;
    private CowEntity currentTarget;

    @Override
    public String name() { return "milk"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("milk")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(600)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM, FailureCode.TARGET_GONE)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed("not_server_world");
        }

        var inv = companion.getInventoryController();
        if (inv == null) {
            return SkillResult.failed("no_inventory");
        }

        if (inv.countMatchingTarget("bucket") <= 0) {
            return this.milked > 0
                ? SkillResult.success("milked " + this.milked + " cows (no more buckets)")
                : SkillResult.failed("no_bucket");
        }

        if (this.currentTarget == null || !this.currentTarget.isAlive()) {
            this.currentTarget = findCow(companion);
            if (this.currentTarget == null) {
                return this.milked > 0
                    ? SkillResult.success("milked " + this.milked + " cows")
                    : SkillResult.failed("no_cow_found");
            }
        }

        double distSq = companion.squaredDistanceTo(this.currentTarget);
        if (distSq > REACH_SQ) {
            companion.getNavigation().startMovingTo(
                this.currentTarget.getX(), this.currentTarget.getY(), this.currentTarget.getZ(), 1.0);
            return SkillResult.running("approaching cow");
        }

        // Milk the cow
        companion.swingHand(Hand.MAIN_HAND);
        inv.extractMatchingStacks("bucket", 1);
        inv.add(new ItemStack(Items.MILK_BUCKET));
        this.milked++;
        this.currentTarget = null;

        return SkillResult.running("milked cow (total: " + this.milked + ")");
    }

    private CowEntity findCow(CompanionEntity companion) {
        return companion.getWorld()
            .getEntitiesByClass(
                CowEntity.class,
                companion.getBoundingBox().expand(SCAN_RADIUS),
                entity -> entity.isAlive() && companion.canSee(entity))
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
    }
}
