package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

final class UtilityFurnaceManager {
    static final int FUEL_LOW_THRESHOLD = 2;
    static final int FURNACE_MAX_STACK = 64;
    static final int OUTPUT_READY_THRESHOLD = 1;
    static final int LOAD_IMBALANCE_THRESHOLD = 2;

    boolean needsFuel(int fuelCount) {
        return fuelCount <= FUEL_LOW_THRESHOLD;
    }

    boolean shouldCollectOutput(int outputCount) {
        return Math.max(0, outputCount) >= OUTPUT_READY_THRESHOLD;
    }

    String fuelAddedCode(String fuelItem, int count) {
        return "utility:furnace:fuel_added=" + normalize(fuelItem) + ":count=" + Math.max(0, count);
    }

    String fuelAddedCode(String fuelItem, int count, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:furnace:fuel_added=" + normalize(fuelItem)
            + ":count=" + Math.max(0, count)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + furnaceMode(normalizedContext)
            + ":focus=" + furnaceFocus(normalizedContext);
    }

    String retrievedCode(String itemId, int count) {
        return "utility:furnace:retrieved=" + normalize(itemId) + ":count=" + Math.max(0, count);
    }

    String retrievedCode(String itemId, int count, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:furnace:retrieved=" + normalize(itemId)
            + ":count=" + Math.max(0, count)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + furnaceMode(normalizedContext)
            + ":focus=" + furnaceFocus(normalizedContext);
    }

    Map<BlockPos, List<String>> balanceLoad(List<BlockPos> furnaces, List<String> itemsToSmelt) {
        List<BlockPos> safeFurnaces = furnaces == null ? List.of() : furnaces;
        List<String> safeItems = itemsToSmelt == null ? List.of() : itemsToSmelt;
        Map<BlockPos, List<String>> assignment = new LinkedHashMap<>();
        if (safeFurnaces.isEmpty()) {
            return assignment;
        }
        for (int index = 0; index < safeFurnaces.size(); index++) {
            assignment.put(safeFurnaces.get(index), new java.util.ArrayList<>());
        }
        for (int index = 0; index < safeItems.size(); index++) {
            BlockPos target = safeFurnaces.get(index % safeFurnaces.size());
            assignment.get(target).add(normalize(safeItems.get(index)));
        }
        return assignment;
    }

    boolean isBalanced(Map<BlockPos, List<String>> assignment) {
        Map<BlockPos, List<String>> safeAssignment = assignment == null ? Map.of() : assignment;
        if (safeAssignment.isEmpty()) {
            return true;
        }
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (List<String> queue : safeAssignment.values()) {
            int size = queue == null ? 0 : queue.size();
            min = Math.min(min, size);
            max = Math.max(max, size);
        }
        return max - min <= LOAD_IMBALANCE_THRESHOLD;
    }

    String emitBalanceCode(Map<BlockPos, List<String>> assignment) {
        Map<BlockPos, List<String>> safeAssignment = assignment == null ? Map.of() : assignment;
        int furnaces = safeAssignment.size();
        int items = safeAssignment.values().stream().mapToInt(List::size).sum();
        return "utility:furnace_balance:furnaces="
            + furnaces
            + ":items="
            + items;
    }

    private String furnaceMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "recover";
        }
        if (containsAny(context, "failure", "failed", "error", "missing", "no_target")) {
            return "guarded";
        }
        if (containsAny(context, "fuel", "smelt", "furnace", "low_supply")) {
            return "supply";
        }
        return "steady";
    }

    private String furnaceFocus(String context) {
        if (containsAny(context, "fuel", "low_supply", "empty")) {
            return "fuel";
        }
        if (containsAny(context, "smelt", "output", "retrieved")) {
            return "output";
        }
        return "furnace";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "item" : value.toLowerCase(Locale.ROOT);
    }
}
