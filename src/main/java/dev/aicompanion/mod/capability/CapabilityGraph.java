package dev.aicompanion.mod.capability;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.data.RecipeGraphBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Queryable graph of what the companion CAN do right now,
 * given its inventory, nearby blocks/entities, and registered skills.
 * <p>
 * Immutable snapshot — create a new one when state changes.
 */
public final class CapabilityGraph {

    private final List<SkillCapability> allCapabilities;
    private final Set<String> inventoryItemIds;
    private final Set<String> nearbyBlockIds;
    private final Set<String> nearbyEntityIds;
    private final RecipeGraphBuilder recipes;
    private final ItemAffordanceIndex itemIndex;
    private final EntityInteractionIndex entityIndex;

    CapabilityGraph(
            List<SkillCapability> allCapabilities,
            Set<String> inventoryItemIds,
            Set<String> nearbyBlockIds,
            Set<String> nearbyEntityIds,
            RecipeGraphBuilder recipes,
            ItemAffordanceIndex itemIndex,
            EntityInteractionIndex entityIndex) {
        this.allCapabilities = List.copyOf(allCapabilities);
        this.inventoryItemIds = Set.copyOf(inventoryItemIds);
        this.nearbyBlockIds = Set.copyOf(nearbyBlockIds);
        this.nearbyEntityIds = Set.copyOf(nearbyEntityIds);
        this.recipes = recipes;
        this.itemIndex = itemIndex;
        this.entityIndex = entityIndex;
    }

    /**
     * What items can be crafted right now with current materials?
     * maxSteps: 1 = direct craft only, 2 = one intermediate craft allowed, etc.
     */
    public List<String> craftableItems(int maxSteps) {
        if (recipes == null || !recipes.isReady()) return List.of();

        Set<String> available = new HashSet<>(inventoryItemIds);
        List<String> result = new ArrayList<>();

        for (int step = 0; step < maxSteps; step++) {
            List<RecipeGraphBuilder.RecipeNode> craftable = recipes.craftableWith(available);
            boolean expanded = false;
            for (RecipeGraphBuilder.RecipeNode node : craftable) {
                if (!result.contains(node.outputId())) {
                    result.add(node.outputId());
                    // For multi-step: add output to available for next round
                    if (!available.contains(node.outputId())) {
                        available.add(node.outputId());
                        expanded = true;
                    }
                }
            }
            if (!expanded) break; // no new items possible
        }
        return result;
    }

    /**
     * Which skills are feasible right now?
     */
    public List<SkillCapability> feasibleSkills() {
        List<SkillCapability> feasible = new ArrayList<>();
        for (SkillCapability cap : allCapabilities) {
            if (cap.feasibleNow()) {
                feasible.add(cap);
            }
        }
        return feasible;
    }

    /**
     * Which skills are NOT feasible and why?
     */
    public List<SkillCapability> infeasibleSkills() {
        List<SkillCapability> infeasible = new ArrayList<>();
        for (SkillCapability cap : allCapabilities) {
            if (!cap.feasibleNow()) {
                infeasible.add(cap);
            }
        }
        return infeasible;
    }

    /**
     * Check feasibility of a specific skill + args.
     */
    public FeasibilityResult checkFeasibility(String skillName, JsonObject args) {
        for (SkillCapability cap : allCapabilities) {
            if (cap.skillName().equals(skillName)) {
                if (cap.feasibleNow()) {
                    return FeasibilityResult.OK;
                }

                // Check specifics
                List<String> missing = new ArrayList<>();
                for (String req : cap.requiredItems()) {
                    if (!inventoryItemIds.contains(req)) {
                        missing.add(req);
                    }
                }
                if (!missing.isEmpty()) {
                    return FeasibilityResult.missingItems(missing);
                }

                for (String station : cap.requiredStations()) {
                    if (!nearbyBlockIds.contains(station)) {
                        return FeasibilityResult.missingStation(station);
                    }
                }

                return cap.infeasibilityReason() != null
                    ? FeasibilityResult.fail(cap.infeasibilityReason())
                    : FeasibilityResult.OK;
            }
        }
        return FeasibilityResult.fail("unknown skill: " + skillName);
    }

    /**
     * What's the cheapest way to get this item?
     * Returns a ResourcePlan with steps from raw materials to target.
     */
    public Optional<ResourcePlan> planToObtain(String itemId) {
        if (recipes == null || !recipes.isReady()) return Optional.empty();
        if (itemId == null || itemId.isBlank()) return Optional.empty();

        // Already have it?
        if (inventoryItemIds.contains(normalize(itemId))) {
            return Optional.of(new ResourcePlan(itemId, 0, List.of()));
        }

        // Check recipe chain
        List<RecipeGraphBuilder.RecipeNode> chain = recipes.dependencyChain(itemId);
        if (chain.isEmpty()) return Optional.empty();

        List<ResourcePlan.ResourceStep> steps = new ArrayList<>();
        for (RecipeGraphBuilder.RecipeNode node : chain) {
            List<String> inputs = new ArrayList<>();
            for (RecipeGraphBuilder.RecipeIngredient ing : node.ingredients()) {
                inputs.add(ing.itemId() + "x" + ing.count());
            }
            steps.add(new ResourcePlan.ResourceStep(
                node.needsCraftingTable() ? "craft(table)" : "craft",
                node.outputId(),
                node.outputCount(),
                inputs
            ));
        }

        return Optional.of(new ResourcePlan(itemId, steps.size(), steps));
    }

    /**
     * Serialize for LLM prompt — compact summary of what's possible.
     */
    public String toPromptSummary() {
        StringBuilder sb = new StringBuilder();

        // Feasible skills
        List<SkillCapability> feasible = feasibleSkills();
        List<SkillCapability> infeasible = infeasibleSkills();

        sb.append("=== CAPABILITIES ===\n");
        sb.append("Feasible skills (").append(feasible.size()).append("): ");
        for (int i = 0; i < feasible.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(feasible.get(i).skillName());
        }
        sb.append("\n");

        if (!infeasible.isEmpty()) {
            sb.append("Unavailable (").append(infeasible.size()).append("): ");
            int shown = 0;
            for (SkillCapability cap : infeasible) {
                if (shown > 0) sb.append("; ");
                sb.append(cap.skillName()).append("(").append(cap.infeasibilityReason()).append(")");
                shown++;
                if (shown >= 8) {
                    sb.append("...");
                    break;
                }
            }
            sb.append("\n");
        }

        // Tool summary
        if (itemIndex != null) {
            String toolSummary = itemIndex.summarizeForPrompt(inventoryItemIds);
            if (!toolSummary.isBlank()) {
                sb.append(toolSummary).append("\n");
            }
        }

        // Craftable items (1-step)
        List<String> craftable = craftableItems(1);
        if (!craftable.isEmpty()) {
            sb.append("Craftable now (").append(craftable.size()).append("): ");
            int shown = 0;
            for (String item : craftable) {
                if (shown > 0) sb.append(", ");
                sb.append(item);
                shown++;
                if (shown >= 10) {
                    sb.append("... +").append(craftable.size() - 10);
                    break;
                }
            }
            sb.append("\n");
        }

        // Entity interactions possible
        if (entityIndex != null && !nearbyEntityIds.isEmpty()) {
            sb.append("Nearby entity interactions: ");
            sb.append(entityIndex.summarizeForPrompt(inventoryItemIds));
            sb.append("\n");
        }

        return sb.toString();
    }

    /**
     * Get all capabilities (both feasible and infeasible).
     */
    public List<SkillCapability> allCapabilities() {
        return allCapabilities;
    }

    /**
     * What items does the companion currently have?
     */
    public Set<String> inventoryItems() {
        return inventoryItemIds;
    }

    private static String normalize(String id) {
        if (id == null) return "";
        String n = id.toLowerCase(java.util.Locale.ROOT).trim();
        if (n.startsWith("minecraft:")) n = n.substring("minecraft:".length());
        return n;
    }
}
