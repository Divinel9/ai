package dev.aicompanion.mod.memory.query;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemorySystem;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.util.math.BlockPos;

public final class MemoryQueryBuilder {
    private final MemorySystem memory;
    private String type = "";
    private String tag = "";
    private long after = Long.MIN_VALUE;
    private long before = Long.MAX_VALUE;
    private int limit = 10;
    private BlockPos center;
    private int radius = -1;

    public MemoryQueryBuilder(MemorySystem memory) {
        this.memory = memory;
    }

    public MemoryQueryBuilder type(String type) {
        this.type = type == null ? "" : type;
        return this;
    }

    public MemoryQueryBuilder ofType(String type) {
        return type(type);
    }

    public MemoryQueryBuilder tag(String tag) {
        this.tag = tag == null ? "" : tag;
        return this;
    }

    public MemoryQueryBuilder after(long tick) {
        this.after = tick;
        return this;
    }

    public MemoryQueryBuilder since(long tick) {
        return after(tick);
    }

    public MemoryQueryBuilder before(long tick) {
        this.before = tick;
        return this;
    }

    public MemoryQueryBuilder near(BlockPos center, int radius) {
        this.center = center;
        this.radius = radius;
        return this;
    }

    public MemoryQueryBuilder nearPos(BlockPos center, int radius) {
        return near(center, radius);
    }

    public MemoryQueryBuilder limit(int limit) {
        this.limit = Math.max(1, limit);
        return this;
    }

    public List<MemoryEvent> execute() {
        if (this.memory == null) {
            return List.of();
        }
        List<MemoryEvent> source = new ArrayList<>(this.memory.snapshot());
        return source.stream()
            .filter(event -> this.type.isBlank() || event.type().name().equalsIgnoreCase(this.type) || event.type().name().replace("_", "").equalsIgnoreCase(this.type.replace("_", "")))
            .filter(event -> this.tag.isBlank() || matchesTag(event))
            .filter(event -> event.gameTime() >= this.after && event.gameTime() <= this.before)
            .filter(event -> this.center == null || (event.position() != null && event.position().isWithinDistance(this.center, Math.max(0, this.radius))))
            .sorted(java.util.Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(this.limit)
            .toList();
    }

    private boolean matchesTag(MemoryEvent event) {
        String normalized = this.tag.toLowerCase(Locale.ROOT);
        if (normalized.contains("*")) {
            String prefix = normalized.substring(0, normalized.indexOf('*'));
            return this.memory.tagsFor(event).stream().anyMatch(tagValue -> tagValue.startsWith(prefix));
        }
        return this.memory.tagsFor(event).contains(normalized);
    }
}
