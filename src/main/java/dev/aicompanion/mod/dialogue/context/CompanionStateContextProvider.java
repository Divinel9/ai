package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class CompanionStateContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "companion_state";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null || companion.getPerceptionSnapshot() == null) {
            return values;
        }
        ContextProviderSupport.put(values, "directive", companion.getBehaviorSettings().getCurrentDirective().name().toLowerCase(java.util.Locale.ROOT));
        ContextProviderSupport.put(values, "health", Math.round(companion.getPerceptionSnapshot().companionHealth()));
        ContextProviderSupport.put(values, "food", companion.getPerceptionSnapshot().companionFoodLevel());
        ContextProviderSupport.put(values, "standby", companion.getBehaviorSettings().isStandbyMode());
        return values;
    }
}
