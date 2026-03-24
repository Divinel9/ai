package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemorySystemPoiRoundTripTest {
    @Test
    void preservesPoiThroughNbtRoundTrip() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos home = new BlockPos(12, 70, -4);
        memorySystem.rememberPointOfInterest("home", "집", home, 100L);

        NbtCompound nbt = new NbtCompound();
        memorySystem.writeNbt(nbt);

        MemorySystem restored = new MemorySystem();
        restored.readNbt(nbt);

        PointOfInterestMemory poi = restored.snapshotPointsOfInterest().getFirst();
        assertEquals("home", poi.kind());
        assertEquals("집", poi.label());
        assertEquals(home, poi.position());
        assertEquals(100L, poi.firstSeenGameTime());
        assertEquals(100L, poi.lastSeenGameTime());
        assertEquals(1, poi.sightings());
    }

    @Test
    void deduplicatesKindAndPositionWhileIncreasingSightings() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = new BlockPos(3, 64, 3);

        memorySystem.rememberPointOfInterest("home", "집", pos, 10L);
        memorySystem.rememberPointOfInterest("home", "내 집", pos, 40L);

        PointOfInterestMemory poi = memorySystem.snapshotPointsOfInterest().getFirst();
        assertEquals(1, memorySystem.snapshotPointsOfInterest().size());
        assertEquals("내 집", poi.label());
        assertEquals(2, poi.sightings());
        assertEquals(40L, poi.lastSeenGameTime());
    }

    @Test
    void refreshRoundTripKeepsUpdatedLastSeen() {
        PointOfInterestMemory poi = new PointOfInterestMemory("home", "집", new BlockPos(1, 64, 1), 5L, 5L, 1);
        PointOfInterestMemory refreshed = poi.refresh(25L, "업데이트된 집");

        NbtCompound nbt = refreshed.toNbt();
        PointOfInterestMemory restored = PointOfInterestMemory.fromNbt(nbt);

        assertEquals("업데이트된 집", restored.label());
        assertEquals(25L, restored.lastSeenGameTime());
        assertEquals(2, restored.sightings());
    }
}
