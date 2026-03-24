package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class DependencyChainResolverTest {
    @Test
    void testFullChainResolved() {
        CompanionTask target = new CompanionTask("root", "build", "test", new JsonObject(), 0L, "");
        List<CompanionTask> chain = new DependencyChainResolver().resolveChain(target, Map.of(target.id(), List.of("dep1"), "dep1", List.of("dep2")));
        assertEquals(3, chain.size());
    }
}
