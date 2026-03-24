package dev.aicompanion.mod.dialogue;

import java.util.List;

public final class IntentPatternUtility {
    public List<IntentPatternEntry> patterns() {
        return List.of(
            new IntentPatternEntry("craft torches", "utility:craft_torch", 0.91D),
            new IntentPatternEntry("use the furnace", "utility:furnace", 0.88D),
            new IntentPatternEntry("sleep now", "utility:sleep", 0.90D),
            new IntentPatternEntry("set spawn here", "utility:set_spawn", 0.84D),
            new IntentPatternEntry("place a chest", "utility:place_chest", 0.86D),
            new IntentPatternEntry("smelt ore", "utility:smelt", 0.89D),
            new IntentPatternEntry("cook food", "utility:cook", 0.85D),
            new IntentPatternEntry("light the area", "utility:light", 0.87D),
            new IntentPatternEntry("repair gear", "utility:repair", 0.84D),
            new IntentPatternEntry("use anvil", "utility:anvil", 0.82D),
            new IntentPatternEntry("open crafting table", "utility:crafting_table", 0.83D),
            new IntentPatternEntry("brew potions", "utility:brew", 0.88D),
            new IntentPatternEntry("activate lever", "utility:lever", 0.77D),
            new IntentPatternEntry("ring the bell", "utility:bell", 0.74D),
            new IntentPatternEntry("fill the bucket", "utility:bucket", 0.76D),
            new IntentPatternEntry("plant a bed", "utility:place_bed", 0.72D),
            new IntentPatternEntry("open the map", "utility:map", 0.79D),
            new IntentPatternEntry("use the grindstone", "utility:grindstone", 0.80D),
            new IntentPatternEntry("clean enchantments", "utility:disenchant", 0.75D),
            new IntentPatternEntry("charge respawn anchor", "utility:anchor", 0.81D)
        );
    }
}
