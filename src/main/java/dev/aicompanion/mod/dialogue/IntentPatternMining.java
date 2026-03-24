package dev.aicompanion.mod.dialogue;

import java.util.List;

public final class IntentPatternMining {
    public List<IntentPatternEntry> patterns() {
        return List.of(
            new IntentPatternEntry("mine coal", "mining:coal", 0.92D),
            new IntentPatternEntry("mine iron", "mining:iron", 0.92D),
            new IntentPatternEntry("find diamond", "mining:diamond", 0.95D),
            new IntentPatternEntry("dig down", "mining:descend", 0.80D),
            new IntentPatternEntry("strip mine", "mining:strip", 0.90D),
            new IntentPatternEntry("clear tunnel", "mining:tunnel", 0.84D),
            new IntentPatternEntry("break deepslate", "mining:deepslate", 0.82D),
            new IntentPatternEntry("collect stone", "mining:stone", 0.76D),
            new IntentPatternEntry("gather ore", "mining:ore", 0.88D),
            new IntentPatternEntry("harvest redstone", "mining:redstone", 0.90D),
            new IntentPatternEntry("look for gold", "mining:gold", 0.87D),
            new IntentPatternEntry("grab copper", "mining:copper", 0.85D),
            new IntentPatternEntry("get lapis", "mining:lapis", 0.86D),
            new IntentPatternEntry("search cave ore", "mining:cave_scan", 0.83D),
            new IntentPatternEntry("mine obsidian", "mining:obsidian", 0.91D),
            new IntentPatternEntry("gather ancient debris", "mining:ancient_debris", 0.96D),
            new IntentPatternEntry("dig a shaft", "mining:shaft", 0.81D),
            new IntentPatternEntry("open a quarry", "mining:quarry", 0.78D),
            new IntentPatternEntry("excavate this area", "mining:excavate", 0.79D),
            new IntentPatternEntry("farm blocks underground", "mining:block_loop", 0.74D)
        );
    }
}
