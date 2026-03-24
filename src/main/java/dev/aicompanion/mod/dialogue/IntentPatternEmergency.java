package dev.aicompanion.mod.dialogue;

import java.util.List;

public final class IntentPatternEmergency {
    public List<IntentPatternEntry> patterns() {
        return List.of(
            new IntentPatternEntry("help now", "emergency:help", 0.98D),
            new IntentPatternEntry("run away", "emergency:retreat", 0.96D),
            new IntentPatternEntry("creeper behind", "emergency:creeper", 0.97D),
            new IntentPatternEntry("i am dying", "emergency:low_health", 0.97D),
            new IntentPatternEntry("get me out", "emergency:extract", 0.93D),
            new IntentPatternEntry("cover me", "emergency:cover", 0.90D),
            new IntentPatternEntry("block the blast", "emergency:block_blast", 0.89D),
            new IntentPatternEntry("ward off the warden", "emergency:warden", 0.90D),
            new IntentPatternEntry("i am on fire", "emergency:fire", 0.95D),
            new IntentPatternEntry("i am drowning", "emergency:drown", 0.95D),
            new IntentPatternEntry("lost in the cave", "emergency:lost_cave", 0.88D),
            new IntentPatternEntry("too many mobs", "emergency:overrun", 0.92D),
            new IntentPatternEntry("panic teleport", "emergency:teleport", 0.81D),
            new IntentPatternEntry("grab my stuff", "emergency:recover_items", 0.87D),
            new IntentPatternEntry("escort me home", "emergency:escort_home", 0.91D),
            new IntentPatternEntry("shield up now", "emergency:shield", 0.90D),
            new IntentPatternEntry("drink milk", "emergency:cleanse", 0.86D),
            new IntentPatternEntry("danger at base", "emergency:defend_base", 0.84D),
            new IntentPatternEntry("save the villagers", "emergency:villagers", 0.83D),
            new IntentPatternEntry("stay close right now", "emergency:stay_close", 0.89D)
        );
    }
}
