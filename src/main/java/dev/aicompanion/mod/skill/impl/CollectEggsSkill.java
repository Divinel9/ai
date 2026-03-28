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
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

import java.util.Comparator;

/**
 * 바닥에 떨어진 달걀을 수집하는 스킬.
 * - ItemEntity 중 EGG인 것을 스캔
 * - 접근 후 인벤토리에 추가, 엔티티 제거
 */
public final class CollectEggsSkill implements Skill {
    private static final double SCAN_RADIUS = 16.0D;
    private static final double PICKUP_DIST_SQ = 4.0D;

    private static final int SEARCH_TIMEOUT_TICKS = 40;
    private int collected;
    private ItemEntity currentTarget;
    private int searchTicks;

    @Override
    public String name() { return "collect_eggs"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("collect_eggs")
            .controls(ControlLane.MOVE, ControlLane.LOOK)
            .timeoutTicks(600)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.INVENTORY_FULL)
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

        if (this.currentTarget == null || !this.currentTarget.isAlive()) {
            this.currentTarget = findEggEntity(companion);
            if (this.currentTarget == null) {
                if (this.collected > 0) {
                    return SkillResult.success("collected " + this.collected + " eggs");
                }
                this.searchTicks++;
                if (this.searchTicks >= SEARCH_TIMEOUT_TICKS) {
                    return SkillResult.failed(FailureCode.TARGET_GONE, "no_eggs_found", true);
                }
                return SkillResult.running("searching for eggs", (float) this.searchTicks / SEARCH_TIMEOUT_TICKS * 0.3f);
            }
            this.searchTicks = 0;
        }

        double distSq = companion.squaredDistanceTo(this.currentTarget);
        if (distSq > PICKUP_DIST_SQ) {
            companion.getNavigation().startMovingTo(
                this.currentTarget.getX(), this.currentTarget.getY(), this.currentTarget.getZ(), 1.0);
            return SkillResult.running("moving to egg", Math.max(0.01f, Math.min(0.99f, (float) this.collected * 0.1f + 0.3f - (float) distSq / 200.0f)));
        }

        // Pick up
        companion.swingHand(Hand.MAIN_HAND);
        var inv = companion.getInventoryController();
        if (inv != null) {
            inv.add(this.currentTarget.getStack().copy());
        }
        int count = Math.max(1, this.currentTarget.getStack().getCount());
        this.currentTarget.discard();
        this.collected += count;
        this.currentTarget = null;

        return SkillResult.running("collected egg (total: " + this.collected + ")", 0.6f);
    }

    @Override
    public void cancel() {
        this.collected = 0;
        this.currentTarget = null;
        this.searchTicks = 0;
    }

    private ItemEntity findEggEntity(CompanionEntity companion) {
        return companion.getWorld()
            .getEntitiesByClass(
                ItemEntity.class,
                companion.getBoundingBox().expand(SCAN_RADIUS),
                entity -> entity.isAlive()
                    && !entity.getStack().isEmpty()
                    && entity.getStack().isOf(Items.EGG)
                    && companion.canSee(entity))
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
    }
}
