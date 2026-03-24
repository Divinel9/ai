package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.item.Item;

public final class CraftingBatchProcessor {
    static final int MAX_BATCH_SIZE = 64;

    public record BatchRequest(String itemName, int count) {}
    public record BatchResult(List<String> crafted, Map<String, Integer> totalIngredients,
                              int totalCrafted, String statusCode) {}
    public record ProgressReport(int completed, int total, double percent, String statusCode) {}

    private final List<BatchRequest> queue = new ArrayList<>();
    private int totalRequested;
    private int totalCompleted;

    public String addToBatch(String itemName, int count) {
        if (itemName == null || itemName.isBlank() || count <= 0) {
            return "batch:add:invalid";
        }
        try {
            int clamped = Math.min(count, MAX_BATCH_SIZE);
            queue.add(new BatchRequest(itemName.trim().toLowerCase(Locale.ROOT), clamped));
            totalRequested += clamped;
            return "batch:add:item=" + itemName.trim().toLowerCase(Locale.ROOT) + ":count=" + clamped;
        } catch (Exception e) {
            return "batch:add:error";
        }
    }

    public BatchResult calculateBatch(Map<Item, Integer> inventory) {
        if (queue.isEmpty()) {
            return new BatchResult(List.of(), Map.of(), 0, "batch:calc:empty");
        }
        try {
            CraftingRecipeResolver resolver = new CraftingRecipeResolver();
            Map<String, Integer> totalIngredients = new LinkedHashMap<>();
            List<String> craftable = new ArrayList<>();
            int crafted = 0;
            for (BatchRequest req : queue) {
                CraftingRecipeResolver.ResolveResult resolved = resolver.findRecipe(req.itemName());
                if (!resolved.found() || resolved.recipe() == null) {
                    continue;
                }
                for (Map.Entry<Item, Integer> ing : resolved.recipe().ingredients().entrySet()) {
                    String ingName = itemName(ing.getKey());
                    totalIngredients.merge(ingName, ing.getValue() * req.count(), Integer::sum);
                }
                craftable.add(req.itemName() + "x" + req.count());
                crafted += req.count();
            }
            return new BatchResult(List.copyOf(craftable), Map.copyOf(totalIngredients), crafted,
                    "batch:calc:items=" + craftable.size() + ":total=" + crafted);
        } catch (Exception e) {
            return new BatchResult(List.of(), Map.of(), 0, "batch:calc:error");
        }
    }

    public ProgressReport markCompleted(int count) {
        try {
            totalCompleted = Math.min(totalRequested, totalCompleted + Math.max(0, count));
            double percent = totalRequested > 0
                    ? (double) totalCompleted / totalRequested * 100.0D : 0.0D;
            return new ProgressReport(totalCompleted, totalRequested, percent,
                    "batch:progress:done=" + totalCompleted + ":total=" + totalRequested
                            + ":pct=" + (int) percent);
        } catch (Exception e) {
            return new ProgressReport(totalCompleted, totalRequested, 0.0D, "batch:progress:error");
        }
    }

    public ProgressReport currentProgress() {
        double percent = totalRequested > 0
                ? (double) totalCompleted / totalRequested * 100.0D : 0.0D;
        return new ProgressReport(totalCompleted, totalRequested, percent,
                "batch:progress:done=" + totalCompleted + ":total=" + totalRequested);
    }

    public void clearBatch() {
        queue.clear();
        totalRequested = 0;
        totalCompleted = 0;
    }

    public int pendingCount() {
        return queue.size();
    }

    private static String itemName(Item item) {
        try {
            return net.minecraft.registry.Registries.ITEM.getId(item).getPath();
        } catch (Exception e) {
            return "";
        }
    }
}
