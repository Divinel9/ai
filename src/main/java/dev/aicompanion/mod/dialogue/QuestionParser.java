package dev.aicompanion.mod.dialogue;

import java.util.List;
import java.util.Locale;

public final class QuestionParser {
    static final List<String> STATUS_QUESTION_MARKERS = List.of(
        "뭐 하고",
        "뭐해",
        "지금 뭐",
        "어디 있어",
        "어디 있",
        "상태 어때"
    );
    static final List<String> STAT_MARKERS = List.of("체력", "배고픔", "경험치", "피", "허기", "배고파", "피곤");
    static final List<String> INVENTORY_MARKERS = List.of("인벤토리", "인벤", "가방", "뭐 있어", "들고 있어", "가지고 있어", "갖고있어", "갖고 있어");
    private static final List<String> QUESTION_ENDINGS = List.of("?", "어때", "얼마야", "얼마나", "있어", "뭐야", "했어");

    public boolean parseStatusQuestion(String input) {
        String normalized = normalize(input);
        return looksLikeQuestion(normalized)
            && STATUS_QUESTION_MARKERS.stream().anyMatch(normalized::contains);
    }

    public boolean parseStatQuestion(String input) {
        String normalized = normalize(input);
        return looksLikeQuestion(normalized)
            && STAT_MARKERS.stream().anyMatch(normalized::contains);
    }

    public boolean parseInventoryQuestion(String input) {
        String normalized = normalize(input);
        return looksLikeQuestion(normalized)
            && INVENTORY_MARKERS.stream().anyMatch(normalized::contains);
    }

    public String classifyQuestion(String input) {
        if (parseStatQuestion(input)) {
            return "question:stat";
        }
        if (parseInventoryQuestion(input)) {
            return "question:inventory";
        }
        if (parseStatusQuestion(input)) {
            return "question:status";
        }
        return "question:general";
    }

    private static String normalize(String input) {
        return input == null ? "" : input.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean looksLikeQuestion(String normalized) {
        if (normalized == null || normalized.isBlank()) {
            return false;
        }
        if (normalized.endsWith("?") || normalized.endsWith("？")) {
            return true;
        }
        return QUESTION_ENDINGS.stream().anyMatch(normalized::endsWith)
            || normalized.contains("뭐 ")
            || normalized.contains("얼마");
    }
}
