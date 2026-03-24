package dev.aicompanion.mod.gather;

import java.util.List;
import net.minecraft.util.math.BlockPos;

final class AnimalEggRoute {
    private final AnimalEggCollectionRoute animalEggCollectionRoute = new AnimalEggCollectionRoute();

    String emitCode(List<BlockPos> chickenPens, BlockPos start) {
        return this.animalEggCollectionRoute.emitCode(this.animalEggCollectionRoute.planEggRoute(chickenPens, start).size());
    }
}
