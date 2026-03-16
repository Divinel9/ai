package dev.aicompanion.mod.ownership;

import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.minecraft.world.GameRules;

public final class OwnershipRules {
    public static final GameRules.Key<GameRules.BooleanRule> SHARED_OWNERSHIP = GameRuleRegistry.register(
        "aiCompanionSharedOwnership",
        GameRules.Category.PLAYER,
        GameRuleFactory.createBooleanRule(false)
    );
    public static final GameRules.Key<GameRules.BooleanRule> REPLACE_ON_SUMMON = GameRuleRegistry.register(
        "aiCompanionReplaceOnSummon",
        GameRules.Category.PLAYER,
        GameRuleFactory.createBooleanRule(false)
    );

    private OwnershipRules() {
    }

    public static void register() {
    }
}
