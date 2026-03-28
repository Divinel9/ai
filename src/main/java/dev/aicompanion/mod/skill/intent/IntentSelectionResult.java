package dev.aicompanion.mod.skill.intent;

import java.util.List;
import java.util.Map;

/**
 * IntentArena의 경쟁 결과.
 */
public record IntentSelectionResult(
        Intent selected,
        List<Intent> suspended,
        Map<Intent, String> droppedWithReasons,
        long tick
) {
    public boolean hasSelection() {
        return selected != null;
    }
}
