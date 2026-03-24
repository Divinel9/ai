package dev.aicompanion.mod.relationship;

public final class RelationshipInsideJoke {
    public InsideJoke remember(String cue, int laughCount, long tick) {
        boolean recurring = laughCount >= 3;
        return new InsideJoke(cue == null ? "joke" : cue, laughCount, tick, recurring);
    }

    public record InsideJoke(String cue, int laughCount, long tick, boolean recurring) {
    }
}
