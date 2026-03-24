package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class DangerContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "danger";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null) {
            return values;
        }
        ContextProviderSupport.put(values, "hazards", companion.getPerceptionSnapshot().nearbyHazardBlocks());
        ContextProviderSupport.put(values, "hostiles", companion.getPerceptionSnapshot().nearbyHostileCount());
        ContextProviderSupport.put(values, "memory_danger", String.format(java.util.Locale.ROOT, "%.2f", companion.getMemorySystem().getDangerLevel(companion.getBlockPos())));
        ContextProviderSupport.put(values, "last_score", String.format(java.util.Locale.ROOT, "%.2f", companion.getBehaviorSettings().getLastDangerScore()));
        return values;
    }
}
