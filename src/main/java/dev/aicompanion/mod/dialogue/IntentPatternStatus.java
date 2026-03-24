package dev.aicompanion.mod.dialogue;

import java.util.List;

public final class IntentPatternStatus {
    public List<IntentPatternEntry> patterns() {
        return List.of(
            new IntentPatternEntry("how are you", "status:general", 0.95D),
            new IntentPatternEntry("health report", "status:health", 0.94D),
            new IntentPatternEntry("what are you doing", "status:activity", 0.91D),
            new IntentPatternEntry("combat status", "status:combat", 0.90D),
            new IntentPatternEntry("inventory status", "status:inventory", 0.88D),
            new IntentPatternEntry("relationship status", "status:relationship", 0.84D),
            new IntentPatternEntry("emotion status", "status:emotion", 0.86D),
            new IntentPatternEntry("location report", "status:location", 0.82D),
            new IntentPatternEntry("task progress", "status:task", 0.87D),
            new IntentPatternEntry("boss timer", "status:boss_timer", 0.81D),
            new IntentPatternEntry("danger level", "status:danger", 0.85D),
            new IntentPatternEntry("armor condition", "status:armor", 0.80D),
            new IntentPatternEntry("weapon durability", "status:weapon", 0.82D),
            new IntentPatternEntry("food level", "status:hunger", 0.79D),
            new IntentPatternEntry("voice queue status", "status:voice", 0.77D),
            new IntentPatternEntry("mood summary", "status:mood", 0.83D),
            new IntentPatternEntry("what changed", "status:changes", 0.75D),
            new IntentPatternEntry("show priorities", "status:priority", 0.76D),
            new IntentPatternEntry("formation status", "status:formation", 0.74D),
            new IntentPatternEntry("give me a summary", "status:summary", 0.89D)
        );
    }
}
