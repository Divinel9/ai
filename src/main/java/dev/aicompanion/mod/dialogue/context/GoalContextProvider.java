package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class GoalContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "goal";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null) {
            return values;
        }
        ContextProviderSupport.put(values, "build", companion.getBehaviorSettings().getRequestedBuild());
        ContextProviderSupport.put(values, "resource", companion.getBehaviorSettings().getRequestedResource());
        ContextProviderSupport.put(values, "explore", companion.getBehaviorSettings().getRequestedExplorationTarget());
        return values;
    }
}
