package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class ResourceManagementSerializerTest {

    @Test
    void testNbtSerialization() {
        ResourceManagementSerializer serializer = new ResourceManagementSerializer();
        serializer.capture(Map.of("chest.build", 2), Map.of("oak_planks", 16), Map.of("coal", 12));

        NbtCompound nbt = new NbtCompound();
        serializer.writeNbt(nbt);

        assertTrue(nbt.contains(ResourceManagementSerializer.RESOURCE_NBT_KEY));
        assertEquals(ResourceManagementSerializer.RESOURCE_NBT_VERSION, nbt.getCompound(ResourceManagementSerializer.RESOURCE_NBT_KEY).getInt("version"));
    }

    @Test
    void testNbtDeserialization() {
        ResourceManagementSerializer serializer = new ResourceManagementSerializer();
        serializer.capture(Map.of("chest.misc", 1), Map.of("iron_ingot", 4), Map.of("bread", 3));
        NbtCompound nbt = new NbtCompound();
        serializer.writeNbt(nbt);

        ResourceManagementSerializer restored = new ResourceManagementSerializer();
        restored.readNbt(nbt);

        assertEquals(1, restored.snapshotChestCategoryCounts().get("chest.misc"));
        assertEquals(4, restored.snapshotReservedCounts().get("iron_ingot"));
        assertEquals(3, restored.snapshotUsageCounts().get("bread"));
    }
}
