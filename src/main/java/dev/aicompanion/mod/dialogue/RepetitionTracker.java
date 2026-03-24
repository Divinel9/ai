package dev.aicompanion.mod.dialogue;

public final class RepetitionTracker {
    static final int REPEAT_ANNOYANCE_THRESHOLD = 3;
    static final String STATUS_ANNOYED_REPEAT = "nlu:annoyed:repeat";
    public static final int RESPONSE_DEDUP_WINDOW = 10;
    public static final double RESPONSE_SIMILARITY_THRESHOLD = 0.9D;
    public static final int MAX_ALTERNATIVES = 5;

    private String lastCommand = "";
    private int count;

    public String trackRepetition(String command) {
        String normalized = command == null ? "" : command.trim();
        if (normalized.equals(this.lastCommand)) {
            this.count++;
        } else {
            this.lastCommand = normalized;
            this.count = 1;
        }
        return this.count >= REPEAT_ANNOYANCE_THRESHOLD ? STATUS_ANNOYED_REPEAT : "";
    }

    public boolean isRepetitiveResponse(String responseCode, java.util.List<String> recentResponses) {
        if (responseCode == null || recentResponses == null) {
            return false;
        }
        return recentResponses.stream()
            .limit(RESPONSE_DEDUP_WINDOW)
            .anyMatch(recent -> responseCode.equals(recent));
    }

    public String selectAlternative(String originalCode, java.util.List<String> recentCodes) {
        if (!isRepetitiveResponse(originalCode, recentCodes)) {
            return originalCode;
        }
        for (int index = 1; index <= MAX_ALTERNATIVES; index++) {
            String candidate = originalCode + ".alt" + index;
            if (recentCodes == null || !recentCodes.contains(candidate)) {
                return candidate;
            }
        }
        return originalCode + ".alt_fallback";
    }

    public int repeatCount() {
        return this.count;
    }
}
