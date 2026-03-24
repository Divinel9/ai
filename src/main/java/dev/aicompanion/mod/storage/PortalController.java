package dev.aicompanion.mod.storage;

import java.util.Locale;

public final class PortalController {
    public static String inferPortalSubaction(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("찾아")) return "find";
        if (lower.contains("들어") || lower.contains("enter")) return "enter";
        if (lower.contains("만들") || lower.contains("켜") || lower.contains("점화")) return "build";
        return "";
    }

    public static String summarizePortalAction(String subaction) {
        return switch (subaction == null ? "" : subaction) {
            case "find" -> "근처 포탈 위치를 찾아볼게요";
            case "enter" -> "포탈로 이동해 들어가볼게요";
            case "build" -> "포탈 프레임과 점화 가능 여부를 확인할게요";
            default -> "";
        };
    }
}
