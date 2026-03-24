package dev.aicompanion.mod.dialogue;

import java.util.List;
import java.util.Locale;

public final class UndoRedoDetector {
    static final String UNDO_INTENT_CODE = "nlu.undo";
    static final String REDO_INTENT_CODE = "nlu.redo";
    private static final List<String> UNDO_MARKERS = List.of("되돌려", "취소", "원래대로", "없던 걸로", "롤백");
    private static final List<String> REDO_MARKERS = List.of("다시 해", "다시해", "한 번 더", "한번 더", "또 해", "재실행");
    private static final List<String> REDO_ACTION_SUFFIXES = List.of("해", "해줘", "해 봐", "해봐", "시작", "실행");

    public String detectUndoRedo(String playerMessage) {
        String normalized = normalize(playerMessage);
        if (matchesAny(normalized, UNDO_MARKERS) || RegistryLexicon.matchesUndo(normalized)) {
            return UNDO_INTENT_CODE;
        }
        if (matchesRedo(normalized) || RegistryLexicon.matchesRedo(normalized)) {
            return REDO_INTENT_CODE;
        }
        return "";
    }

    private static boolean matchesRedo(String normalized) {
        if (normalized.isBlank()) {
            return false;
        }
        if (matchesAny(normalized, REDO_MARKERS)) {
            return true;
        }
        if (!normalized.contains("다시")) {
            return false;
        }
        for (String suffix : REDO_ACTION_SUFFIXES) {
            if (normalized.contains("다시 " + suffix) || normalized.endsWith("다시" + suffix)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesAny(String normalized, List<String> markers) {
        for (String marker : markers) {
            if (marker != null && !marker.isBlank() && normalized.contains(marker)) {
                return true;
            }
        }
        return false;
    }

    private static String normalize(String playerMessage) {
        if (playerMessage == null) {
            return "";
        }
        return playerMessage.toLowerCase(Locale.ROOT)
            .replace(",", " ")
            .replace(".", " ")
            .replace("!", " ")
            .replace("?", " ")
            .replaceAll("\\s+", " ")
            .trim();
    }
}
