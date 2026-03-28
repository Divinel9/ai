package dev.aicompanion.mod.capability;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.data.RecipeGraphBuilder;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.skill.DefaultSkillRegistry;
import dev.aicompanion.mod.skill.SkillDescriptor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Compiles all capabilities from registry/recipes/tags/inventory into a queryable {@link CapabilityGraph}.
 * <p>
 * Built once at startup, refreshed when inventory changes.
 * All capability metadata is derived from the game's own registries and the companion's
 * current state — no hardcoded skill lists beyond the domain classification of registered skills.
 */
public final class CapabilityCompiler {

    private final DefaultSkillRegistry skillRegistry;
    private volatile CapabilityGraph lastGraph;
    private long lastRefreshTick = -1;

    public CapabilityCompiler(DefaultSkillRegistry skillRegistry) {
        this.skillRegistry = skillRegistry;
    }

    /**
     * Compile capabilities from all sources. Call once at startup and then refresh periodically.
     */
    public CapabilityGraph compile(CompanionEntity companion) {
        long start = System.nanoTime();

        RecipeGraphBuilder recipes = RecipeGraphBuilder.getInstance();
        ItemAffordanceIndex itemIndex = ItemAffordanceIndex.getInstance();
        EntityInteractionIndex entityIndex = EntityInteractionIndex.getInstance();

        if (recipes == null) {
            AiCompanionMod.LOGGER.warn("[CapabilityCompiler] RecipeGraphBuilder not yet built, skipping compile");
            return lastGraph;
        }
        if (itemIndex == null) {
            AiCompanionMod.LOGGER.warn("[CapabilityCompiler] ItemAffordanceIndex not yet built, skipping compile");
            return lastGraph;
        }
        if (entityIndex == null) {
            AiCompanionMod.LOGGER.warn("[CapabilityCompiler] EntityInteractionIndex not yet built, skipping compile");
            return lastGraph;
        }

        // Gather current inventory items
        Set<String> inventoryItemIds = gatherInventoryItems(companion);

        // Gather nearby blocks/entities from perception
        Set<String> nearbyBlockIds = new HashSet<>();
        Set<String> nearbyEntityIds = new HashSet<>();
        gatherPerception(companion, nearbyBlockIds, nearbyEntityIds);

        // Build capabilities for each registered skill
        List<SkillCapability> capabilities = new ArrayList<>();
        for (String skillName : skillRegistry.allSkillNames()) {
            SkillDescriptor desc = skillRegistry.descriptor(skillName);
            if (desc == null) continue;

            SkillCapability cap = buildCapability(
                skillName, desc, inventoryItemIds, nearbyBlockIds, nearbyEntityIds,
                itemIndex, entityIndex, companion
            );
            capabilities.add(cap);
        }

        CapabilityGraph graph = new CapabilityGraph(
            capabilities, inventoryItemIds, nearbyBlockIds, nearbyEntityIds,
            recipes, itemIndex, entityIndex
        );

        long durationUs = (System.nanoTime() - start) / 1000;
        AiCompanionMod.LOGGER.debug("[CapabilityCompiler] Compiled {} capabilities in {}us", capabilities.size(), durationUs);

        this.lastGraph = graph;
        return graph;
    }

    /**
     * Refresh capability surface. Returns cached graph if nothing changed.
     * Synchronized to prevent read-modify-write race on lastGraph / lastRefreshTick.
     */
    public synchronized CapabilityGraph refresh(CompanionEntity companion, long worldTick) {
        if (lastGraph != null && worldTick - lastRefreshTick < 200) {
            return lastGraph;
        }
        lastRefreshTick = worldTick;
        return compile(companion);
    }

    /**
     * Get the last compiled graph (may be null if never compiled).
     */
    public CapabilityGraph lastGraph() {
        return lastGraph;
    }

    /**
     * Invalidate the cached graph, forcing recompile on next refresh().
     * Call when inventory, equipment, or world state changes significantly.
     * Event-driven invalidation (V37-V39 통합: request-time full recompute 금지).
     */
    public void invalidateCache() {
        lastRefreshTick = -1;
        AiCompanionMod.LOGGER.debug("[CapabilityCompiler] Cache invalidated (event-driven)");
    }

    /**
     * Returns a compact capability view for hot path use.
     * Returns the cached graph without recomputing.
     * If no graph is cached, returns null.
     */
    public CapabilityGraph compactView() {
        return lastGraph; // hot path에서는 캐시된 결과만
    }

    // ── Inventory gathering ─────────────────────────────────────────────────

    private static Set<String> gatherInventoryItems(CompanionEntity companion) {
        Set<String> items = new HashSet<>();
        try {
            InventoryController inv = companion.getInventoryController();
            if (inv != null) {
                Map<String, Integer> snapshot = inv.snapshotStoredItemCounts();
                items.addAll(snapshot.keySet());
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[CapabilityCompiler] Failed to read inventory: {}", e.getMessage());
        }
        return items;
    }

    // ── Perception gathering ────────────────────────────────────────────────

    private static void gatherPerception(CompanionEntity companion, Set<String> nearbyBlocks, Set<String> nearbyEntities) {
        try {
            CompanionPerceptionSnapshot perception = companion.getPerceptionSnapshot();
            if (perception == null) return;

            // Extract entity type IDs from perception strings (format: "type:cow" or "cow" or "cow(d=5)")
            if (perception.nearbyEntities() != null) {
                for (String entry : perception.nearbyEntities()) {
                    String entityId = extractEntityId(entry);
                    if (!entityId.isEmpty()) {
                        nearbyEntities.add(entityId);
                    }
                }
            }

            // Extract block IDs from interactable blocks
            if (perception.nearbyInteractableBlocks() != null) {
                for (String entry : perception.nearbyInteractableBlocks()) {
                    String blockId = extractBlockId(entry);
                    if (!blockId.isEmpty()) {
                        nearbyBlocks.add(blockId);
                    }
                }
            }

            // Infer workstation availability from counts
            if (perception.nearbyContainerBlocks() > 0) {
                nearbyBlocks.add("chest"); // at least one container nearby
            }
            if (perception.nearbyWorkstationBlocks() > 0) {
                nearbyBlocks.add("crafting_table"); // approximation
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[CapabilityCompiler] Perception gathering failed: {}", e.getMessage());
        }
    }

    private static String extractEntityId(String entry) {
        if (entry == null || entry.isBlank()) return "";
        // Handle formats: "cow", "cow(d=5)", "type:cow", "minecraft:cow"
        String s = entry.toLowerCase(java.util.Locale.ROOT).trim();
        int paren = s.indexOf('(');
        if (paren > 0) s = s.substring(0, paren);
        int colon = s.lastIndexOf(':');
        if (colon >= 0) s = s.substring(colon + 1);
        return s.trim();
    }

    private static String extractBlockId(String entry) {
        if (entry == null || entry.isBlank()) return "";
        String s = entry.toLowerCase(java.util.Locale.ROOT).trim();
        int paren = s.indexOf('(');
        if (paren > 0) s = s.substring(0, paren);
        int colon = s.lastIndexOf(':');
        if (colon >= 0) s = s.substring(colon + 1);
        return s.trim();
    }

    // ── Skill capability building ───────────────────────────────────────────

    private static SkillCapability buildCapability(
            String skillName,
            SkillDescriptor desc,
            Set<String> inventoryItems,
            Set<String> nearbyBlocks,
            Set<String> nearbyEntities,
            ItemAffordanceIndex itemIndex,
            EntityInteractionIndex entityIndex,
            CompanionEntity companion) {

        // Determine domain, requirements, and feasibility from the skill name
        // and the current state. Domain classification is based on the skill's
        // inherent nature (what section it was registered under).
        SkillMeta meta = classifySkill(skillName);

        // Check feasibility
        boolean feasible = true;
        String infeasibilityReason = null;

        // Check required items
        if (!meta.requiredItems.isEmpty()) {
            for (String req : meta.requiredItems) {
                if (!inventoryItems.contains(req)) {
                    // Check if any item of the right category exists
                    if (itemIndex != null && !checkToolCategory(inventoryItems, req, itemIndex)) {
                        feasible = false;
                        infeasibilityReason = "missing " + req;
                        break;
                    }
                }
            }
        }

        // Check required stations
        if (feasible && !meta.requiredStations.isEmpty()) {
            for (String station : meta.requiredStations) {
                if (!nearbyBlocks.contains(station)) {
                    feasible = false;
                    infeasibilityReason = "need nearby " + station;
                    break;
                }
            }
        }

        // Check entity targets for animal skills
        if (feasible && !meta.targetTypes.isEmpty() && meta.domain.equals("animal")) {
            boolean anyNearby = false;
            for (String target : meta.targetTypes) {
                if (nearbyEntities.contains(target) || target.equals("any")) {
                    anyNearby = true;
                    break;
                }
            }
            if (!anyNearby) {
                feasible = false;
                infeasibilityReason = "no target " + String.join("/", meta.targetTypes) + " nearby";
            }
        }

        // Health/hunger checks for survival skills
        if (feasible && skillName.equals("eat")) {
            boolean hasFood = false;
            for (String item : inventoryItems) {
                // Check if item is food (very basic: items containing common food names)
                // This is approximate; actual food detection uses Item.getFoodComponent()
                if (isFoodItem(item)) {
                    hasFood = true;
                    break;
                }
            }
            if (!hasFood) {
                feasible = false;
                infeasibilityReason = "no food in inventory";
            }
        }

        if (feasible) {
            return SkillCapability.feasible(
                skillName, meta.domain,
                meta.requiredItems, meta.requiredStations,
                meta.targetTypes, meta.estimatedTicks, meta.riskLevel
            );
        } else {
            return new SkillCapability(
                skillName, meta.domain,
                meta.requiredItems, meta.requiredStations,
                meta.targetTypes, meta.estimatedTicks, meta.riskLevel,
                false, infeasibilityReason
            );
        }
    }

    /**
     * Check if the player has a tool in the required category.
     * E.g., "pickaxe" is satisfied by wooden_pickaxe, stone_pickaxe, etc.
     */
    private static boolean checkToolCategory(Set<String> items, String requirement, ItemAffordanceIndex index) {
        // If it's a specific item, check directly
        if (items.contains(requirement)) return true;

        // Check if it's a category name
        for (String item : items) {
            ItemAffordanceIndex.Affordance aff = index.get(item);
            if (aff != null && aff.toolCategory().equals(requirement)) {
                return true;
            }
        }
        return false;
    }

    // TODO: Replace string-matching isFoodItem with Item.getFoodComponent() != null check via registry lookup.
    private static boolean isFoodItem(String itemId) {
        // Common food items in Minecraft — detected by naming patterns
        return itemId.contains("cooked_") || itemId.contains("bread") || itemId.contains("apple")
            || itemId.contains("carrot") || itemId.contains("potato") || itemId.contains("melon")
            || itemId.contains("beef") || itemId.contains("porkchop") || itemId.contains("chicken")
            || itemId.contains("mutton") || itemId.contains("rabbit") || itemId.contains("cod")
            || itemId.contains("salmon") || itemId.contains("stew") || itemId.contains("cake")
            || itemId.contains("cookie") || itemId.contains("pie") || itemId.contains("berry")
            || itemId.contains("dried_kelp") || itemId.contains("mushroom_stew")
            || itemId.equals("golden_carrot") || itemId.equals("golden_apple");
    }

    // ── Skill domain classification ─────────────────────────────────────────

    private record SkillMeta(
        String domain,
        List<String> requiredItems,
        List<String> requiredStations,
        List<String> targetTypes,
        int estimatedTicks,
        float riskLevel
    ) {}

    /**
     * Classify a skill by its name to determine domain, requirements, etc.
     * This is the only place where skill names are mapped to metadata.
     */
    private static SkillMeta classifySkill(String skillName) {
        return switch (skillName) {
            // Movement
            case "goto", "follow", "stay", "explore", "retreat", "flee", "patrol", "guard_area" ->
                new SkillMeta("movement", List.of(), List.of(), List.of(), 100, skillName.equals("flee") ? 0.3f : 0.0f);

            case "ride" ->
                new SkillMeta("movement", List.of("saddle"), List.of(), List.of("horse", "pig", "strider"), 40, 0.1f);

            case "use_portal" ->
                new SkillMeta("movement", List.of(), List.of(), List.of(), 60, 0.5f);

            case "build_bridge" ->
                new SkillMeta("build", List.of(), List.of(), List.of(), 200, 0.3f);

            // Mining & Building
            case "mine_block" ->
                new SkillMeta("mining", List.of(), List.of(), List.of(), 200, 0.1f);

            case "place_block" ->
                new SkillMeta("build", List.of(), List.of(), List.of(), 20, 0.0f);

            case "build_structure" ->
                new SkillMeta("build", List.of(), List.of(), List.of(), 600, 0.1f);

            case "dig_area" ->
                new SkillMeta("mining", List.of(), List.of(), List.of(), 400, 0.2f);

            case "light_area" ->
                new SkillMeta("build", List.of("torch"), List.of(), List.of(), 100, 0.0f);

            // Combat
            case "attack" ->
                new SkillMeta("combat", List.of(), List.of(), List.of(), 200, 0.6f);

            case "defend" ->
                new SkillMeta("combat", List.of(), List.of(), List.of(), 200, 0.4f);

            case "equip_best_weapon" ->
                new SkillMeta("combat", List.of(), List.of(), List.of(), 5, 0.0f);

            // Farming
            case "harvest_crops" ->
                new SkillMeta("farming", List.of(), List.of(), List.of(), 100, 0.0f);

            case "till_soil" ->
                new SkillMeta("farming", List.of("hoe"), List.of(), List.of(), 60, 0.0f);

            case "plant_seed" ->
                new SkillMeta("farming", List.of(), List.of(), List.of(), 60, 0.0f);

            case "fish" ->
                new SkillMeta("farming", List.of("fishing_rod"), List.of(), List.of(), 600, 0.0f);

            case "collect_eggs" ->
                new SkillMeta("farming", List.of(), List.of(), List.of("chicken"), 40, 0.0f);

            case "harvest_honey" ->
                new SkillMeta("farming", List.of("glass_bottle"), List.of(), List.of("bee"), 60, 0.1f);

            case "pickup_items" ->
                new SkillMeta("inventory", List.of(), List.of(), List.of(), 40, 0.0f);

            // Animal
            case "feed" ->
                new SkillMeta("animal", List.of(), List.of(), List.of("any"), 40, 0.0f);

            case "breed" ->
                new SkillMeta("animal", List.of(), List.of(), List.of("any"), 60, 0.0f);

            case "shear" ->
                new SkillMeta("animal", List.of("shears"), List.of(), List.of("sheep"), 40, 0.0f);

            case "milk" ->
                new SkillMeta("animal", List.of("bucket"), List.of(), List.of("cow"), 40, 0.0f);

            case "tame" ->
                new SkillMeta("animal", List.of(), List.of(), List.of("any"), 100, 0.0f);

            // Crafting
            case "craft" ->
                new SkillMeta("crafting", List.of(), List.of(), List.of(), 20, 0.0f);

            case "smelt" ->
                new SkillMeta("crafting", List.of(), List.of("furnace"), List.of(), 200, 0.0f);

            case "cook" ->
                new SkillMeta("crafting", List.of(), List.of("furnace"), List.of(), 200, 0.0f);

            case "brew" ->
                new SkillMeta("crafting", List.of(), List.of("brewing_stand"), List.of(), 400, 0.0f);

            case "repair" ->
                new SkillMeta("crafting", List.of(), List.of("anvil"), List.of(), 20, 0.0f);

            case "enchant" ->
                new SkillMeta("crafting", List.of(), List.of("enchanting_table"), List.of(), 20, 0.0f);

            // Inventory
            case "store" ->
                new SkillMeta("inventory", List.of(), List.of(), List.of(), 40, 0.0f);

            case "take" ->
                new SkillMeta("inventory", List.of(), List.of(), List.of(), 40, 0.0f);

            case "sort_inventory" ->
                new SkillMeta("inventory", List.of(), List.of(), List.of(), 10, 0.0f);

            case "give_item", "return_item", "drop_item", "accept_item" ->
                new SkillMeta("inventory", List.of(), List.of(), List.of(), 20, 0.0f);

            // Survival
            case "eat" ->
                new SkillMeta("survival", List.of(), List.of(), List.of(), 40, 0.0f);

            case "sleep" ->
                new SkillMeta("survival", List.of(), List.of("bed"), List.of(), 200, 0.0f);

            // Social
            case "trade" ->
                new SkillMeta("social", List.of(), List.of(), List.of("villager"), 60, 0.0f);

            case "find_villager" ->
                new SkillMeta("social", List.of(), List.of(), List.of(), 200, 0.0f);

            // Info
            case "scan_area" ->
                new SkillMeta("info", List.of(), List.of(), List.of(), 20, 0.0f);

            // Emote
            case "emote" ->
                new SkillMeta("social", List.of(), List.of(), List.of(), 20, 0.0f);

            // Default — unknown skills are always feasible with no requirements
            default ->
                new SkillMeta("other", List.of(), List.of(), List.of(), 100, 0.0f);
        };
    }
}
