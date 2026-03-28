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

    private static final int SEARCH_TIMEOUT_TICKS = 40;
    private int milked;
    private CowEntity currentTarget;
    private int searchTicks;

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
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        var inv = companion.getInventoryController();
        if (inv == null) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_inventory", false);
        }

        if (inv.countMatchingTarget("bucket") <= 0) {
            return this.milked > 0
                ? SkillResult.success("milked " + this.milked + " cows (no more buckets)")
                : SkillResult.failed(FailureCode.NO_ITEM, "no_bucket", true);
        }

        if (this.currentTarget == null || !this.currentTarget.isAlive()) {
            this.currentTarget = findCow(companion);
            if (this.currentTarget == null) {
                if (this.milked > 0) {
                    return SkillResult.success("milked " + this.milked + " cows");
                }
                this.searchTicks++;
                if (this.searchTicks >= SEARCH_TIMEOUT_TICKS) {
                    return SkillResult.failed(FailureCode.TARGET_GONE, "no_cow_found", true);
                }
                return SkillResult.running("searching for cow", (float) this.searchTicks / SEARCH_TIMEOUT_TICKS * 0.3f);
            }
            this.searchTicks = 0;
        }

        double distSq = companion.squaredDistanceTo(this.currentTarget);
        if (distSq > REACH_SQ) {
            companion.getNavigation().startMovingTo(
                this.currentTarget.getX(), this.currentTarget.getY(), this.currentTarget.getZ(), 1.0);
            return SkillResult.running("approaching cow", Math.max(0.01f, Math.min(0.99f, (float) this.milked * 0.3f)));
        }

        // Milk the cow
        companion.swingHand(Hand.MAIN_HAND);
        inv.extractMatchingStacks("bucket", 1);
        inv.add(new ItemStack(Items.MILK_BUCKET));
        this.milked++;
        this.currentTarget = null;

        return SkillResult.running("milked cow (total: " + this.milked + ")", Math.max(0.01f, Math.min(0.99f, (float) this.milked * 0.3f)));
    }

    @Override
    public void cancel() {
        this.milked = 0;
        this.currentTarget = null;
        this.searchTicks = 0;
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
