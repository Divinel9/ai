package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.aicompanion.mod.dialogue.ContextResolver;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemorySystemNbtTest {
    @Test
    void preservesPoiThroughNbtRoundTrip() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos home = new BlockPos(10, 64, 10);
        memorySystem.rememberPointOfInterest("base", "홈 베이스", home, 100L);
        memorySystem.rememberPointOfInterest("mine", "광산 입구", new BlockPos(50, 30, 50), 200L);

        NbtCompound nbt = new NbtCompound();
        memorySystem.writeNbt(nbt);

        MemorySystem restored = new MemorySystem();
        restored.readNbt(nbt);

        assertEquals(2, restored.snapshotPointsOfInterest().size());
        PointOfInterestMemory base = restored.snapshotPointsOfInterest().stream()
            .filter(poi -> "홈 베이스".equals(poi.label()))
            .findFirst()
            .orElseThrow();
        assertEquals(home, base.position());
        assertEquals(100L, base.lastSeenGameTime());
    }

    @Test
    void latestPoiIsReturnedByResolver() {
        MemorySystem memorySystem = new MemorySystem();
        memorySystem.rememberPointOfInterest("a", "구 위치", new BlockPos(1, 64, 1), 10L);
        memorySystem.rememberPointOfInterest("b", "새 위치", new BlockPos(2, 64, 2), 20L);

        BlockPos latest = ContextResolver.resolveLatestPointOfInterestPosition(memorySystem.snapshotPointsOfInterest());
        assertEquals(new BlockPos(2, 64, 2), latest);
        assertNull(ContextResolver.resolveLatestPointOfInterestPosition(java.util.List.of()));
    }
}
