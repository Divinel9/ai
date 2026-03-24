package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class BiomeContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "biome";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null || companion.getWorld() == null) {
            return values;
        }
        String biomeId = companion.getWorld().getBiome(companion.getBlockPos()).getKey()
            .map(key -> key.getValue().getPath())
            .orElse("unknown");
        ContextProviderSupport.put(values, "current", biomeId);
        ContextProviderSupport.put(values, "phase", ContextProviderSupport.timePhase(companion));
        return values;
    }
}
