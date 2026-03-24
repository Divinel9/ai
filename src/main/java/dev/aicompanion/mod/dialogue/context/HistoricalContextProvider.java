package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class HistoricalContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "history";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null || companion.getMemorySystem() == null) {
            return values;
        }
        ContextProviderSupport.put(values, "stats", companion.getMemorySystem().getMemoryStatsSummary());
        ContextProviderSupport.put(values, "goals", companion.getMemorySystem().summarizeGoalMemory(2));
        return values;
    }
}
