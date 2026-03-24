package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class QualitySystemSerializerTest {
    @Test
    void testSerializeAndDeserialize() {
        PerformanceBaseline source = new PerformanceBaseline();
        source.establishBaseline(java.util.Map.of("tick", 12.0f, "path", 8.0f));

        NbtCompound nbt = new QualitySystemSerializer().serialize(new QualityScoreAggregator(), source);

        PerformanceBaseline restored = new PerformanceBaseline();
        new QualitySystemSerializer().deserialize(nbt, new QualityScoreAggregator(), restored);

        assertTrue(restored.getBaseline().containsKey("tick"));
    }
}
