package dev.aicompanion.mod.gather;

import java.util.List;
import net.minecraft.util.math.BlockPos;

final class AnimalEggCollector {
    private final AnimalEggCollectionRoute animalEggCollectionRoute = new AnimalEggCollectionRoute();

    String emitCode(List<BlockPos> pens, BlockPos start) {
        return "animal:egg_collect:routes=" + this.animalEggCollectionRoute.planEggRoute(pens, start).size();
    }
}
