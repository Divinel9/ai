package dev.aicompanion.mod.memory;

public enum MemoryEventType {
    PLAYER_ACTION,
    COMMAND,
    HAZARD,
    RELATIONSHIP_CHANGE,
    OBSERVATION,
    POINT_OF_INTEREST,
    ACTION_OUTCOME,
    EVALUATION,
    REFLECTION,
    DEMONSTRATION,
    COMBAT,
    BUILD,
    EXPLORE,
    GATHER;

    public double getDefaultImportance() {
        return switch (this) {
            case COMBAT, HAZARD -> 0.8D;
            case BUILD -> 0.6D;
            case EXPLORE, POINT_OF_INTEREST -> 0.5D;
            case GATHER, ACTION_OUTCOME, EVALUATION -> 0.4D;
            case PLAYER_ACTION, RELATIONSHIP_CHANGE -> 0.45D;
            default -> 0.3D;
        };
    }

    public double getDecayRate() {
        return switch (this) {
            case COMBAT, HAZARD -> 0.0002D;
            case POINT_OF_INTEREST, BUILD -> 0.0004D;
            case EXPLORE, GATHER, ACTION_OUTCOME -> 0.0006D;
            default -> 0.001D;
        };
    }

    public boolean shouldAutoLog() {
        return switch (this) {
            case HAZARD, COMBAT, POINT_OF_INTEREST, BUILD, EXPLORE, GATHER -> true;
            default -> false;
        };
    }
}
