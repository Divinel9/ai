package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class BuildContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "build";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null) {
            return values;
        }
        ContextProviderSupport.put(values, "requested", companion.getBehaviorSettings().getRequestedBuild());
        ContextProviderSupport.put(values, "ask_first", companion.getBehaviorSettings().isAskBeforeBuilding());
        ContextProviderSupport.put(values, "recent", companion.getBehaviorSettings().getLastWorkCycleSummary());
        return values;
    }
}
