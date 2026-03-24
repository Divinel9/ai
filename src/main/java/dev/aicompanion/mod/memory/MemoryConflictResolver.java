package dev.aicompanion.mod.memory;

public final class MemoryConflictResolver {
    public static final String CONFLICT_STRATEGY_NEWER_WINS = "conflict.newer";
    public static final String CONFLICT_STRATEGY_HIGHER_CONFIDENCE = "conflict.confidence";
    public static final double CONFLICT_TIME_WINDOW = 200.0D;

    private final MemoryConfidenceScorer confidenceScorer = new MemoryConfidenceScorer();

    public MemoryEvent resolveConflict(MemoryEvent older, MemoryEvent newer, long currentTick) {
        if (older == null) {
            return newer;
        }
        if (newer == null) {
            return older;
        }
        float olderConfidence = this.confidenceScorer.scoreConfidence(older, currentTick);
        float newerConfidence = this.confidenceScorer.scoreConfidence(newer, currentTick);
        if (newerConfidence > olderConfidence) {
            return attachStrategy(newer, CONFLICT_STRATEGY_HIGHER_CONFIDENCE);
        }
        if (olderConfidence > newerConfidence) {
            return attachStrategy(older, CONFLICT_STRATEGY_HIGHER_CONFIDENCE);
        }
        return attachStrategy(newer.gameTime() >= older.gameTime() ? newer : older, CONFLICT_STRATEGY_NEWER_WINS);
    }

    private static MemoryEvent attachStrategy(MemoryEvent winner, String strategy) {
        if (winner == null) {
            return null;
        }
        String summary = winner.summary().contains(strategy) ? winner.summary() : winner.summary() + ":" + strategy;
        return new MemoryEvent(winner.type(), summary, winner.importance(), winner.gameTime(), winner.position());
    }

    public MemoryEvent resolve(MemoryEvent left, MemoryEvent right) {
        if (left == null) {
            return right;
        }
        if (right == null) {
            return left;
        }
        boolean sameSpot = left.position() != null && left.position().equals(right.position());
        boolean closeInTime = Math.abs(left.gameTime() - right.gameTime()) <= CONFLICT_TIME_WINDOW;
        MemoryEvent winner = resolveConflict(left, right, Math.max(left.gameTime(), right.gameTime()));
        if (!sameSpot || !closeInTime) {
            return winner;
        }
        MemoryEvent loser = winner == left ? right : left;
        String mergedSummary = winner.summary().contains(loser.summary()) ? winner.summary() : winner.summary() + ":merged_from=" + loser.summary();
        return new MemoryEvent(winner.type(), mergedSummary, Math.max(left.importance(), right.importance()), Math.max(left.gameTime(), right.gameTime()), winner.position());
    }
}
