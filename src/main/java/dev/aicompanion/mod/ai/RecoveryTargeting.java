package dev.aicompanion.mod.ai;

import java.util.Locale;

public final class RecoveryTargeting {
    private RecoveryTargeting() {
    }

    public static String normalizeRequestedMode(String raw) {
        if (raw == null || raw.isBlank()) {
            return "safe";
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT)
            .replace('-', '_')
            .replace(' ', '_');
        return switch (normalized) {
            case "hide", "cover", "shelter", "conceal", "safe_house" -> "hide";
            case "retreat", "escape", "fallback", "back_off", "evade", "hazard_edge" -> "retreat";
            case "regroup", "owner", "player", "follow_owner", "stick_to_me", "close_to_me" -> "regroup";
            default -> "safe";
        };
    }

    public static String inferRequestedModeFromText(String text) {
        String lower = text == null ? "" : text.toLowerCase(Locale.ROOT);
        if (containsAny(lower, "숨", "엄폐", "은신", "shelter", "hide", "cover")) {
            return "hide";
        }
        if (containsAny(lower, "도망", "후퇴", "빠져", "물러", "벗어", "뒤로 와", "살아서 돌아와", "전장 이탈", "run", "retreat", "escape", "fall back")) {
            return "retreat";
        }
        if (containsAny(lower, "내 쪽", "붙어", "합류", "regroup", "come back to me")) {
            return "regroup";
        }
        return "safe";
    }

    public static boolean isRecoveryRequest(String text) {
        String lower = text == null ? "" : text.toLowerCase(Locale.ROOT);
        return containsAny(
            lower,
            "도망",
            "숨자",
            "숨",
            "엄폐",
            "후퇴",
            "빠져",
            "뒤로 와",
            "살아서 돌아와",
            "전장 이탈",
            "안전한 데",
            "안전한 곳",
            "내 쪽",
            "붙어",
            "합류",
            "피해",
            "벗어나",
            "run away",
            "retreat",
            "escape",
            "hide",
            "take cover",
            "get safe",
            "regroup",
            "come back to me",
            "stick to me"
        );
    }

    private static boolean containsAny(String value, String... needles) {
        for (String needle : needles) {
            if (value.contains(needle.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }
}
