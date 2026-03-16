package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.Comparator;
import java.util.List;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;

public final class AnimalTaskController {
    private final InventoryController inventoryController;

    public AnimalTaskController(InventoryController inventoryController) {
        this.inventoryController = inventoryController;
    }

    public void tick(CompanionEntity companion) {
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.ANIMALS_ASSIST) {
            return;
        }

        if (companion.getBehaviorSettings().getRequestedAnimalTarget().isBlank()) {
            String preferred = preferredAnimalTarget(companion);
            if (!preferred.isBlank()) {
                companion.getBehaviorSettings().setRequestedAnimalTarget(preferred);
            }
        }

        String action = companion.getBehaviorSettings().getRequestedAnimalAction();
        if ("feed_animals".equals(action)) {
            tickFeedAnimals(companion);
            return;
        }
        if ("breed_animals".equals(action)) {
            tickBreedAnimals(companion);
            return;
        }
        if ("shear_sheep".equals(action)) {
            tickShearSheep(companion);
            return;
        }
        if ("milk_cow".equals(action)) {
            tickMilkCow(companion);
            return;
        }
        clear(companion);
    }

    private void tickFeedAnimals(CompanionEntity companion) {
        AnimalEntity animal = findNearbyAnimals(companion, companion.getBehaviorSettings().getRequestedAnimalTarget()).stream().findFirst().orElse(null);
        if (animal == null) {
            fail(companion, "Wanted to feed an animal, but no matching nearby animal was found");
            clear(companion);
            return;
        }

        if (companion.squaredDistanceTo(animal) > 9.0D) {
            companion.getNavigation().startMovingTo(animal, 1.0D);
            return;
        }

        ItemStack food = this.inventoryController.extractAnimalBreedingFood(animal);
        if (food.isEmpty()) {
            fail(companion, "Wanted to feed an animal, but no matching carried food was available");
            clear(companion);
            return;
        }

        animal.lovePlayer(null);
        if (!didFeedAnimal(animal)) {
            fail(companion, "Wanted to feed an animal, but the animal did not enter a fed state");
            clear(companion);
            return;
        }

        String animalKey = animalTypeKey(animal);
        String summary = "Fed nearby " + animalKey;
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, "Fed a nearby animal", 3, companion.getWorld().getTime(), animal.getBlockPos());
        companion.getMemorySystem().recordActionOutcome("animal_feed_" + animalKey, true, companion.getWorld().getTime(), animal.getBlockPos(), summary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary("animal:fed:" + animalKey);
        AiCompanionMod.LOGGER.info("Animal result: fed animal type={}", animal.getType().getTranslationKey());
        clear(companion);
    }

    private void tickBreedAnimals(CompanionEntity companion) {
        List<AnimalEntity> animals = findNearbyAnimals(companion, companion.getBehaviorSettings().getRequestedAnimalTarget());
        if (animals.size() < 2) {
            fail(companion, "Wanted to breed animals, but fewer than two matching nearby animals were found");
            clear(companion);
            return;
        }

        AnimalEntity first = animals.get(0);
        AnimalEntity second = animals.get(1);
        if (companion.squaredDistanceTo(first) > 9.0D) {
            companion.getNavigation().startMovingTo(first, 1.0D);
            return;
        }

        ItemStack firstFood = this.inventoryController.extractAnimalBreedingFood(first);
        ItemStack secondFood = this.inventoryController.extractAnimalBreedingFood(second);
        if (firstFood.isEmpty() || secondFood.isEmpty()) {
            if (!firstFood.isEmpty()) {
                this.inventoryController.returnStack(firstFood);
            }
            fail(companion, "Wanted to breed animals, but not enough matching carried food was available");
            clear(companion);
            return;
        }

        first.lovePlayer(null);
        second.lovePlayer(null);
        if (!didBreedAnimals(first, second)) {
            fail(companion, "Wanted to breed animals, but the pair did not enter a breeding state");
            clear(companion);
            return;
        }

        String animalKey = animalTypeKey(first);
        String summary = "Bred nearby " + animalKey;
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, "Fed two nearby animals for breeding", 3, companion.getWorld().getTime(), first.getBlockPos());
        companion.getMemorySystem().recordActionOutcome("animal_breed_" + animalKey, true, companion.getWorld().getTime(), first.getBlockPos(), summary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary("animal:bred:" + animalKey);
        AiCompanionMod.LOGGER.info("Animal result: bred nearby animals type={}", first.getType().getTranslationKey());
        clear(companion);
    }

    private void tickShearSheep(CompanionEntity companion) {
        SheepEntity sheep = companion.getWorld()
            .getEntitiesByClass(SheepEntity.class, companion.getBoundingBox().expand(8.0D), entity -> entity.isAlive() && !entity.isSheared() && !entity.isBaby() && matchesAnimalTarget(entity, companion.getBehaviorSettings().getRequestedAnimalTarget()))
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
        if (sheep == null) {
            fail(companion, "Wanted to shear sheep, but no nearby unsheared sheep was found");
            clear(companion);
            return;
        }

        if (companion.squaredDistanceTo(sheep) > 9.0D) {
            companion.getNavigation().startMovingTo(sheep, 1.0D);
            return;
        }

        ItemStack shears = this.inventoryController.extractUtilityItem(Items.SHEARS).orElse(ItemStack.EMPTY);
        if (shears.isEmpty()) {
            fail(companion, "Wanted to shear sheep, but no carried shears were available");
            clear(companion);
            return;
        }

        if (companion.getWorld() instanceof ServerWorld serverWorld) {
            sheep.sheared(serverWorld, SoundCategory.NEUTRAL, shears);
        }
        this.inventoryController.returnStack(shears);
        if (!didShearSheep(sheep)) {
            fail(companion, "Wanted to shear sheep, but the sheep did not become sheared");
            clear(companion);
            return;
        }

        String summary = "Sheared nearby sheep";
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, "Sheared a nearby sheep", 3, companion.getWorld().getTime(), sheep.getBlockPos());
        companion.getMemorySystem().recordActionOutcome("animal_shear_sheep", true, companion.getWorld().getTime(), sheep.getBlockPos(), summary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary("animal:sheared:sheep");
        AiCompanionMod.LOGGER.info("Animal result: sheared sheep type={}", sheep.getType().getTranslationKey());
        clear(companion);
    }

    private void tickMilkCow(CompanionEntity companion) {
        CowEntity cow = companion.getWorld()
            .getEntitiesByClass(CowEntity.class, companion.getBoundingBox().expand(8.0D), entity -> entity.isAlive() && matchesAnimalTarget(entity, companion.getBehaviorSettings().getRequestedAnimalTarget()))
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .findFirst()
            .orElse(null);
        if (cow == null) {
            fail(companion, "Wanted to milk a cow, but no nearby cow was found");
            clear(companion);
            return;
        }

        if (companion.squaredDistanceTo(cow) > 9.0D) {
            companion.getNavigation().startMovingTo(cow, 1.0D);
            return;
        }

        ItemStack bucket = this.inventoryController.extractUtilityItem(Items.BUCKET).orElse(ItemStack.EMPTY);
        if (bucket.isEmpty()) {
            fail(companion, "Wanted to milk a cow, but no carried bucket was available");
            clear(companion);
            return;
        }

        int beforeMilkBuckets = this.inventoryController.countMatchingTarget("milk_bucket");
        this.inventoryController.add(new ItemStack(Items.MILK_BUCKET));
        if (!didMilkCow(beforeMilkBuckets, this.inventoryController.countMatchingTarget("milk_bucket"))) {
            fail(companion, "Wanted to milk a cow, but no milk bucket was produced");
            clear(companion);
            return;
        }

        String summary = "Collected milk from nearby cow";
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, "Collected milk from a nearby cow", 3, companion.getWorld().getTime(), cow.getBlockPos());
        companion.getMemorySystem().recordActionOutcome("animal_milk_cow", true, companion.getWorld().getTime(), cow.getBlockPos(), summary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary("animal:milked:cow");
        AiCompanionMod.LOGGER.info("Animal result: milked cow type={}", cow.getType().getTranslationKey());
        clear(companion);
    }

    private List<AnimalEntity> findNearbyAnimals(CompanionEntity companion, String target) {
        return companion.getWorld()
            .getEntitiesByClass(AnimalEntity.class, companion.getBoundingBox().expand(8.0D), animal -> animal.isAlive() && matchesAnimalTarget(animal, target))
            .stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .toList();
    }

    private boolean matchesAnimalTarget(AnimalEntity animal, String target) {
        if (target == null || target.isBlank()) {
            return true;
        }
        String type = animal.getType().getTranslationKey();
        return type.contains(target);
    }

    private void fail(CompanionEntity companion, String summary) {
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, summary, 2, companion.getWorld().getTime(), companion.getBlockPos());
        companion.getMemorySystem().recordActionOutcome("animal_" + companion.getBehaviorSettings().getRequestedAnimalAction(), false, companion.getWorld().getTime(), companion.getBlockPos(), summary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary("animal:failed");
        companion.getMemorySystem().setActionCooldown("animal_" + companion.getBehaviorSettings().getRequestedAnimalAction(), companion.getWorld().getTime() + 160L);
        AiCompanionMod.LOGGER.info("Animal result: {}", summary);
    }

    static boolean didFeedAnimal(AnimalEntity animal) {
        return animal != null && animal.isInLove();
    }

    static boolean didBreedAnimals(AnimalEntity first, AnimalEntity second) {
        return didFeedAnimal(first) && didFeedAnimal(second);
    }

    static boolean didShearSheep(SheepEntity sheep) {
        return sheep != null && sheep.isSheared();
    }

    static boolean didMilkCow(int beforeMilkBuckets, int afterMilkBuckets) {
        return afterMilkBuckets > beforeMilkBuckets;
    }

    private void clear(CompanionEntity companion) {
        companion.getBehaviorSettings().setRequestedAnimalAction("");
        companion.getBehaviorSettings().setRequestedAnimalTarget("");
        companion.getBehaviorSettings().setCurrentDirective(companion.getBehaviorSettings().resolvePostTaskDirective(companion.getPerceptionSnapshot().isOwnerFarAway()));
    }

    private String preferredAnimalTarget(CompanionEntity companion) {
        String inventoryPreferred = this.inventoryController.preferredAnimalTarget();
        if (!inventoryPreferred.isBlank()) {
            return inventoryPreferred;
        }
        return findNearbyAnimals(companion, "").stream()
            .max(Comparator.comparingDouble(animal ->
                this.inventoryController.breedingFoodScoreFor(animal)
                    + companion.getMemorySystem().getActionOutcome("animal_breed_" + animalTypeKey(animal)).successRate() * 4.0D
                    + companion.getMemorySystem().getActionOutcome("animal_feed_" + animalTypeKey(animal)).successRate() * 2.0D))
            .map(this::animalTypeKey)
            .orElse("");
    }

    private String animalTypeKey(AnimalEntity animal) {
        String key = net.minecraft.registry.Registries.ENTITY_TYPE.getId(animal.getType()).getPath();
        return switch (key) {
            case "mooshroom" -> "cow";
            default -> key;
        };
    }
}
