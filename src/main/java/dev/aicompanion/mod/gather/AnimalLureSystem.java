package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class AnimalLureSystem {
    static final int LURE_EFFECTIVE_RADIUS = 10;

    record LurePlan(String animalType, String foodType, BlockPos targetPos, int radius) {}

    private final AnimalFoodPreference foodPreference = new AnimalFoodPreference();

    AnimalLureSystem() {
        foodPreference.recordPreference("cow", "wheat");
        foodPreference.recordPreference("sheep", "wheat");
        foodPreference.recordPreference("pig", "carrot");
        foodPreference.recordPreference("chicken", "seeds");
        foodPreference.recordPreference("horse", "golden_carrot");
    }

    LurePlan lureAnimal(String animalType, BlockPos targetPos) {
        return new LurePlan(
            animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(java.util.Locale.ROOT),
            foodPreference.getPreferredFood(animalType),
            targetPos == null ? BlockPos.ORIGIN : targetPos.toImmutable(),
            LURE_EFFECTIVE_RADIUS
        );
    }

    String emitCode(LurePlan plan) {
        LurePlan safePlan = plan == null ? new LurePlan("animal", "feed", BlockPos.ORIGIN, LURE_EFFECTIVE_RADIUS) : plan;
        return "animal:lure:type=" + safePlan.animalType()
            + ":food=" + safePlan.foodType()
            + ":target=" + safePlan.targetPos().getX() + "," + safePlan.targetPos().getY() + "," + safePlan.targetPos().getZ()
            + ":radius=" + safePlan.radius();
    }
}
