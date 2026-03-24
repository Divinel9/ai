package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingFieldPartitionerTest {
    @Test
    void testPartitionField() {
        FarmingFieldPartitioner partitioner = new FarmingFieldPartitioner();
        List<FarmingFieldPartitioner.FieldPartition> partitions = partitioner.partitionField(
            new BlockPos(0, 64, 0),
            new BlockPos(8, 64, 8),
            List.of("wheat", "carrot", "potato")
        );

        assertEquals(3, partitions.size());
        assertEquals("wheat", partitions.get(0).cropType());
        assertEquals(new BlockPos(0, 64, 0), partitions.get(0).min());
        assertEquals("potato", partitions.get(2).cropType());
    }
}
