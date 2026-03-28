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
import dev.aicompanion.mod.dialogue.RegistryLexicon;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 동물에게 먹이를 주는 스킬.
 * - cow/sheep=wheat, pig=carrot, chicken=seeds
 * - 접근 → 먹이 소모 → lovePlayer 호출
 */
public final class FeedSkill implements Skill {
    private static final double REACH_SQ = 9.0D;
    private static final double SCAN_RADIUS = 12.0D;
    private static final Map<String, String> ANIMAL_FOOD = Map.of(
        "cow", "wheat",
        "sheep", "wheat",
        "pig", "carrot",
        "chicken", "wheat_seeds"
    );

    private static final int SEARCH_TIMEOUT_TICKS = 40;
    private int fed;
    private AnimalEntity currentTarget;
    private String targetAnimalType; // optional: from ctx.args() "target" field
    private int searchTicks;

    @Override
    public String name() { return "feed"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("feed")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(600)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM, FailureCode.TARGET_GONE)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        if (ctx != null && ctx.args() != null && ctx.args().has("target")) {
            String raw = ctx.args().get("target").getAsString().toLowerCase(java.util.Locale.ROOT);
            String resolved = RegistryLexicon.resolveEntity(raw);
            this.targetAnimalType = resolved.isEmpty() ? raw : resolved;
        }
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

        if (this.currentTarget == null || !this.currentTarget.isAlive()) {
            this.currentTarget = findFeedableAnimal(companion);
            if (this.currentTarget == null) {
                if (this.fed > 0) {
                    return SkillResult.success("fed " + this.fed + " animals");
                }
                this.searchTicks++;
                if (this.searchTicks >= SEARCH_TIMEOUT_TICKS) {
                    return SkillResult.failed(FailureCode.TARGET_GONE, "no_feedable_animal", true);
                }
                return SkillResult.running("searching for animals", (float) this.searchTicks / SEARCH_TIMEOUT_TICKS * 0.3f);
            }
            this.searchTicks = 0;
        }

        double distSq = companion.squaredDistanceTo(this.currentTarget);
        if (distSq > REACH_SQ) {
            companion.getNavigation().startMovingTo(
                this.currentTarget.getX(), this.currentTarget.getY(), this.currentTarget.getZ(), 1.0);
            return SkillResult.running("approaching animal", Math.max(0.01f, Math.min(0.99f, (float) this.fed * 0.1f + 0.3f - (float) distSq / 200.0f)));
        }

        if (this.currentTarget.isBaby()) {
            this.currentTarget = null;
            return SkillResult.running("skipping baby, finding next", 0.4f);
        }

        String animalType = getAnimalType(this.currentTarget);
        String foodItem = ANIMAL_FOOD.getOrDefault(animalType, "");
        if (foodItem.isEmpty()) {
            this.currentTarget = null;
            return SkillResult.running("unknown animal type, finding next", 0.4f);
        }

        if (inv.countMatchingTarget(foodItem) <= 0) {
            return this.fed > 0
                ? SkillResult.success("fed " + this.fed + " animals (out of food)")
                : SkillResult.failed(FailureCode.NO_ITEM, "no_food: " + foodItem, true);
        }

        inv.extractMatchingStacks(foodItem, 1);
        companion.swingHand(Hand.MAIN_HAND);
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null) {
            this.currentTarget.lovePlayer(owner);
        }
        this.fed++;
        this.currentTarget = null;

        return SkillResult.running("fed animal (total: " + this.fed + ")", 0.7f);
    }

    @Override
    public void cancel() {
        this.fed = 0;
        this.currentTarget = null;
        this.targetAnimalType = null;
        this.searchTicks = 0;
    }

    private AnimalEntity findFeedableAnimal(CompanionEntity companion) {
        return companion.getWorld()
            .getEntitiesByClass(
                AnimalEntity.class,
                companion.getBoundingBox().expand(SCAN_RADIUS),
                entity -> entity.isAlive()
                    && !entity.isBaby()
                    && !entity.isInLove()
                    && isSupportedAnimal(entity)
                    && matchesTargetType(entity)
                    && companion.canSee(entity))
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
    }

    private boolean matchesTargetType(AnimalEntity animal) {
        if (this.targetAnimalType == null || this.targetAnimalType.isEmpty()) return true;
        String type = getAnimalType(animal);
        return type.contains(this.targetAnimalType) || this.targetAnimalType.contains(type);
    }

    private boolean isSupportedAnimal(AnimalEntity animal) {
        return animal instanceof CowEntity
            || animal instanceof SheepEntity
            || animal instanceof PigEntity
            || animal instanceof ChickenEntity;
    }

    private String getAnimalType(AnimalEntity animal) {
        if (animal instanceof CowEntity) return "cow";
        if (animal instanceof SheepEntity) return "sheep";
        if (animal instanceof PigEntity) return "pig";
        if (animal instanceof ChickenEntity) return "chicken";
        return "";
    }
}
