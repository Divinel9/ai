package dev.aicompanion.mod.relationship;

public final class RelationshipDisplayData {
    static final String DISPLAY_LEVEL_STRANGER = "level.stranger";
    static final String DISPLAY_LEVEL_ACQUAINTANCE = "level.acquaintance";
    static final String DISPLAY_LEVEL_FRIEND = "level.friend";
    static final String DISPLAY_LEVEL_CLOSE_FRIEND = "level.close_friend";

    public DisplayData buildDisplayData(RelationshipState state) {
        double trust = state == null ? 0.0D : state.trust();
        String levelCode = trust >= 80.0D
            ? DISPLAY_LEVEL_CLOSE_FRIEND
            : trust >= 50.0D
                ? DISPLAY_LEVEL_FRIEND
                : trust >= 20.0D
                    ? DISPLAY_LEVEL_ACQUAINTANCE
                    : DISPLAY_LEVEL_STRANGER;
        String iconCode = trust >= 80.0D ? "icon.rel.star" : trust >= 50.0D ? "icon.rel.heart" : "icon.rel.dot";
        double progress = Math.max(0.0D, Math.min(1.0D, trust / 100.0D));
        return new DisplayData(levelCode, iconCode, progress);
    }

    public record DisplayData(String levelCode, String iconCode, double progress) {
    }
}
