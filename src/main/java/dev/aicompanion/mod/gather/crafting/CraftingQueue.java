package dev.aicompanion.mod.gather.crafting;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.Queue;

public final class CraftingQueue {
    public static final int MAX_CRAFT_QUEUE = 20;

    private final Queue<CraftRequest> queue = new ArrayDeque<>();

    public boolean enqueue(String itemId, int count) {
        if (itemId == null || itemId.isBlank() || count <= 0 || this.queue.size() >= MAX_CRAFT_QUEUE) {
            return false;
        }
        this.queue.offer(new CraftRequest(itemId, count));
        return true;
    }

    public boolean isEmpty() {
        return this.queue.isEmpty();
    }

    public String peekItemId() {
        CraftRequest next = this.queue.peek();
        return next == null ? "" : next.itemId();
    }

    public CraftingResult processNext(Map<String, Integer> inventory) {
        CraftRequest next = this.queue.peek();
        if (next == null) {
            return new CraftingResult("", 0, false, "gather:craft:queue_empty");
        }
        Map<String, Integer> required = RecipeMaterialCalculator.calculateMaterials(next.itemId(), next.count());
        boolean sufficient = required.entrySet().stream()
            .allMatch(entry -> inventory.getOrDefault(entry.getKey(), 0) >= entry.getValue());
        if (!sufficient) {
            return new CraftingResult(next.itemId(), next.count(), false, "gather:craft:waiting:item=" + next.itemId());
        }
        this.queue.poll();
        return new CraftingResult(next.itemId(), next.count(), true, "gather:craft:complete:item=" + next.itemId() + ":count=" + next.count());
    }

    private record CraftRequest(String itemId, int count) {
    }

    public record CraftingResult(String itemId, int count, boolean crafted, String statusCode) {
    }
}
