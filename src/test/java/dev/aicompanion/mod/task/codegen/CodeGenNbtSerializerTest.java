package dev.aicompanion.mod.task.codegen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class CodeGenNbtSerializerTest {
    @Test
    void roundTripRestoresCacheCostsAndLogs() {
        CodeGenerationEngine engine = new CodeGenerationEngine();
        engine.restoreState(
            Map.of("mine_iron", new CodeGenerationEngine.CachedCode("status:ok", 10L)),
            List.of(new CodeGenerationEngine.CodeGenerationLog("mine iron", "prompt", "codegen:generated", 0.02D, true, 120L)),
            new CodeGenerationEngine.CostTracker(0.02D, 0.15D, 10L, 20L),
            "codegen:generated:mine_iron"
        );

        CodeGenNbtSerializer serializer = new CodeGenNbtSerializer();
        NbtCompound nbt = serializer.serialize(engine);
        CodeGenerationEngine restored = new CodeGenerationEngine();
        serializer.deserialize(nbt, restored);

        assertEquals(1, restored.cacheSnapshot().size());
        assertEquals(1, restored.logs().size());
        assertEquals(0.02D, restored.costTracker().hourlyCost(), 0.0001D);
        assertTrue(restored.lastStatus().contains("codegen:generated"));
    }
}
