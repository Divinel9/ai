package dev.aicompanion.mod.memory.index;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.Comparator;
import java.util.List;

public final class ImportanceRanker {
    public ImportanceRanker() {}

    public static List<MemoryEvent> rankByImportance(List<MemoryEvent> events) {
        if (events == null || events.isEmpty()) {
            return List.of();
        }
        return events.stream()
            .sorted(Comparator.comparingInt(MemoryEvent::importance).reversed().thenComparingLong(MemoryEvent::gameTime).reversed())
            .toList();
    }

    public static double rank(float baseImportance, long ageTicks, int accessCount, boolean playerInvolved) {
        return rank((double) baseImportance, ageTicks, accessCount, playerInvolved);
    }

    public static double rank(double baseImportance, long ageTicks, int accessCount, boolean playerInvolved) {
        double decay = Math.max(0.0D, baseImportance - (Math.max(0L, ageTicks) * 0.00001D));
        double accessBonus = Math.max(0, accessCount) * 0.05D;
        double playerBonus = playerInvolved ? 0.15D : 0.0D;
        return Math.max(0.0D, decay + accessBonus + playerBonus);
    }

    public static List<MemoryEvent> getTopN(List<MemoryEvent> events, int n) {
        if (events == null || events.isEmpty() || n <= 0) {
            return List.of();
        }
        return events.stream()
            .sorted(Comparator
                .comparingDouble((MemoryEvent event) -> rank(
                    event.importance() / 5.0F,
                    0L,
                    0,
                    event.type() == MemoryEventType.PLAYER_ACTION
                ))
                .reversed()
                .thenComparingLong(MemoryEvent::gameTime).reversed())
            .limit(n)
            .toList();
    }
}
