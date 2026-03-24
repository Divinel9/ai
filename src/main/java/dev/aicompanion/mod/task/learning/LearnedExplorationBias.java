package dev.aicompanion.mod.task.learning;

import dev.aicompanion.mod.dialogue.ContextResolver.Direction8;
import java.util.EnumMap;
import java.util.Map;

public final class LearnedExplorationBias {
    private final Map<Direction8, int[]> explorationStats = new EnumMap<>(Direction8.class);

    public Direction8 getExplorationBias() {
        return getPreferredDirection();
    }

    public void recordExploration(String direction, boolean foundLoot) {
        Direction8 resolved = parse(direction);
        int[] stats = this.explorationStats.computeIfAbsent(resolved, ignored -> new int[2]);
        stats[0]++;
        if (foundLoot) {
            stats[1]++;
        }
    }

    public Direction8 getPreferredDirection() {
        return this.explorationStats.entrySet().stream()
            .max((left, right) -> Double.compare(getExplorationScore(right.getKey().name()), getExplorationScore(left.getKey().name())))
            .map(Map.Entry::getKey)
            .orElse(Direction8.NORTH);
    }

    public double getExplorationScore(String direction) {
        Direction8 resolved = parse(direction);
        int[] stats = this.explorationStats.get(resolved);
        if (stats == null || stats[0] <= 0) {
            return 0.0D;
        }
        return stats[1] / (double) stats[0];
    }

    private static Direction8 parse(String direction) {
        if (direction == null || direction.isBlank()) {
            return Direction8.NORTH;
        }
        try {
            return Direction8.valueOf(direction.toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return Direction8.NORTH;
        }
    }
}
