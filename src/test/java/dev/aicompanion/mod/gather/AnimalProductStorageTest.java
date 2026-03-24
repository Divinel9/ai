package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalProductStorageTest {
    @Test
    void testBuildStoragePipeline() {
        AnimalProductStorage storage = new AnimalProductStorage();

        AnimalProductStorage.StoragePipeline pipeline = storage.buildStoragePipeline("wool", new BlockPos(1, 64, 1), new BlockPos(10, 64, 10));

        assertEquals("animal:storage_pipeline:product=wool:from=1,64,1:to=10,64,10:distance=18:direct=true", storage.emitPipelineCode(pipeline));
    }
}
