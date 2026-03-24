package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class TimeContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "time";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null) {
            return values;
        }
        ContextProviderSupport.put(values, "phase", ContextProviderSupport.timePhase(companion));
        ContextProviderSupport.put(values, "time_of_day", ContextProviderSupport.timeOfDay(companion));
        ContextProviderSupport.put(values, "night", companion.getPerceptionSnapshot().isNight());
        return values;
    }
}
