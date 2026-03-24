package dev.aicompanion.mod.dialogue.curriculum;

public enum RelationshipLevel {
    STRANGER,
    ACQUAINTANCE,
    FRIENDLY,
    CLOSE,
    BEST_FRIEND;

    public static RelationshipLevel fromCode(String relationshipCode) {
        return switch (relationshipCode == null ? "" : relationshipCode) {
            case "best_friend" -> BEST_FRIEND;
            case "friend" -> FRIENDLY;
            case "acquaintance" -> ACQUAINTANCE;
            default -> STRANGER;
        };
    }
}
