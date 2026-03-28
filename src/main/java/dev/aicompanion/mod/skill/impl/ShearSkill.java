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
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;

import java.util.Comparator;

/**
 * 양의 털을 깎는 스킬.
 * - 털이 있는 양 탐색
 * - 가위 필요
 * - sheep.sheared() 호출로 양모 드롭
 */
public final class ShearSkill implements Skill {
    private static final double REACH_SQ = 9.0D;
    private static final double SCAN_RADIUS = 12.0D;

    private static final int SEARCH_TIMEOUT_TICKS = 40;
    private int sheared;
    private SheepEntity currentTarget;
    private int searchTicks;

    @Override
    public String name() { return "shear"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("shear")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(600)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM, FailureCode.TARGET_GONE)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        // ShearSkill targets sheep only; no ctx-specific args needed
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        var inv = companion.getInventoryController();
        if (inv == null) {
            return SkillResult.failed(FailureCode.NO_ITEM, "no_inventory", true);
        }

        if (inv.countMatchingTarget("shears") <= 0) {
            return this.sheared > 0
                ? SkillResult.success("sheared " + this.sheared + " sheep (no more shears)")
                : SkillResult.failed(FailureCode.NO_ITEM, "no_shears", true);
        }

        if (this.currentTarget == null || !this.currentTarget.isAlive() || this.currentTarget.isSheared()) {
            this.currentTarget = findShearableSheep(companion);
            if (this.currentTarget == null) {
                if (this.sheared > 0) {
                    return SkillResult.success("sheared " + this.sheared + " sheep");
                }
                this.searchTicks++;
                if (this.searchTicks >= SEARCH_TIMEOUT_TICKS) {
                    return SkillResult.failed(FailureCode.TARGET_GONE, "no_shearable_sheep", true);
                }
                return SkillResult.running("searching for sheep", (float) this.searchTicks / SEARCH_TIMEOUT_TICKS * 0.3f);
            }
            this.searchTicks = 0;
        }

        double distSq = companion.squaredDistanceTo(this.currentTarget);
        if (distSq > REACH_SQ) {
            companion.getNavigation().startMovingTo(
                this.currentTarget.getX(), this.currentTarget.getY(), this.currentTarget.getZ(), 1.0);
            return SkillResult.running("approaching sheep", Math.max(0.01f, Math.min(0.99f, (float) this.sheared * 0.2f)));
        }

        // Shear the sheep
        companion.swingHand(Hand.MAIN_HAND);
        ItemStack shears = inv.extractMatchingStacks("shears", 1).stream().findFirst()
            .orElse(new ItemStack(Items.SHEARS));
        this.currentTarget.sheared(serverWorld, SoundCategory.NEUTRAL, shears);
        inv.returnStack(shears);

        this.sheared++;
        this.currentTarget = null;
        return SkillResult.running("sheared sheep (total: " + this.sheared + ")", Math.max(0.01f, Math.min(0.99f, (float) this.sheared * 0.2f)));
    }

    @Override
    public void cancel() {
        this.sheared = 0;
        this.currentTarget = null;
        this.searchTicks = 0;
    }

    private SheepEntity findShearableSheep(CompanionEntity companion) {
        return companion.getWorld()
            .getEntitiesByClass(
                SheepEntity.class,
                companion.getBoundingBox().expand(SCAN_RADIUS),
                entity -> entity.isAlive()
                    && !entity.isSheared()
                    && !entity.isBaby()
                    && companion.canSee(entity))
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
    }
}
