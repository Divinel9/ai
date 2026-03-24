package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class DimensionContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "dimension";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null || companion.getWorld() == null) {
            return values;
        }
        ContextProviderSupport.put(values, "id", companion.getWorld().getRegistryKey().getValue().getPath());
        ContextProviderSupport.put(values, "danger", companion.getPerceptionSnapshot().dangerLevel());
        return values;
    }
}
