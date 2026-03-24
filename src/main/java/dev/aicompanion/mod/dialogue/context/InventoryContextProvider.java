package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class InventoryContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "inventory";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null) {
            return values;
        }
        ContextProviderSupport.put(values, "summary", companion.getBehaviorSettings().getLastInventorySummary());
        ContextProviderSupport.put(values, "action", companion.getBehaviorSettings().getRequestedInventoryAction());
        ContextProviderSupport.put(values, "target", companion.getBehaviorSettings().getRequestedInventoryTarget());
        return values;
    }
}
