package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class MemoryContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "memory";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null) {
            return values;
        }
        ContextProviderSupport.put(values, "recent", ContextProviderSupport.join(
            companion.getMemorySystem().getRecentMemories(3).stream().map(memory -> memory.summary()).toList(),
            3
        ));
        ContextProviderSupport.put(values, "goals", companion.getMemorySystem().summarizeGoalMemory(3));
        ContextProviderSupport.put(values, "poi_count", companion.getMemorySystem().snapshotPointsOfInterest().size());
        return values;
    }
}
