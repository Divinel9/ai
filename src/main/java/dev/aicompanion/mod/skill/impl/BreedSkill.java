package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.dialogue.RegistryLexicon;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 같은 종류 동물 2마리에게 먹이를 주어 번식시키는 스킬.
 * - 2마리 이상 필요
 * - 각각에게 먹이 → lovePlayer 호출
 * - breedingAge > 0 이면 쿨다운 중
 */
public final class BreedSkill implements Skill {
    private static final double REACH_SQ = 9.0D;
    private static final double SCAN_RADIUS = 12.0D;
    private static final Map<String, String> ANIMAL_FOOD = Map.of(
        "cow", "wheat",
        "sheep", "wheat",
        "pig", "carrot",
        "chicken", "wheat_seeds"
    );

    private enum Phase { FIND, APPROACH_FIRST, FEED_FIRST, APPROACH_SECOND, FEED_SECOND, DONE }

    private static final int SEARCH_TIMEOUT_TICKS = 40;
    private Phase phase = Phase.FIND;
    private AnimalEntity first;
    private AnimalEntity second;
    private String animalType;
    private int bred;
    private String targetAnimalType; // optional: from ctx.args() "target" field
    private int searchTicks;

    @Override
    public String name() { return "breed"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("breed")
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

        return switch (this.phase) {
            case FIND -> tickFind(companion);
            case APPROACH_FIRST -> tickApproach(companion, this.first, Phase.FEED_FIRST);
            case FEED_FIRST -> tickFeed(companion, this.first, Phase.APPROACH_SECOND);
            case APPROACH_SECOND -> tickApproach(companion, this.second, Phase.FEED_SECOND);
            case FEED_SECOND -> tickFeed(companion, this.second, Phase.DONE);
            case DONE -> {
                this.bred++;
                this.phase = Phase.FIND;
                yield SkillResult.running("bred pair (total: " + this.bred + ")", 0.95f);
            }
        };
    }

    private SkillResult tickFind(CompanionEntity companion) {
        // Find 2 breedable animals of the same type
        List<AnimalEntity> candidates = companion.getWorld()
            .getEntitiesByClass(
                AnimalEntity.class,
                companion.getBoundingBox().expand(SCAN_RADIUS),
                entity -> entity.isAlive()
                    && !entity.isBaby()
                    && !entity.isInLove()
                    && entity.getBreedingAge() == 0
                    && isSupportedAnimal(entity)
                    && matchesTargetType(entity)
                    && companion.canSee(entity))
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .toList();

        if (candidates.size() < 2) {
            if (this.bred > 0) {
                return SkillResult.success("bred " + this.bred + " pairs");
            }
            this.searchTicks++;
            if (this.searchTicks >= SEARCH_TIMEOUT_TICKS) {
                return SkillResult.failed(FailureCode.TARGET_GONE, "need_2_animals", true);
            }
            return SkillResult.running("searching for animal pair", (float) this.searchTicks / SEARCH_TIMEOUT_TICKS * 0.1f);
        }
        this.searchTicks = 0;

        this.first = candidates.get(0);
        this.second = candidates.get(1);
        this.animalType = getAnimalType(this.first);

        String foodItem = ANIMAL_FOOD.getOrDefault(this.animalType, "");
        if (foodItem.isEmpty() || companion.getInventoryController().countMatchingTarget(foodItem) < 2) {
            return this.bred > 0
                ? SkillResult.success("bred " + this.bred + " pairs (out of food)")
                : SkillResult.failed(FailureCode.NO_ITEM, "not_enough_food", true);
        }

        this.phase = Phase.APPROACH_FIRST;
        return SkillResult.running("found pair of " + this.animalType, 0.1f);
    }

    private SkillResult tickApproach(CompanionEntity companion, AnimalEntity target, Phase nextPhase) {
        if (target == null || !target.isAlive()) {
            this.phase = Phase.FIND;
            return SkillResult.running("target lost, finding new pair", 0.15f);
        }
        double distSq = companion.squaredDistanceTo(target);
        if (distSq > REACH_SQ) {
            companion.getNavigation().startMovingTo(
                target.getX(), target.getY(), target.getZ(), 1.0);
            return SkillResult.running("approaching " + this.animalType, 0.3f);
        }
        this.phase = nextPhase;
        return SkillResult.running("reached " + this.animalType, 0.5f);
    }

    private SkillResult tickFeed(CompanionEntity companion, AnimalEntity target, Phase nextPhase) {
        if (target == null || !target.isAlive()) {
            this.phase = Phase.FIND;
            return SkillResult.running("target lost", 0.2f);
        }

        String foodItem = ANIMAL_FOOD.getOrDefault(this.animalType, "");
        var inv = companion.getInventoryController();
        if (inv == null) return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "인벤토리 없음", false);
        if (inv.countMatchingTarget(foodItem) <= 0) {
            return this.bred > 0
                ? SkillResult.success("bred " + this.bred + " pairs (out of food)")
                : SkillResult.failed(FailureCode.NO_ITEM, "no_food", true);
        }

        inv.extractMatchingStacks(foodItem, 1);
        companion.swingHand(Hand.MAIN_HAND);
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null) {
            target.lovePlayer(owner);
        }
        this.phase = nextPhase;
        return SkillResult.running("fed " + this.animalType, 0.7f);
    }

    @Override
    public void cancel() {
        this.phase = Phase.FIND;
        this.first = null;
        this.second = null;
        this.animalType = null;
        this.targetAnimalType = null;
        this.bred = 0;
        this.searchTicks = 0;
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
