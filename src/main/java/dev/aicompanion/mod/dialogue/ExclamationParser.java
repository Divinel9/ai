package dev.aicompanion.mod.dialogue;

import java.util.List;
import java.util.Locale;

public final class ExclamationParser {
    static final List<String> EXCLAMATION_MARKERS = RegistryLexicon.getExclamationMarkers();
    static final String STATUS_EMOTION_SHARE = "nlu:emotion:share";
    static final String EXCL_SURPRISE = "excl.surprise";
    static final String EXCL_FEAR = "excl.fear";
    static final String EXCL_JOY = "excl.joy";

    public String parseExclamation(String input) {
        String normalized = input == null ? "" : input.trim().toLowerCase(Locale.ROOT);
        return EXCLAMATION_MARKERS.stream().anyMatch(normalized::contains) ? STATUS_EMOTION_SHARE : "";
    }

    public String inferFromExclamation(String exclamation) {
        String normalized = exclamation == null ? "" : exclamation.trim().toLowerCase(Locale.ROOT);
        if (RegistryLexicon.matchesExclFear(normalized)) {
            return EXCL_FEAR;
        }
        if (RegistryLexicon.matchesExclSurprise(normalized)) {
            return EXCL_SURPRISE;
        }
        if (RegistryLexicon.matchesExclJoy(normalized)) {
            return EXCL_JOY;
        }
        return "";
    }

    public boolean isEmotionalExclamation(String input) {
        return !parseExclamation(input).isBlank() || !inferFromExclamation(input).isBlank();
    }
}
