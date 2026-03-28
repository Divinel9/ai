package dev.aicompanion.mod.capability;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.item.Item;
import net.minecraft.item.AxeItem;
import net.minecraft.item.HoeItem;
import net.minecraft.item.MiningToolItem;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.SwordItem;
import net.minecraft.item.FishingRodItem;
import net.minecraft.item.ShearsItem;
import net.minecraft.item.BucketItem;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ShieldItem;
import net.minecraft.item.Items;
import net.minecraft.item.ToolMaterial;
import net.minecraft.registry.Registries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Maps items to what actions/skills they enable.
 * <p>
 * Built dynamically from the item registry using item class types and properties,
 * NOT hardcoded lists. When mods add new tool types that extend vanilla classes,
 * they are automatically picked up.
 */
public final class ItemAffordanceIndex {

    /**
     * What an item enables: which skills it unlocks and what blocks/entities it can interact with.
     */
    public record Affordance(
        String itemId,
        String toolCategory,        // pickaxe, axe, shovel, hoe, sword, bow, fishing_rod, shears, bucket, shield, other
        List<String> enabledSkills, // skill names this item enables or enhances
        List<String> capabilities,  // human-readable capabilities ("can mine stone", "can shear sheep")
        int tierLevel               // 0=hand, 1=wood, 2=stone, 3=iron, 4=diamond, 5=netherite
    ) {}

    private final Map<String, Affordance> affordances = new HashMap<>();

    // Reverse index: skill name -> items that enable it
    private final Map<String, List<String>> skillToItems = new HashMap<>();

    private static volatile ItemAffordanceIndex instance;

    private ItemAffordanceIndex() {}

    public static ItemAffordanceIndex getInstance() {
        return instance;
    }

    /**
     * Build the index by scanning the entire item registry.
     * Call once at startup after registries are frozen.
     */
    public static synchronized ItemAffordanceIndex build() {
        ItemAffordanceIndex index = new ItemAffordanceIndex();
        int count = 0;

        for (Item item : Registries.ITEM) {
            try {
                Affordance aff = classify(item);
                if (aff != null) {
                    index.affordances.put(aff.itemId(), aff);
                    for (String skill : aff.enabledSkills()) {
                        index.skillToItems.computeIfAbsent(skill, k -> new ArrayList<>()).add(aff.itemId());
                    }
                    count++;
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[ItemAffordance] Failed to classify item: {}", e.getMessage());
            }
        }

        AiCompanionMod.LOGGER.info("[ItemAffordance] Built index with {} tool/actionable items", count);
        instance = index;
        return index;
    }

    /**
     * Get the affordance for a specific item ID.
     */
    public Affordance get(String itemId) {
        return affordances.get(normalize(itemId));
    }

    /**
     * Get all items that enable a specific skill.
     */
    public List<String> itemsForSkill(String skillName) {
        return skillToItems.getOrDefault(skillName, List.of());
    }

    /**
     * Check if any item in the given set enables the specified skill.
     */
    public boolean canDoSkill(Set<String> heldItems, String skillName) {
        List<String> needed = skillToItems.get(skillName);
        if (needed == null || needed.isEmpty()) return true; // skill doesn't need specific items
        for (String item : needed) {
            if (heldItems.contains(item)) return true;
        }
        return false;
    }

    /**
     * Get the best tier level available in inventory for a tool category.
     */
    public int bestTierFor(Set<String> heldItems, String toolCategory) {
        int best = -1;
        for (String itemId : heldItems) {
            Affordance aff = affordances.get(itemId);
            if (aff != null && aff.toolCategory().equals(toolCategory)) {
                best = Math.max(best, aff.tierLevel());
            }
        }
        return best;
    }

    /**
     * Compact summary for LLM prompt: what tools the companion has and what they enable.
     */
    public String summarizeForPrompt(Set<String> heldItems) {
        if (heldItems.isEmpty()) return "No tools.";
        StringBuilder sb = new StringBuilder();
        Set<String> allCaps = new HashSet<>();
        for (String itemId : heldItems) {
            Affordance aff = affordances.get(itemId);
            if (aff != null) {
                allCaps.addAll(aff.capabilities());
            }
        }
        if (allCaps.isEmpty()) return "No special tool capabilities.";
        sb.append("Tool capabilities: ");
        int i = 0;
        for (String cap : allCaps) {
            if (i > 0) sb.append(", ");
            sb.append(cap);
            i++;
            if (i >= 10) { // cap at 10 for prompt size
                sb.append("...");
                break;
            }
        }
        return sb.toString();
    }

    public int size() {
        return affordances.size();
    }

    // ── Classification logic (from item types, NOT hardcoded IDs) ─────────

    private static Affordance classify(Item item) {
        String itemId = Registries.ITEM.getId(item).getPath();

        // Pickaxe
        if (item instanceof PickaxeItem) {
            int tier = miningToolTier(item);
            List<String> skills = List.of("mine_block");
            List<String> caps = buildMiningCaps("pickaxe", tier);
            return new Affordance(itemId, "pickaxe", skills, caps, tier);
        }

        // Axe
        if (item instanceof AxeItem) {
            int tier = miningToolTier(item);
            List<String> skills = List.of("mine_block");
            List<String> caps = buildMiningCaps("axe", tier);
            return new Affordance(itemId, "axe", skills, caps, tier);
        }

        // Shovel
        if (item instanceof ShovelItem) {
            int tier = miningToolTier(item);
            List<String> skills = List.of("mine_block", "dig_area");
            List<String> caps = List.of("can dig dirt/sand/gravel", "can make paths");
            return new Affordance(itemId, "shovel", skills, caps, tier);
        }

        // Hoe
        if (item instanceof HoeItem) {
            int tier = miningToolTier(item);
            List<String> skills = List.of("till_soil", "harvest_crops");
            List<String> caps = List.of("can till soil", "can harvest crops efficiently");
            return new Affordance(itemId, "hoe", skills, caps, tier);
        }

        // Sword
        if (item instanceof SwordItem) {
            int tier = swordTier(item);
            List<String> skills = List.of("attack", "defend");
            List<String> caps = List.of("melee combat (tier " + tier + ")");
            return new Affordance(itemId, "sword", skills, caps, tier);
        }

        // Bow
        if (item instanceof BowItem) {
            List<String> skills = List.of("attack", "defend");
            List<String> caps = List.of("ranged combat");
            return new Affordance(itemId, "bow", skills, caps, 3);
        }

        // Crossbow
        if (item instanceof CrossbowItem) {
            List<String> skills = List.of("attack", "defend");
            List<String> caps = List.of("ranged combat (crossbow)");
            return new Affordance(itemId, "crossbow", skills, caps, 3);
        }

        // Shield
        if (item instanceof ShieldItem) {
            List<String> skills = List.of("defend");
            List<String> caps = List.of("can block attacks");
            return new Affordance(itemId, "shield", skills, caps, 2);
        }

        // Fishing rod
        if (item instanceof FishingRodItem) {
            List<String> skills = List.of("fish");
            List<String> caps = List.of("can fish");
            return new Affordance(itemId, "fishing_rod", skills, caps, 1);
        }

        // Shears
        if (item instanceof ShearsItem) {
            List<String> skills = List.of("shear");
            List<String> caps = List.of("can shear sheep", "can harvest leaves/vines");
            return new Affordance(itemId, "shears", skills, caps, 2);
        }

        // Bucket (check specific bucket items by type)
        if (item instanceof BucketItem) {
            List<String> skills = new ArrayList<>();
            List<String> caps = new ArrayList<>();
            // Empty bucket enables milking
            if (item == Items.BUCKET) {
                skills.add("milk");
                caps.add("can milk cows");
                caps.add("can pick up water/lava");
            }
            if (!skills.isEmpty()) {
                return new Affordance(itemId, "bucket", skills, caps, 2);
            }
        }

        // Lead
        if (item == Items.LEAD) {
            return new Affordance(itemId, "lead", List.of("tame"), List.of("can leash animals"), 1);
        }

        // Bone (taming wolves)
        if (item == Items.BONE) {
            return new Affordance(itemId, "taming_item", List.of("tame"), List.of("can tame wolves"), 1);
        }

        // Saddle
        if (item == Items.SADDLE) {
            return new Affordance(itemId, "saddle", List.of("ride"), List.of("can saddle/ride horse/pig/strider"), 1);
        }

        // Torch
        if (item == Items.TORCH || item == Items.SOUL_TORCH) {
            return new Affordance(itemId, "light_source", List.of("light_area"), List.of("can light up dark areas"), 0);
        }

        // Not a tool/actionable item — skip
        return null;
    }

    private static int miningToolTier(Item item) {
        if (!(item instanceof MiningToolItem)) return 0;
        try {
            // Use default stack's max damage (durability) as tier proxy
            int durability = new net.minecraft.item.ItemStack(item).getMaxDamage();
            if (durability >= 2031) return 5; // netherite
            if (durability >= 1561) return 4; // diamond
            if (durability >= 250) return 3;  // iron
            if (durability >= 131) return 2;  // stone
            return 1; // wood/gold
        } catch (Exception e) {
            return 1;
        }
    }

    private static int swordTier(Item item) {
        if (!(item instanceof SwordItem)) return 0;
        try {
            int durability = new net.minecraft.item.ItemStack(item).getMaxDamage();
            if (durability >= 2031) return 5;
            if (durability >= 1561) return 4;
            if (durability >= 250) return 3;
            if (durability >= 131) return 2;
            return 1;
        } catch (Exception e) {
            return 1;
        }
    }

    private static List<String> buildMiningCaps(String toolType, int tier) {
        List<String> caps = new ArrayList<>();
        switch (toolType) {
            case "pickaxe" -> {
                caps.add("can mine stone/ores");
                if (tier >= 2) caps.add("can mine iron ore");
                if (tier >= 3) caps.add("can mine diamond/gold ore, redstone");
                if (tier >= 4) caps.add("can mine obsidian");
            }
            case "axe" -> {
                caps.add("can chop wood/logs");
                caps.add("can strip logs");
            }
        }
        return caps;
    }

    private static String normalize(String itemId) {
        if (itemId == null) return "";
        String id = itemId.toLowerCase(java.util.Locale.ROOT).trim();
        if (id.startsWith("minecraft:")) id = id.substring("minecraft:".length());
        return id;
    }
}
