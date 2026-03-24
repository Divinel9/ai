package dev.aicompanion.mod.task.auto;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class AutoAnimalFeeder {
    public static final int FEED_CHECK_RADIUS = 16;

    public List<AnimalFeedAction> planFeeding(ServerWorld world, BlockPos penPos, int radius) {
        if (world == null || penPos == null) {
            return List.of();
        }
        Box box = Box.of(penPos.toCenterPos(), radius * 2.0D, 6.0D, radius * 2.0D);
        List<AnimalFeedAction> actions = new ArrayList<>();
        for (AnimalEntity animal : world.getEntitiesByClass(AnimalEntity.class, box, AnimalEntity::isAlive)) {
            if (animal.getBreedingAge() == 0 && !animal.isInLove()) {
                actions.add(new AnimalFeedAction(animal.getBlockPos(), animal.getType().toString().toLowerCase(java.util.Locale.ROOT), "breed_food"));
            }
        }
        return List.copyOf(actions);
    }

    public record AnimalFeedAction(BlockPos pos, String animalType, String feedType) {
        public AnimalFeedAction {
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
            animalType = animalType == null || animalType.isBlank() ? "animal" : animalType;
            feedType = feedType == null || feedType.isBlank() ? "feed" : feedType;
        }
    }
}
