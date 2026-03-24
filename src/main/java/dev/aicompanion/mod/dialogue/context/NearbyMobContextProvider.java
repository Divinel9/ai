package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class NearbyMobContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "nearby_mob";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null || companion.getPerceptionSnapshot() == null) {
            return values;
        }
        ContextProviderSupport.put(values, "hostiles", companion.getPerceptionSnapshot().nearbyHostileCount());
        ContextProviderSupport.put(values, "passives", companion.getPerceptionSnapshot().nearbyPassiveCount());
        ContextProviderSupport.put(values, "entities", ContextProviderSupport.join(companion.getPerceptionSnapshot().nearbyEntities(), 4));
        return values;
    }
}
