package dev.aicompanion.mod.dialogue;

import java.util.List;

public final class IntentPatternInventory {
    public List<IntentPatternEntry> patterns() {
        return List.of(
            new IntentPatternEntry("open inventory", "inventory:open", 0.90D),
            new IntentPatternEntry("sort inventory", "inventory:sort", 0.94D),
            new IntentPatternEntry("clean up items", "inventory:cleanup", 0.87D),
            new IntentPatternEntry("move items to chest", "inventory:store", 0.92D),
            new IntentPatternEntry("take food out", "inventory:take_food", 0.82D),
            new IntentPatternEntry("equip armor", "inventory:equip_armor", 0.89D),
            new IntentPatternEntry("swap tools", "inventory:swap_tools", 0.84D),
            new IntentPatternEntry("drop junk", "inventory:drop_junk", 0.90D),
            new IntentPatternEntry("count arrows", "inventory:count_arrows", 0.79D),
            new IntentPatternEntry("stash valuables", "inventory:stash_valuables", 0.86D),
            new IntentPatternEntry("grab torches", "inventory:get_torches", 0.81D),
            new IntentPatternEntry("restock blocks", "inventory:restock_blocks", 0.83D),
            new IntentPatternEntry("check durability", "inventory:durability", 0.85D),
            new IntentPatternEntry("empty pockets", "inventory:empty", 0.74D),
            new IntentPatternEntry("move loot over", "inventory:move_loot", 0.80D),
            new IntentPatternEntry("organize hotbar", "inventory:hotbar", 0.88D),
            new IntentPatternEntry("get my shield", "inventory:get_shield", 0.87D),
            new IntentPatternEntry("prepare supplies", "inventory:prepare", 0.82D),
            new IntentPatternEntry("store ore", "inventory:store_ore", 0.79D),
            new IntentPatternEntry("show inventory status", "inventory:status", 0.78D)
        );
    }
}
