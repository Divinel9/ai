package dev.aicompanion.mod.observation.report;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class ExplorationDiscoveryReport {
    private final Set<String> discoveredBiomes = new LinkedHashSet<>();
    private final Set<String> discoveredStructures = new LinkedHashSet<>();
    private final List<String> rareMobSightings = new ArrayList<>();

    public String generate(List<String> biomes, List<String> structures, List<String> rareMobs) {
        try {
            if (biomes != null) {
                biomes.stream().filter(b -> b != null && !b.isBlank()).forEach(this.discoveredBiomes::add);
            }
            if (structures != null) {
                structures.stream().filter(s -> s != null && !s.isBlank()).forEach(this.discoveredStructures::add);
            }
            if (rareMobs != null) {
                rareMobs.stream().filter(m -> m != null && !m.isBlank()).limit(50).forEach(this.rareMobSightings::add);
            }
            return statusCode();
        } catch (Exception e) {
            return "report:exploration_discovery:error";
        }
    }

    public int getTotalDiscoveries() {
        return this.discoveredBiomes.size() + this.discoveredStructures.size() + this.rareMobSightings.size();
    }

    public String summary() {
        return "Biomes: " + this.discoveredBiomes.size()
            + ", structures: " + this.discoveredStructures.size()
            + ", rare mobs: " + this.rareMobSightings.size() + ".";
    }

    public String statusCode() {
        return "report:exploration_discovery:biomes=" + this.discoveredBiomes.size()
            + ":structures=" + this.discoveredStructures.size()
            + ":rare_mobs=" + this.rareMobSightings.size()
            + ":total=" + getTotalDiscoveries();
    }
}
