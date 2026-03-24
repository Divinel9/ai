package dev.aicompanion.mod.dialogue;

import java.util.List;

public final class IntentPatternNavigation {
    public List<IntentPatternEntry> patterns() {
        return List.of(
            new IntentPatternEntry("go north", "navigation:north", 0.90D),
            new IntentPatternEntry("go south", "navigation:south", 0.90D),
            new IntentPatternEntry("go east", "navigation:east", 0.90D),
            new IntentPatternEntry("go west", "navigation:west", 0.90D),
            new IntentPatternEntry("follow me", "navigation:follow", 0.95D),
            new IntentPatternEntry("lead the way", "navigation:lead", 0.88D),
            new IntentPatternEntry("return home", "navigation:home", 0.93D),
            new IntentPatternEntry("find a village", "navigation:village", 0.89D),
            new IntentPatternEntry("head underground", "navigation:descend", 0.82D),
            new IntentPatternEntry("climb the mountain", "navigation:ascend", 0.84D),
            new IntentPatternEntry("cross the ocean", "navigation:ocean_cross", 0.83D),
            new IntentPatternEntry("path around danger", "navigation:avoid_danger", 0.87D),
            new IntentPatternEntry("regroup here", "navigation:regroup", 0.86D),
            new IntentPatternEntry("wait at this spot", "navigation:hold", 0.85D),
            new IntentPatternEntry("patrol the area", "navigation:patrol", 0.84D),
            new IntentPatternEntry("circle the base", "navigation:circle_base", 0.76D),
            new IntentPatternEntry("mark this location", "navigation:mark", 0.79D),
            new IntentPatternEntry("find the portal", "navigation:portal", 0.88D),
            new IntentPatternEntry("move to cover", "navigation:cover", 0.80D),
            new IntentPatternEntry("come back to me", "navigation:return_to_player", 0.94D)
        );
    }
}
