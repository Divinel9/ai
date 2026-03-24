package dev.aicompanion.mod.relationship;

public final class NicknameGenerator {
    public static final int NICKNAME_THRESHOLD = 60;

    private NicknameGenerator() {
    }

    public static String generateNickname(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "";
        }
        String trimmed = fullName.trim();
        if (isKorean(trimmed)) {
            String stem = trimmed.length() >= 2 ? trimmed.substring(0, 2) : trimmed;
            return stem + "아";
        }
        return trimmed.length() <= 3 ? trimmed : trimmed.substring(0, 3);
    }

    public static boolean shouldUseNickname(RelationshipState state) {
        return state != null && state.familiarity() >= NICKNAME_THRESHOLD;
    }

    private static boolean isKorean(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        char first = text.charAt(0);
        return first >= '\uAC00' && first <= '\uD7A3';
    }
}
