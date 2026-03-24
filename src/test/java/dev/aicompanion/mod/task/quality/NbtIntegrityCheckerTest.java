package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class NbtIntegrityCheckerTest {
    @Test
    void testMissingKeyDetected() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("present", "ok");

        List<String> issues = new NbtIntegrityChecker().checkIntegrity(nbt, List.of("present", "missing"));

        assertTrue(issues.contains("quality:nbt:missing_key=missing"));
    }
}
