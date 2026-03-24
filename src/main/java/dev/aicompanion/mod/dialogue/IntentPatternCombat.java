package dev.aicompanion.mod.dialogue;

import java.util.List;

public final class IntentPatternCombat {
    public List<IntentPatternEntry> patterns() {
        return List.of(
            new IntentPatternEntry("attack that mob", "combat:attack", 0.95D),
            new IntentPatternEntry("shoot the skeleton", "combat:ranged_attack", 0.93D),
            new IntentPatternEntry("raise shield", "combat:shield_up", 0.92D),
            new IntentPatternEntry("retreat now", "combat:retreat", 0.90D),
            new IntentPatternEntry("protect me", "combat:escort", 0.94D),
            new IntentPatternEntry("flank from the side", "combat:flank", 0.86D),
            new IntentPatternEntry("focus the creeper", "combat:focus_creeper", 0.91D),
            new IntentPatternEntry("switch to bow", "combat:swap_bow", 0.89D),
            new IntentPatternEntry("switch to sword", "combat:swap_sword", 0.89D),
            new IntentPatternEntry("dodge the projectile", "combat:dodge", 0.87D),
            new IntentPatternEntry("use a potion", "combat:potion", 0.84D),
            new IntentPatternEntry("heal up", "combat:heal", 0.88D),
            new IntentPatternEntry("break line of sight", "combat:los_break", 0.82D),
            new IntentPatternEntry("kite the target", "combat:kite", 0.81D),
            new IntentPatternEntry("block the blast", "combat:block_blast", 0.78D),
            new IntentPatternEntry("finish the boss", "combat:boss_finish", 0.90D),
            new IntentPatternEntry("hold this choke point", "combat:hold_choke", 0.83D),
            new IntentPatternEntry("taunt the enemy", "combat:aggro", 0.75D),
            new IntentPatternEntry("clear the raid", "combat:raid_clear", 0.87D),
            new IntentPatternEntry("watch for ambush", "combat:ambush_watch", 0.80D)
        );
    }
}
