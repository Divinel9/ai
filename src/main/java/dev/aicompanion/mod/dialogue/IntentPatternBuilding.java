package dev.aicompanion.mod.dialogue;

import java.util.List;

public final class IntentPatternBuilding {
    public List<IntentPatternEntry> patterns() {
        return List.of(
            new IntentPatternEntry("build a house", "building:house", 0.94D),
            new IntentPatternEntry("make a wall", "building:wall", 0.88D),
            new IntentPatternEntry("place a roof", "building:roof", 0.84D),
            new IntentPatternEntry("expand the base", "building:expand_base", 0.86D),
            new IntentPatternEntry("decorate this room", "building:decorate", 0.80D),
            new IntentPatternEntry("build a bridge", "building:bridge", 0.91D),
            new IntentPatternEntry("raise a tower", "building:tower", 0.87D),
            new IntentPatternEntry("patch the floor", "building:floor", 0.78D),
            new IntentPatternEntry("fix the doorway", "building:doorway", 0.79D),
            new IntentPatternEntry("lay foundation", "building:foundation", 0.82D),
            new IntentPatternEntry("make a storage room", "building:storage_room", 0.85D),
            new IntentPatternEntry("build defenses", "building:defense", 0.83D),
            new IntentPatternEntry("place windows", "building:windows", 0.76D),
            new IntentPatternEntry("frame the entrance", "building:entrance", 0.77D),
            new IntentPatternEntry("construct a barn", "building:barn", 0.89D),
            new IntentPatternEntry("shape the staircase", "building:stairs", 0.75D),
            new IntentPatternEntry("add support beams", "building:supports", 0.74D),
            new IntentPatternEntry("build a dock", "building:dock", 0.88D),
            new IntentPatternEntry("fill this gap", "building:fill_gap", 0.72D),
            new IntentPatternEntry("outline the structure", "building:outline", 0.73D)
        );
    }
}
