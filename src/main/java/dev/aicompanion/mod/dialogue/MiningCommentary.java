package dev.aicompanion.mod.dialogue;

public final class MiningCommentary {
    public MiningLine comment(String oreType, int depth, boolean hazardNearby, boolean inventoryFull) {
        String focus = hazardNearby ? "hazard" : inventoryFull ? "return" : depth < 0 ? "deep" : "progress";
        String message = "dialogue:mining:ore=" + sanitize(oreType) + ":depth=" + depth + ":focus=" + focus;
        return new MiningLine(message, focus, hazardNearby);
    }

    private String sanitize(String value) {
        return value == null || value.isBlank() ? "stone" : value.trim().toLowerCase();
    }

    public record MiningLine(String message, String focus, boolean caution) {
    }
}
