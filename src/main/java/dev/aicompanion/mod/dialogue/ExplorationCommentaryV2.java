package dev.aicompanion.mod.dialogue;

public final class ExplorationCommentaryV2 {
    public ExplorationLine comment(String region, boolean structureFound, boolean riskHigh, double distanceFromBase) {
        String focus = structureFound ? "structure" : riskHigh ? "hazard" : distanceFromBase > 500.0D ? "expedition" : "scout";
        String message = "dialogue:explore_v2:region=" + sanitize(region) + ":focus=" + focus;
        return new ExplorationLine(message, focus, distanceFromBase);
    }

    private String sanitize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.trim().toLowerCase();
    }

    public record ExplorationLine(String message, String focus, double distanceFromBase) {
    }
}
