package dev.aicompanion.mod.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.List;
import org.junit.jupiter.api.Test;

final class DemonstrationStoreTest {
    @Test
    void retrievesRelevantPatternsForCurrentActionAndTarget() {
        DemonstrationStore store = new DemonstrationStore();
        store.record(sample("GATHER_RESOURCE", "wood", true, 10L, "resource_type", "wood"));
        store.record(sample("DELIVER_ITEMS_TO_PLAYER", "diamond", true, 20L, "target", "diamond"));
        store.record(sample("EXPLORE_AREA", "cave", true, 30L, "search_target", "cave"));

        List<String> relevant = store.summarizeRelevantPatterns("inventory", "diamond", "rare", 0.1D, 2);

        assertEquals("Relevant demonstration: DELIVER_ITEMS_TO_PLAYER:diamond", relevant.getFirst());
        assertTrue(relevant.stream().noneMatch(summary -> summary.equals("Relevant demonstration: GATHER_RESOURCE:wood") && summary.equals(relevant.getFirst())));
    }

    private DemonstrationSample sample(String actionId, String target, boolean success, long gameTime, String key, String value) {
        JsonObject params = new JsonObject();
        params.addProperty(key, value);
        return new DemonstrationSample(actionId, target, success, gameTime, "test", params);
    }
}
