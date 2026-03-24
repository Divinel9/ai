package dev.aicompanion.mod.memory.prediction;

import dev.aicompanion.mod.memory.MemorySystem;
import java.util.Locale;

public final class ResourceNeedPredictor {
    private ResourceNeedPredictor() {
    }

    public static String predictResourceNeeds(MemorySystem memory, int horizonTicks) {
        if (memory == null || horizonTicks <= 0) {
            return "";
        }
        String structure = memory.findLatestBuiltStructureId().orElse("");
        if (!structure.isBlank()) {
            return "memory:need:item=oak_planks:horizon=" + horizonTicks + ":source=" + structure.toLowerCase(Locale.ROOT);
        }
        String recent = memory.findRecentEvents((dev.aicompanion.mod.memory.MemoryEventType) null, 8).stream()
            .map(event -> event.summary().toLowerCase(Locale.ROOT))
            .findFirst()
            .orElse("");
        if (recent.contains("dig")) {
            return "memory:need:item=torch:horizon=" + horizonTicks + ":source=mining";
        }
        if (recent.contains("gather")) {
            return "memory:need:item=chest:horizon=" + horizonTicks + ":source=storage";
        }
        return "memory:need:item=food:horizon=" + horizonTicks + ":source=general";
    }
}
