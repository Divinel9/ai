package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class KnowledgeBlockDB {
    private static final Map<String, BlockInfo> BLOCKS = new HashMap<>();

    static {
        add("stone", new BlockInfo("stone", 1.5, "pickaxe", "wood", "cobblestone", false, 0));
        add("cobblestone", new BlockInfo("cobblestone", 2.0, "pickaxe", "wood", "cobblestone", false, 0));
        add("dirt", new BlockInfo("dirt", 0.5, "shovel", "none", "dirt", false, 0));
        add("grass_block", new BlockInfo("grass_block", 0.6, "shovel", "none", "dirt", false, 0));
        add("sand", new BlockInfo("sand", 0.5, "shovel", "none", "sand", true, 0));
        add("gravel", new BlockInfo("gravel", 0.6, "shovel", "none", "gravel/flint", true, 0));
        add("oak_log", new BlockInfo("oak_log", 2.0, "axe", "none", "oak_log", false, 0));
        add("oak_planks", new BlockInfo("oak_planks", 2.0, "axe", "none", "oak_planks", false, 0));
        add("iron_ore", new BlockInfo("iron_ore", 3.0, "pickaxe", "stone", "raw_iron", false, 0));
        add("gold_ore", new BlockInfo("gold_ore", 3.0, "pickaxe", "iron", "raw_gold", false, 0));
        add("diamond_ore", new BlockInfo("diamond_ore", 3.0, "pickaxe", "iron", "diamond", false, 0));
        add("coal_ore", new BlockInfo("coal_ore", 3.0, "pickaxe", "wood", "coal", false, 0));
        add("copper_ore", new BlockInfo("copper_ore", 3.0, "pickaxe", "stone", "raw_copper", false, 0));
        add("lapis_ore", new BlockInfo("lapis_ore", 3.0, "pickaxe", "stone", "lapis_lazuli", false, 0));
        add("redstone_ore", new BlockInfo("redstone_ore", 3.0, "pickaxe", "iron", "redstone", false, 0));
        add("emerald_ore", new BlockInfo("emerald_ore", 3.0, "pickaxe", "iron", "emerald", false, 0));
        add("ancient_debris", new BlockInfo("ancient_debris", 30.0, "pickaxe", "diamond", "ancient_debris", false, 15));
        add("obsidian", new BlockInfo("obsidian", 50.0, "pickaxe", "diamond", "obsidian", false, 15));
        add("bedrock", new BlockInfo("bedrock", -1.0, "none", "unbreakable", "nothing", false, 18000000));
        add("glass", new BlockInfo("glass", 0.3, "none", "none", "nothing", false, 0));
        add("ice", new BlockInfo("ice", 0.5, "pickaxe", "none", "nothing", false, 0));
        add("netherrack", new BlockInfo("netherrack", 0.4, "pickaxe", "wood", "netherrack", false, 0));
        add("end_stone", new BlockInfo("end_stone", 3.0, "pickaxe", "wood", "end_stone", false, 0));
        add("crying_obsidian", new BlockInfo("crying_obsidian", 50.0, "pickaxe", "diamond", "crying_obsidian", false, 15));
        add("deepslate", new BlockInfo("deepslate", 3.0, "pickaxe", "wood", "cobbled_deepslate", false, 0));
        add("deepslate_diamond_ore", new BlockInfo("deepslate_diamond_ore", 4.5, "pickaxe", "iron", "diamond", false, 0));
        add("sculk", new BlockInfo("sculk", 0.2, "hoe", "none", "sculk", false, 0));
        add("tnt", new BlockInfo("tnt", 0.0, "any", "none", "tnt", false, 0));
    }

    public Optional<BlockInfo> lookup(String blockName) {
        try {
            return Optional.ofNullable(BLOCKS.get(blockName.toLowerCase(Locale.ROOT)));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeBlockDB.lookup failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public List<BlockInfo> getByTool(String toolType) {
        try {
            String lower = toolType.toLowerCase(Locale.ROOT);
            List<BlockInfo> results = new ArrayList<>();
            for (BlockInfo block : BLOCKS.values()) {
                if (block.preferredTool().contains(lower)) {
                    results.add(block);
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeBlockDB.getByTool failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<BlockInfo> getByDrop(String drop) {
        try {
            String lower = drop.toLowerCase(Locale.ROOT);
            List<BlockInfo> results = new ArrayList<>();
            for (BlockInfo block : BLOCKS.values()) {
                if (block.drops().toLowerCase(Locale.ROOT).contains(lower)) {
                    results.add(block);
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeBlockDB.getByDrop failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<String> search(String query) {
        try {
            String lower = query.toLowerCase(Locale.ROOT);
            List<String> results = new ArrayList<>();
            for (BlockInfo block : BLOCKS.values()) {
                if (block.name().contains(lower) || block.drops().contains(lower) || block.preferredTool().contains(lower)) {
                    results.add("Block: " + block.name() + " (hardness:" + block.hardness()
                        + " tool:" + block.preferredTool() + " min:" + block.minToolTier()
                        + ") Drops: " + block.drops()
                        + (block.affectedByGravity() ? " [gravity]" : "")
                        + (block.blastResistance() > 0 ? " [blast:" + block.blastResistance() + "]" : ""));
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeBlockDB.search failed: {}", e.getMessage());
            return List.of();
        }
    }

    public int blockCount() {
        return BLOCKS.size();
    }

    private static void add(String key, BlockInfo info) {
        BLOCKS.put(key, info);
    }

    public record BlockInfo(String name, double hardness, String preferredTool, String minToolTier, String drops, boolean affectedByGravity, int blastResistance) {}
}
