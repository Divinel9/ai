package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class GatherContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "gather";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null) {
            return values;
        }
        ContextProviderSupport.put(values, "resource", companion.getBehaviorSettings().getRequestedResource());
        ContextProviderSupport.put(values, "amount", companion.getBehaviorSettings().getRequestedResourceAmount());
        ContextProviderSupport.put(values, "dropped_items", companion.getPerceptionSnapshot().nearbyDroppedItemCount());
        return values;
    }
}
