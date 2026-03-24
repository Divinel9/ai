package dev.aicompanion.mod.dialogue;

import java.util.List;
import java.util.Locale;

public final class ConversationRepairHandler {
    static final String REPAIR_INDICATOR_CODE = "nlu.repair_detect";
    static final double REPAIR_CONFIDENCE = 0.7D;
    static final int REINTERPRET_MAX_ATTEMPTS = 2;
    private static final String REINTERPRET_CODE = "nlu.reinterpret";
    private static final List<String> REPAIR_PREFIXES = List.of(
        "아니 그게 아니라",
        "아니 그건 아니고",
        "아니 말고",
        "그거 말고",
        "이거 말고",
        "저거 말고",
        "정정",
        "다시 말할게",
        "아니지"
    );
    private static final List<String> REPAIR_FILLERS = List.of("아니", "말고", "그게", "그건", "그거", "이거", "저거");

    public String detectRepair(String playerMessage) {
        String normalized = normalize(playerMessage);
        for (String marker : RegistryLexicon.getRepairMarkers()) {
            if (normalized.contains(marker)) {
                return REPAIR_INDICATOR_CODE;
            }
        }
        for (String prefix : REPAIR_PREFIXES) {
            if (normalized.startsWith(prefix)) {
                return REPAIR_INDICATOR_CODE;
            }
        }
        return "";
    }

    public String reinterpretAfterRepair(String correctionMessage, String previousInterpretation) {
        String corrected = normalize(correctionMessage);
        if (corrected.isBlank()) {
            return previousInterpretation == null ? "" : previousInterpretation;
        }
        String previous = sanitize(previousInterpretation);
        String strippedCorrection = stripRepairMarkers(corrected);
        String sanitizedCorrection = sanitize(strippedCorrection.isBlank() ? corrected : strippedCorrection);
        return REINTERPRET_CODE + ":previous=" + previous + ":correction=" + sanitizedCorrection;
    }

    private String stripRepairMarkers(String message) {
        String repaired = message;
        for (String marker : RegistryLexicon.getRepairMarkers()) {
            repaired = repaired.replace(marker, "");
        }
        for (String prefix : REPAIR_PREFIXES) {
            if (repaired.startsWith(prefix)) {
                repaired = repaired.substring(prefix.length()).trim();
            }
        }
        for (String filler : REPAIR_FILLERS) {
            if (repaired.startsWith(filler + " ")) {
                repaired = repaired.substring(filler.length()).trim();
            }
        }
        return repaired.trim();
    }

    private String sanitize(String value) {
        String normalized = value == null ? "" : value.trim();
        return normalized.replace(':', '_').replace(' ', '_');
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
