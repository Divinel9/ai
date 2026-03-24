package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

public final class CraftingPriorityPlanner {
    static final int PRIORITY_CRITICAL = 100;
    static final int PRIORITY_HIGH = 75;
    static final int PRIORITY_MEDIUM = 50;
    static final int PRIORITY_LOW = 25;

    public enum Situation { FRESH_START, HOSTILE_AREA, LOW_PROTECTION, HUNGRY, EXPLORING, MINING, GENERAL }

    public record CraftPriority(String itemName, int priority, String reason, String statusCode) {}

    public List<CraftPriority> planPriorities(Situation situation, Map<Item, Integer> inventory) {
        if (situation == null || inventory == null) {
            return List.of();
        }
        try {
            List<CraftPriority> priorities = new ArrayList<>();
            switch (situation) {
                case FRESH_START -> planFreshStart(priorities, inventory);
                case HOSTILE_AREA -> planHostile(priorities, inventory);
                case LOW_PROTECTION -> planProtection(priorities, inventory);
                case HUNGRY -> planFood(priorities, inventory);
                case EXPLORING -> planExploring(priorities, inventory);
                case MINING -> planMining(priorities, inventory);
                case GENERAL -> planGeneral(priorities, inventory);
            }
            priorities.sort(Comparator.comparingInt((CraftPriority p) -> -p.priority()));
            return List.copyOf(priorities);
        } catch (Exception e) {
            return List.of();
        }
    }

    public Situation detectSituation(Map<Item, Integer> inventory, boolean hostileNearby,
                                     int armorDefense, int hungerLevel) {
        try {
            boolean hasTools = hasAny(inventory, Items.WOODEN_PICKAXE, Items.STONE_PICKAXE,
                    Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE);
            if (!hasTools && totalItems(inventory) < 10) {
                return Situation.FRESH_START;
            }
            if (hungerLevel >= 14) {
                return Situation.HUNGRY;
            }
            if (hostileNearby) {
                return Situation.HOSTILE_AREA;
            }
            if (armorDefense < 5) {
                return Situation.LOW_PROTECTION;
            }
            return Situation.GENERAL;
        } catch (Exception e) {
            return Situation.GENERAL;
        }
    }

    public String topPriorityCraft(Situation situation, Map<Item, Integer> inventory) {
        List<CraftPriority> priorities = planPriorities(situation, inventory);
        if (priorities.isEmpty()) {
            return "";
        }
        return priorities.get(0).itemName();
    }

    private void planFreshStart(List<CraftPriority> list, Map<Item, Integer> inventory) {
        addIfCraftable(list, "crafting_table", PRIORITY_CRITICAL, "need workstation", inventory);
        addIfCraftable(list, "wooden_pickaxe", PRIORITY_CRITICAL, "need basic mining tool", inventory);
        addIfCraftable(list, "wooden_sword", PRIORITY_HIGH, "need basic weapon", inventory);
        addIfCraftable(list, "wooden_axe", PRIORITY_HIGH, "need wood chopping tool", inventory);
        addIfCraftable(list, "torch", PRIORITY_MEDIUM, "need light", inventory);
    }

    private void planHostile(List<CraftPriority> list, Map<Item, Integer> inventory) {
        addIfCraftable(list, "diamond_sword", PRIORITY_CRITICAL, "best melee for combat", inventory);
        addIfCraftable(list, "iron_sword", PRIORITY_HIGH, "good melee weapon", inventory);
        addIfCraftable(list, "stone_sword", PRIORITY_MEDIUM, "basic melee weapon", inventory);
        addIfCraftable(list, "shield", PRIORITY_HIGH, "block attacks", inventory);
        addIfCraftable(list, "iron_chestplate", PRIORITY_MEDIUM, "combat armor", inventory);
    }

    private void planProtection(List<CraftPriority> list, Map<Item, Integer> inventory) {
        addIfCraftable(list, "diamond_chestplate", PRIORITY_CRITICAL, "best protection", inventory);
        addIfCraftable(list, "iron_chestplate", PRIORITY_HIGH, "good armor", inventory);
        addIfCraftable(list, "iron_helmet", PRIORITY_HIGH, "head protection", inventory);
        addIfCraftable(list, "iron_leggings", PRIORITY_MEDIUM, "leg protection", inventory);
        addIfCraftable(list, "iron_boots", PRIORITY_MEDIUM, "foot protection", inventory);
        addIfCraftable(list, "shield", PRIORITY_MEDIUM, "damage blocking", inventory);
    }

    private void planFood(List<CraftPriority> list, Map<Item, Integer> inventory) {
        addIfCraftable(list, "bread", PRIORITY_CRITICAL, "need food urgently", inventory);
    }

    private void planExploring(List<CraftPriority> list, Map<Item, Integer> inventory) {
        addIfCraftable(list, "torch", PRIORITY_HIGH, "light for exploring", inventory);
        addIfCraftable(list, "bucket", PRIORITY_MEDIUM, "utility for exploration", inventory);
        addIfCraftable(list, "chest", PRIORITY_LOW, "storage at camp", inventory);
    }

    private void planMining(List<CraftPriority> list, Map<Item, Integer> inventory) {
        addIfCraftable(list, "diamond_pickaxe", PRIORITY_CRITICAL, "best mining tool", inventory);
        addIfCraftable(list, "iron_pickaxe", PRIORITY_HIGH, "good mining tool", inventory);
        addIfCraftable(list, "stone_pickaxe", PRIORITY_MEDIUM, "basic mining tool", inventory);
        addIfCraftable(list, "torch", PRIORITY_MEDIUM, "mine lighting", inventory);
        addIfCraftable(list, "bucket", PRIORITY_LOW, "lava/water handling", inventory);
    }

    private void planGeneral(List<CraftPriority> list, Map<Item, Integer> inventory) {
        addIfCraftable(list, "iron_pickaxe", PRIORITY_MEDIUM, "general utility", inventory);
        addIfCraftable(list, "torch", PRIORITY_LOW, "lighting", inventory);
        addIfCraftable(list, "chest", PRIORITY_LOW, "storage", inventory);
    }

    private void addIfCraftable(List<CraftPriority> list, String item, int priority,
                                String reason, Map<Item, Integer> inventory) {
        CraftingRecipeResolver resolver = new CraftingRecipeResolver();
        if (resolver.hasIngredients(inventory, item)) {
            list.add(new CraftPriority(item, priority, reason,
                    "craft:priority:item=" + item + ":pri=" + priority));
        }
    }

    private static boolean hasAny(Map<Item, Integer> inventory, Item... items) {
        for (Item item : items) {
            if (inventory.getOrDefault(item, 0) > 0) {
                return true;
            }
        }
        return false;
    }

    private static int totalItems(Map<Item, Integer> inventory) {
        return inventory.values().stream().mapToInt(Integer::intValue).sum();
    }
}
