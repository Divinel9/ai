package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

public final class CraftingToolUpgrader {
    public record UpgradeOption(String currentTool, String upgradeTo, int tierGain, String statusCode) {}
    public record UpgradeResult(String upgraded, String discarded, String statusCode) {}

    private static final Item[] PICKAXE_TIERS = {
            Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE,
            Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE
    };
    private static final Item[] AXE_TIERS = {
            Items.WOODEN_AXE, Items.STONE_AXE, Items.IRON_AXE,
            Items.DIAMOND_AXE, Items.NETHERITE_AXE
    };
    private static final Item[] SWORD_TIERS = {
            Items.WOODEN_SWORD, Items.STONE_SWORD, Items.IRON_SWORD,
            Items.DIAMOND_SWORD, Items.NETHERITE_SWORD
    };
    private static final Item[] SHOVEL_TIERS = {
            Items.WOODEN_SHOVEL, Items.STONE_SHOVEL, Items.IRON_SHOVEL,
            Items.DIAMOND_SHOVEL, Items.NETHERITE_SHOVEL
    };

    // TODO: Replace hardcoded CRAFT_RECIPES with RecipeManager lookup (fifth copy of recipe data).
    private static final Map<String, String> CRAFT_RECIPES = Map.ofEntries(
            Map.entry("stone_pickaxe", "cobblestone*3+stick*2"),
            Map.entry("iron_pickaxe", "iron_ingot*3+stick*2"),
            Map.entry("diamond_pickaxe", "diamond*3+stick*2"),
            Map.entry("stone_axe", "cobblestone*3+stick*2"),
            Map.entry("iron_axe", "iron_ingot*3+stick*2"),
            Map.entry("diamond_axe", "diamond*3+stick*2"),
            Map.entry("stone_sword", "cobblestone*2+stick*1"),
            Map.entry("iron_sword", "iron_ingot*2+stick*1"),
            Map.entry("diamond_sword", "diamond*2+stick*1"),
            Map.entry("stone_shovel", "cobblestone*1+stick*2"),
            Map.entry("iron_shovel", "iron_ingot*1+stick*2"),
            Map.entry("diamond_shovel", "diamond*1+stick*2")
    );

    public List<UpgradeOption> detectUpgrades(Map<Item, Integer> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return List.of();
        }
        try {
            List<UpgradeOption> options = new ArrayList<>();
            checkTierUpgrade(options, inventory, PICKAXE_TIERS);
            checkTierUpgrade(options, inventory, AXE_TIERS);
            checkTierUpgrade(options, inventory, SWORD_TIERS);
            checkTierUpgrade(options, inventory, SHOVEL_TIERS);
            return List.copyOf(options);
        } catch (Exception e) {
            return List.of();
        }
    }

    public UpgradeResult simulateUpgrade(String currentTool, String upgradeTo) {
        if (currentTool == null || upgradeTo == null) {
            return new UpgradeResult("", "", "upgrade:result:invalid");
        }
        try {
            return new UpgradeResult(upgradeTo, currentTool,
                    "upgrade:result:new=" + upgradeTo + ":old=" + currentTool);
        } catch (Exception e) {
            return new UpgradeResult("", "", "upgrade:result:error");
        }
    }

    public boolean canUpgrade(Map<Item, Integer> inventory, String targetTool) {
        if (inventory == null || targetTool == null) {
            return false;
        }
        try {
            CraftingRecipeResolver resolver = new CraftingRecipeResolver();
            return resolver.hasIngredients(inventory, targetTool);
        } catch (Exception e) {
            return false;
        }
    }

    public int currentTier(Item tool) {
        if (tool == null) {
            return -1;
        }
        String name = itemName(tool);
        if (name.contains("netherite")) return 4;
        if (name.contains("diamond")) return 3;
        if (name.contains("iron")) return 2;
        if (name.contains("stone")) return 1;
        if (name.contains("wooden")) return 0;
        return -1;
    }

    private void checkTierUpgrade(List<UpgradeOption> options, Map<Item, Integer> inventory,
                                  Item[] tiers) {
        int currentIdx = -1;
        for (int i = 0; i < tiers.length; i++) {
            if (inventory.getOrDefault(tiers[i], 0) > 0) {
                currentIdx = i;
            }
        }
        if (currentIdx < 0 || currentIdx >= tiers.length - 1) {
            return;
        }
        for (int next = currentIdx + 1; next < tiers.length; next++) {
            String nextName = itemName(tiers[next]);
            CraftingRecipeResolver resolver = new CraftingRecipeResolver();
            if (resolver.hasIngredients(inventory, nextName)) {
                String currentName = itemName(tiers[currentIdx]);
                int tierGain = next - currentIdx;
                options.add(new UpgradeOption(currentName, nextName, tierGain,
                        "upgrade:option:from=" + currentName + ":to=" + nextName
                                + ":gain=" + tierGain));
                break;
            }
        }
    }

    private static String itemName(Item item) {
        try {
            return net.minecraft.registry.Registries.ITEM.getId(item).getPath();
        } catch (Exception e) {
            return "";
        }
    }
}
