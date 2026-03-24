package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ContextAggregator {
    private static final int MAX_ENTRIES = 40;
    private final List<ContextProvider> providers = List.of(
        new CombatContextProvider(),
        new BuildContextProvider(),
        new GatherContextProvider(),
        new FarmingContextProvider(),
        new ExplorationContextProvider(),
        new InventoryContextProvider(),
        new RelationshipContextProvider(),
        new MemoryContextProvider(),
        new EmotionContextProvider(),
        new WeatherContextProvider(),
        new TimeContextProvider(),
        new BiomeContextProvider(),
        new DimensionContextProvider(),
        new SeasonContextProvider(),
        new MoonPhaseContextProvider(),
        new NearbyMobContextProvider(),
        new NearbyPlayerContextProvider(),
        new RecentEventContextProvider(),
        new CompanionStateContextProvider(),
        new HistoricalContextProvider(),
        new GoalContextProvider(),
        new DangerContextProvider(),
        new TaskContextProvider(),
        new SkillContextProvider()
    );

    public AggregatedContext collect(CompanionEntity companion) {
        Map<String, String> flattened = new LinkedHashMap<>();
        for (ContextProvider provider : this.providers) {
            Map<String, String> section;
            try {
                section = provider.collect(companion);
            } catch (NullPointerException ignored) {
                continue;
            }
            for (Map.Entry<String, String> entry : section.entrySet()) {
                if (flattened.size() >= MAX_ENTRIES) {
                    break;
                }
                flattened.put(provider.key() + "." + entry.getKey(), entry.getValue());
            }
        }
        String summary = flattened.entrySet().stream()
            .map(entry -> entry.getKey() + "=" + entry.getValue())
            .reduce((left, right) -> left + "|" + right)
            .orElse("context:empty");
        return new AggregatedContext(Map.copyOf(flattened), summary);
    }

    public String summarize(CompanionEntity companion) {
        return collect(companion).summary();
    }

    public record AggregatedContext(Map<String, String> values, String summary) {
        public AggregatedContext {
            values = values == null ? Map.of() : Map.copyOf(values);
            summary = summary == null || summary.isBlank() ? "context:empty" : summary;
        }

        public String statusCode() {
            return "context:aggregate:entries=" + this.values.size();
        }
    }
}
