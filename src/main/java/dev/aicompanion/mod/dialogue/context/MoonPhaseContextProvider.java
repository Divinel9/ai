package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class MoonPhaseContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "moon";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null || companion.getWorld() == null) {
            return values;
        }
        long day = Math.max(0L, companion.getWorld().getTimeOfDay() / 24000L);
        int phase = (int) Math.floorMod(day, 8L);
        ContextProviderSupport.put(values, "phase", phase);
        ContextProviderSupport.put(values, "night", companion.getPerceptionSnapshot().isNight());
        return values;
    }
}
