package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class QualityDataExporterTest {
    @Test
    void testExportToNbt() {
        NbtCompound nbt = new QualityDataExporter().exportToNbt(
            Map.of("build", 0.82f),
            List.of(new QualityAlert("build", 0.4f, 0.8f, "warning", "quality:alert:metric=build"))
        );

        assertEquals(QualityDataExporter.EXPORT_VERSION, nbt.getInt("Version"));
        assertTrue(nbt.contains("Scores"));
        assertTrue(nbt.contains("Alerts"));
    }
}
