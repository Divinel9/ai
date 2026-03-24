package dev.aicompanion.mod.memory.index;

import dev.aicompanion.mod.memory.MemoryEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class TemporalMemoryIndex {
    private final List<MemoryEvent> ordered = new ArrayList<>();

    public void clear() {
        this.ordered.clear();
    }

    public void indexByTime(MemoryEvent event) {
        if (event == null) {
            return;
        }
        this.ordered.add(event);
        this.ordered.sort(Comparator.comparingLong(MemoryEvent::gameTime));
    }

    public List<MemoryEvent> queryByTimeRange(long startTick, long endTick) {
        return this.ordered.stream()
            .filter(event -> event.gameTime() >= startTick && event.gameTime() <= endTick)
            .toList();
    }
}
