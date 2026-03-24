package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class ExplorationContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "explore";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null) {
            return values;
        }
        if (companion.getBehaviorSettings() != null) {
            ContextProviderSupport.put(values, "target", companion.getBehaviorSettings().getRequestedExplorationTarget());
        }
        if (companion.getPerceptionSnapshot() != null) {
            ContextProviderSupport.put(values, "owner_distance", String.format(java.util.Locale.ROOT, "%.1f", companion.getPerceptionSnapshot().ownerDistance()));
        }
        if (companion.getMemorySystem() != null) {
            ContextProviderSupport.put(values, "pois", companion.getMemorySystem().snapshotPointsOfInterest().size());
        }
        return values;
    }
}
