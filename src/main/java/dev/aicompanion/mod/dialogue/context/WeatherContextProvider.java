package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class WeatherContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "weather";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null) {
            return values;
        }
        ContextProviderSupport.put(values, "state", companion.getPerceptionSnapshot().weather());
        ContextProviderSupport.put(values, "stormy", companion.getPerceptionSnapshot().isStormy());
        ContextProviderSupport.put(values, "visible_owner", companion.getPerceptionSnapshot().ownerVisible());
        return values;
    }
}
