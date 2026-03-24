package dev.aicompanion.mod.combat.strategy;

import java.util.Comparator;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import net.minecraft.item.ItemStack;

public final class PostCombatBehavior {
    static final double POST_COMBAT_RECOVERY_THRESHOLD = 0.5D;
    public static final int RECOVERY_WAIT_TICKS = 200;
    static final int LOOT_SEARCH_RADIUS = 8;
    static final int LOOT_COLLECT_DELAY_TICKS = 40;
    public static final int LOOT_PRIORITY_RARE = 100;
    public static final int LOOT_PRIORITY_EQUIPMENT = 75;
    public static final int LOOT_PRIORITY_RESOURCE = 50;
    public static final int LOOT_PRIORITY_COMMON = 25;
    public static final double SECURE_LOOT_RADIUS = 10.0D;
    public static final double UNSAFE_LOOT_RADIUS = 5.0D;
    private static final float LOW_HEALTH_THRESHOLD = 0.35F;
    private static final String ACTION_RECOVER = "recover";
    private static final String ACTION_LOOT = "loot";
    private static final String ACTION_REGROUP = "regroup";
    private static final String ACTION_GUARD = "guard";

    public boolean shouldWaitForRecovery(double healthPercent) {
        return healthPercent < POST_COMBAT_RECOVERY_THRESHOLD;
    }

    public LootCollectionPlan collectLoot(BlockPos combatArea, int searchRadius) {
        return new LootCollectionPlan(combatArea == null ? BlockPos.ORIGIN : combatArea, Math.max(searchRadius, LOOT_SEARCH_RADIUS), LOOT_COLLECT_DELAY_TICKS);
    }

    public List<ItemStack> prioritizeLoot(List<ItemStack> droppedItems) {
        if (droppedItems == null) {
            return List.of();
        }
        return droppedItems.stream()
            .sorted(Comparator.comparingInt((ItemStack stack) -> lootPriority(stack == null ? "" : stack.getItem().toString())).reversed())
            .toList();
    }

    public double getLootCollectionRadius(boolean areaSecure) {
        return areaSecure ? SECURE_LOOT_RADIUS : UNSAFE_LOOT_RADIUS;
    }

    public String selectPostCombatAction(float health, boolean hasDrops, boolean playerNearby) {
        if (health <= LOW_HEALTH_THRESHOLD) {
            return ACTION_RECOVER;
        }
        if (hasDrops) {
            return ACTION_LOOT;
        }
        if (!playerNearby) {
            return ACTION_REGROUP;
        }
        return ACTION_GUARD;
    }

    private int lootPriority(String itemName) {
        String normalized = itemName == null ? "" : itemName.toLowerCase();
        if (normalized.contains("netherite") || normalized.contains("diamond") || normalized.contains("totem")) {
            return LOOT_PRIORITY_RARE;
        }
        if (normalized.contains("sword") || normalized.contains("bow") || normalized.contains("armor")) {
            return LOOT_PRIORITY_EQUIPMENT;
        }
        if (normalized.contains("iron") || normalized.contains("gold") || normalized.contains("emerald")) {
            return LOOT_PRIORITY_RESOURCE;
        }
        return LOOT_PRIORITY_COMMON;
    }

    public record LootCollectionPlan(BlockPos center, int radius, int delayTicks) {
    }
}
