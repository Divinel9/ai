package dev.aicompanion.mod.task.quality;

import java.util.List;
import java.util.Locale;

public final class InfiniteLoopDetector {
    public static final int LOOP_REPETITION_THRESHOLD = 5;

    public boolean detectLoop(List<String> recentActions, int maxRepetitions) {
        if (recentActions == null || recentActions.isEmpty()) {
            return false;
        }
        int threshold = maxRepetitions > 0 ? maxRepetitions : LOOP_REPETITION_THRESHOLD;
        if (recentActions.size() < threshold) {
            return false;
        }
        String expected = normalize(recentActions.get(recentActions.size() - 1));
        int repetitions = 0;
        for (int index = recentActions.size() - 1; index >= 0; index--) {
            if (!normalize(recentActions.get(index)).equals(expected)) {
                break;
            }
            repetitions++;
        }
        return repetitions >= threshold;
    }

    private static String normalize(String action) {
        return action == null ? "" : action.trim().toLowerCase(Locale.ROOT);
    }
}
