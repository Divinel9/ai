package dev.aicompanion.mod.relationship;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public final class RelationshipMemoryBook {
    private static final int LIMIT = 24;

    private final Deque<MemoryPage> pages = new ArrayDeque<>();

    public MemoryPage remember(String title, String detail, long tick) {
        MemoryPage page = new MemoryPage(title == null ? "memory" : title, detail == null ? "" : detail, tick);
        this.pages.addLast(page);
        while (this.pages.size() > LIMIT) {
            this.pages.removeFirst();
        }
        return page;
    }

    public List<MemoryPage> pages() {
        return List.copyOf(this.pages);
    }

    public record MemoryPage(String title, String detail, long tick) {
    }
}
