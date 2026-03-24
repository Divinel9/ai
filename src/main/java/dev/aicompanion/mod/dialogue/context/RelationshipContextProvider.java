package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class RelationshipContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "relationship";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null) {
            return values;
        }
        ContextProviderSupport.put(values, "level", companion.getRelationshipState().relationshipLevel());
        ContextProviderSupport.put(values, "trust", companion.getRelationshipState().trust());
        ContextProviderSupport.put(values, "cooperation", companion.getRelationshipState().cooperation());
        ContextProviderSupport.put(values, "stats", companion.getRelationshipStatsTracker().generateStatusCode());
        return values;
    }
}
