package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class SeasonContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "season";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null || companion.getWorld() == null) {
            return values;
        }
        long day = Math.max(0L, companion.getWorld().getTimeOfDay() / 24000L);
        String season = switch ((int) (day % 4L)) {
            case 0 -> "spring";
            case 1 -> "summer";
            case 2 -> "autumn";
            default -> "winter";
        };
        ContextProviderSupport.put(values, "current", season);
        ContextProviderSupport.put(values, "day_index", day);
        return values;
    }
}
