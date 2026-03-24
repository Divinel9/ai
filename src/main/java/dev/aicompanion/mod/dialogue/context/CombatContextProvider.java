package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class CombatContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "combat";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null) {
            return values;
        }
        if (companion.getBehaviorSettings() != null) {
            ContextProviderSupport.put(values, "directive", companion.getBehaviorSettings().getCurrentDirective().name().toLowerCase(java.util.Locale.ROOT));
            ContextProviderSupport.put(values, "target", companion.getBehaviorSettings().getRequestedCombatTarget());
        }
        if (companion.getPerceptionSnapshot() != null) {
            ContextProviderSupport.put(values, "hostiles", companion.getPerceptionSnapshot().nearbyHostileCount());
            ContextProviderSupport.put(values, "danger", companion.getPerceptionSnapshot().dangerLevel());
        }
        return values;
    }
}
