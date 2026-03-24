package dev.aicompanion.mod.dialogue;

public final class DangerZoneCommentary {
    public DangerLine comment(String zoneType, int threatScore, boolean escapeRouteKnown) {
        String focus = threatScore >= 8 ? "extreme" : threatScore >= 5 ? "warning" : "watch";
        String message = "dialogue:danger_zone:type=" + sanitize(zoneType) + ":focus=" + focus;
        return new DangerLine(message, focus, escapeRouteKnown);
    }

    private String sanitize(String value) {
        return value == null || value.isBlank() ? "zone" : value.trim().toLowerCase();
    }

    public record DangerLine(String message, String focus, boolean escapeRouteKnown) {
    }
}
