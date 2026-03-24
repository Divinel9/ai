package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class KnowledgeBaseManager {
    private final KnowledgeCraftingDB craftingDB = new KnowledgeCraftingDB();
    private final KnowledgeMobDB mobDB = new KnowledgeMobDB();
    private final KnowledgeBiomeDB biomeDB = new KnowledgeBiomeDB();
    private final KnowledgeStructureDB structureDB = new KnowledgeStructureDB();
    private final KnowledgeEnchantmentDB enchantmentDB = new KnowledgeEnchantmentDB();
    private final KnowledgePotionDB potionDB = new KnowledgePotionDB();
    private final KnowledgeBlockDB blockDB = new KnowledgeBlockDB();
    private final KnowledgeItemDB itemDB = new KnowledgeItemDB();
    private final KnowledgeDimensionDB dimensionDB = new KnowledgeDimensionDB();

    public List<String> query(String question) {
        try {
            String lower = question.toLowerCase(Locale.ROOT);
            List<String> results = new ArrayList<>();
            if (lower.contains("craft") || lower.contains("recipe") || lower.contains("make")) {
                results.addAll(craftingDB.search(lower));
            }
            if (lower.contains("mob") || lower.contains("monster") || lower.contains("creature")) {
                results.addAll(mobDB.search(lower));
            }
            if (lower.contains("biome") || lower.contains("terrain") || lower.contains("climate")) {
                results.addAll(biomeDB.search(lower));
            }
            if (lower.contains("structure") || lower.contains("building") || lower.contains("temple")) {
                results.addAll(structureDB.search(lower));
            }
            if (lower.contains("enchant")) {
                results.addAll(enchantmentDB.search(lower));
            }
            if (lower.contains("potion") || lower.contains("brew")) {
                results.addAll(potionDB.search(lower));
            }
            if (lower.contains("block") || lower.contains("mine") || lower.contains("break")) {
                results.addAll(blockDB.search(lower));
            }
            if (lower.contains("item") || lower.contains("tool") || lower.contains("weapon") || lower.contains("food")) {
                results.addAll(itemDB.search(lower));
            }
            if (lower.contains("dimension") || lower.contains("nether") || lower.contains("end") || lower.contains("portal")) {
                results.addAll(dimensionDB.search(lower));
            }
            if (results.isEmpty()) {
                results.addAll(searchAll(lower));
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeBaseManager.query failed: {}", e.getMessage());
            return List.of();
        }
    }

    public Optional<String> quickLookup(String topic) {
        try {
            List<String> results = query(topic);
            return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeBaseManager.quickLookup failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public KnowledgeCraftingDB craftingDB() { return craftingDB; }
    public KnowledgeMobDB mobDB() { return mobDB; }
    public KnowledgeBiomeDB biomeDB() { return biomeDB; }
    public KnowledgeStructureDB structureDB() { return structureDB; }
    public KnowledgeEnchantmentDB enchantmentDB() { return enchantmentDB; }
    public KnowledgePotionDB potionDB() { return potionDB; }
    public KnowledgeBlockDB blockDB() { return blockDB; }
    public KnowledgeItemDB itemDB() { return itemDB; }
    public KnowledgeDimensionDB dimensionDB() { return dimensionDB; }

    private List<String> searchAll(String query) {
        List<String> results = new ArrayList<>();
        results.addAll(craftingDB.search(query));
        results.addAll(mobDB.search(query));
        results.addAll(biomeDB.search(query));
        results.addAll(structureDB.search(query));
        results.addAll(enchantmentDB.search(query));
        results.addAll(potionDB.search(query));
        results.addAll(blockDB.search(query));
        results.addAll(itemDB.search(query));
        results.addAll(dimensionDB.search(query));
        return results;
    }
}
