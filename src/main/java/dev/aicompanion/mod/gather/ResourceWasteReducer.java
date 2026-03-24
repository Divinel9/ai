package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ResourceWasteReducer {
    static final int COBBLE_EXCESS_THRESHOLD = 128;
    static final int DIRT_EXCESS_THRESHOLD = 64;
    static final int GRAVEL_EXCESS_THRESHOLD = 64;
    static final int COMPOST_THRESHOLD = 32;
    static final Set<String> COMPOSTABLE = Set.of(
        "wheat_seeds", "beetroot_seeds", "melon_seeds", "pumpkin_seeds",
        "tall_grass", "fern", "dandelion", "poppy", "azure_bluet",
        "kelp", "dried_kelp", "cactus", "sugar_cane", "vine"
    );
    static final Map<String, Integer> EXCESS_THRESHOLDS = Map.of(
        "cobblestone", COBBLE_EXCESS_THRESHOLD,
        "dirt", DIRT_EXCESS_THRESHOLD,
        "gravel", GRAVEL_EXCESS_THRESHOLD,
        "netherrack", 64,
        "andesite", 64,
        "diorite", 64,
        "granite", 64
    );

    record WasteAction(String resource, String action, int quantity, String statusCode) {}

    List<WasteAction> planWasteReduction(Map<String, Integer> inventory) {
        try {
            if (inventory == null || inventory.isEmpty()) {
                return List.of();
            }
            List<WasteAction> actions = new ArrayList<>();
            for (Map.Entry<String, Integer> entry : inventory.entrySet()) {
                String resource = entry.getKey();
                int count = entry.getValue();
                Integer threshold = EXCESS_THRESHOLDS.get(resource.toLowerCase(Locale.ROOT));
                if (threshold != null && count > threshold) {
                    int excess = count - threshold;
                    actions.add(new WasteAction(resource, "discard", excess, "waste:discard:" + resource + "=" + excess));
                }
                if (COMPOSTABLE.contains(resource.toLowerCase(Locale.ROOT)) && count > COMPOST_THRESHOLD) {
                    int compostable = count - COMPOST_THRESHOLD / 2;
                    actions.add(new WasteAction(resource, "compost", compostable, "waste:compost:" + resource + "=" + compostable));
                }
            }
            addProcessingActions(actions, inventory);
            return actions;
        } catch (Exception e) {
            return List.of();
        }
    }

    boolean shouldSkipGathering(String resource, Map<String, Integer> inventory) {
        try {
            if (resource == null || inventory == null) {
                return false;
            }
            Integer threshold = EXCESS_THRESHOLDS.get(resource.toLowerCase(Locale.ROOT));
            if (threshold == null) {
                return false;
            }
            int current = inventory.getOrDefault(resource, 0);
            return current >= threshold;
        } catch (Exception e) {
            return false;
        }
    }

    Map<String, Integer> calculateWaste(Map<String, Integer> inventory) {
        try {
            if (inventory == null || inventory.isEmpty()) {
                return Map.of();
            }
            Map<String, Integer> waste = new LinkedHashMap<>();
            for (Map.Entry<String, Integer> entry : inventory.entrySet()) {
                Integer threshold = EXCESS_THRESHOLDS.get(entry.getKey().toLowerCase(Locale.ROOT));
                if (threshold != null && entry.getValue() > threshold) {
                    waste.put(entry.getKey(), entry.getValue() - threshold);
                }
            }
            return Map.copyOf(waste);
        } catch (Exception e) {
            return Map.of();
        }
    }

    String emitCode(List<WasteAction> actions) {
        if (actions == null || actions.isEmpty()) {
            return "waste:none";
        }
        return "waste:actions=" + actions.size();
    }

    private void addProcessingActions(List<WasteAction> actions, Map<String, Integer> inventory) {
        int rawIron = inventory.getOrDefault("raw_iron", 0);
        if (rawIron > 0) {
            actions.add(new WasteAction("raw_iron", "smelt", rawIron, "waste:process:raw_iron=" + rawIron));
        }
        int rawGold = inventory.getOrDefault("raw_gold", 0);
        if (rawGold > 0) {
            actions.add(new WasteAction("raw_gold", "smelt", rawGold, "waste:process:raw_gold=" + rawGold));
        }
        int rawCopper = inventory.getOrDefault("raw_copper", 0);
        if (rawCopper > 0) {
            actions.add(new WasteAction("raw_copper", "smelt", rawCopper, "waste:process:raw_copper=" + rawCopper));
        }
    }
}
