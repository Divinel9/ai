package dev.aicompanion.mod.affordance;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.ai.RuntimeBlackboard;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.skill.SkillDescriptor;
import dev.aicompanion.mod.skill.SkillRegistry;
import dev.aicompanion.mod.skill.TaskPlanner;

import dev.aicompanion.mod.memory.runtime.MemoryFacade;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Scores plan steps by feasibility, usefulness, risk, latency, and consistency
 * before execution. Filters out steps the companion cannot actually perform
 * given current inventory, nearby blocks, health, and environment.
 * <p>
 * This is NOT a hardcoded decision engine — it only gates on verifiable
 * physical constraints (has items? station nearby? health ok?).
 * The LLM remains the sole decision-maker for WHAT to do; this scorer
 * only answers CAN we do it right now.
 */
public final class AffordanceScorer {

    // Skills that need a crafting station within reach
    private static final Set<String> STATION_SKILLS = Set.of(
        "craft", "smelt", "cook", "brew", "enchant", "repair"
    );

    // Skills that require specific tool types in inventory
    private static final Map<String, Set<String>> TOOL_REQUIREMENTS = Map.of(
        "mine_block", Set.of("pickaxe", "axe", "shovel"),
        "dig_area", Set.of("shovel", "pickaxe"),
        "till_soil", Set.of("hoe"),
        "shear", Set.of("shears"),
        "fish", Set.of("fishing_rod")
    );

    // Skills considered high-risk when health is low
    private static final Set<String> COMBAT_SKILLS = Set.of(
        "defend", "guard_area", "patrol"
    );

    private static final float FEASIBILITY_THRESHOLD = 0.15f;

    // ── ScoredAction record ─────────────────────────────────────────────────

    public record ScoredAction(
        String skillName,
        JsonObject args,
        float usefulness,
        float feasibility,
        float risk,
        float latency,
        float consistency,
        float totalScore
    ) {}

    // ── Scoring ─────────────────────────────────────────────────────────────

    /**
     * Scores a list of plan steps against the companion's current capabilities
     * and environment.
     */
    public List<ScoredAction> score(
            List<TaskPlanner.SkillSpec> steps,
            SkillRegistry skillRegistry,
            RuntimeBlackboard bb,
            CompanionEntity companion) {

        List<ScoredAction> scored = new ArrayList<>(steps.size());

        Map<String, Integer> inventory = snapshotInventory(companion);
        CompanionPerceptionSnapshot perception = companion.getPerceptionSnapshot();
        float health = perception != null ? perception.companionHealth() : 20f;
        boolean hasHostiles = perception != null && perception.nearbyHostileCount() > 0;
        boolean hasHazards = perception != null && perception.nearbyHazardBlocks() > 2;
        int workstations = perception != null ? perception.nearbyWorkstationBlocks() : 0;
        int containers = perception != null ? perception.nearbyContainerBlocks() : 0;

        String lastFailure = bb != null ? bb.lastFailureCode() : "NONE";
        String lastCompletedSkill = bb != null ? bb.lastCompletedSkill() : "";

        // Get MemoryFacade for learning-informed scoring
        MemoryFacade facade = null;
        try {
            var brain = companion.getBrainV2();
            if (brain != null) facade = brain.memoryFacade();
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[AFFORDANCE] Failed to get MemoryFacade from BrainV2", e);
        }

        for (TaskPlanner.SkillSpec step : steps) {
            float feasibility = scoreFeasibility(step, inventory, perception, workstations, containers, skillRegistry);
            float usefulness = 1.0f; // LLM chose it, trust the choice
            float risk = scoreRisk(step, health, hasHostiles, hasHazards);
            float latency = scoreLatency(step);
            float consistency = scoreConsistency(step, lastFailure, lastCompletedSkill, bb);

            // Learning layer adjustments
            float learningMod = scoreLearning(step, companion, facade);

            // Weighted combination: feasibility dominates, risk penalizes
            float total = feasibility * 0.35f
                        + usefulness * 0.15f
                        + (1.0f - risk) * 0.15f
                        + (1.0f - latency) * 0.05f
                        + consistency * 0.15f
                        + learningMod * 0.15f;

            scored.add(new ScoredAction(
                step.skillName(), step.args(),
                usefulness, feasibility, risk, latency, consistency,
                Math.max(0f, Math.min(1f, total))
            ));
        }

        return scored;
    }

    /**
     * Filters out infeasible steps from a plan. Returns only steps that pass
     * the feasibility threshold. Logs each filtered step with reason.
     */
    public List<TaskPlanner.SkillSpec> filterFeasible(
            List<TaskPlanner.SkillSpec> steps,
            SkillRegistry skillRegistry,
            RuntimeBlackboard bb,
            CompanionEntity companion) {

        if (steps == null || steps.isEmpty()) return List.of();

        List<ScoredAction> scored = score(steps, skillRegistry, bb, companion);
        List<TaskPlanner.SkillSpec> feasible = new ArrayList<>();

        for (int i = 0; i < scored.size(); i++) {
            ScoredAction sa = scored.get(i);
            if (sa.feasibility() >= FEASIBILITY_THRESHOLD) {
                feasible.add(steps.get(i));
            } else {
                AiCompanionMod.LOGGER.info(
                    "[AFFORDANCE] Filtered infeasible step: {} (feasibility={}, risk={}, total={})",
                    sa.skillName(),
                    String.format("%.2f", sa.feasibility()),
                    String.format("%.2f", sa.risk()),
                    String.format("%.2f", sa.totalScore())
                );
            }
        }

        return feasible;
    }

    // ── Individual scoring dimensions ────────────────────────────────────────

    private float scoreFeasibility(
            TaskPlanner.SkillSpec step,
            Map<String, Integer> inventory,
            CompanionPerceptionSnapshot perception,
            int workstations,
            int containers,
            SkillRegistry skillRegistry) {

        String skill = step.skillName();
        float score = 1.0f;

        // Check if skill is registered
        SkillDescriptor desc = skillRegistry.descriptor(skill);
        if (desc == null) {
            return 0f; // unknown skill = infeasible
        }

        // Station skills need a workstation nearby
        if (STATION_SKILLS.contains(skill) && workstations == 0) {
            score *= 0.2f;
            AiCompanionMod.LOGGER.debug("[AFFORDANCE] {} penalized: no workstation nearby", skill);
        }

        // Store/take need a container nearby
        if (("store".equals(skill) || "take".equals(skill)) && containers == 0) {
            score *= 0.2f;
            AiCompanionMod.LOGGER.debug("[AFFORDANCE] {} penalized: no container nearby", skill);
        }

        // Tool requirements check
        Set<String> requiredTools = TOOL_REQUIREMENTS.get(skill);
        if (requiredTools != null && !hasAnyTool(inventory, requiredTools)) {
            score *= 0.3f;
            AiCompanionMod.LOGGER.debug("[AFFORDANCE] {} penalized: missing tool from {}", skill, requiredTools);
        }

        // Give/drop/return need items in inventory
        if (("give_item".equals(skill) || "drop_item".equals(skill) || "return_item".equals(skill))
                && inventory.isEmpty()) {
            score *= 0.1f;
        }

        // Eat/feed needs food
        if ("eat".equals(skill) && !hasAnyFood(inventory)) {
            score *= 0.1f;
        }

        // Breed needs appropriate feed items
        if ("breed".equals(skill) && inventory.isEmpty()) {
            score *= 0.3f;
        }

        // Place_block needs blocks in inventory
        if ("place_block".equals(skill)) {
            String blockArg = getArgString(step.args(), "block");
            if (!blockArg.isEmpty() && !inventory.containsKey(blockArg)) {
                score *= 0.3f;
            }
        }

        return Math.max(0f, Math.min(1f, score));
    }

    private float scoreRisk(TaskPlanner.SkillSpec step, float health, boolean hasHostiles, boolean hasHazards) {
        float risk = 0f;

        // Combat skills at low health
        if (COMBAT_SKILLS.contains(step.skillName()) && health <= 8f) {
            risk += 0.5f;
        }

        // Any skill in dangerous environment
        if (hasHostiles) {
            risk += 0.2f;
        }
        if (hasHazards) {
            risk += 0.15f;
        }

        // Explore/goto when health is critically low
        if (("explore".equals(step.skillName()) || "goto".equals(step.skillName())) && health <= 4f) {
            risk += 0.3f;
        }

        // Use_portal is inherently risky
        if ("use_portal".equals(step.skillName())) {
            risk += 0.2f;
        }

        return Math.max(0f, Math.min(1f, risk));
    }

    private float scoreLatency(TaskPlanner.SkillSpec step) {
        // Rough latency estimates normalized to 0-1 (1 = very slow)
        return switch (step.skillName()) {
            case "emote", "speak", "equip_best_weapon", "sort_inventory" -> 0.05f;
            case "eat", "accept_item", "give_item", "drop_item", "return_item" -> 0.1f;
            case "goto", "flee" -> 0.3f;
            case "mine_block", "place_block", "till_soil" -> 0.3f;
            case "craft", "smelt", "cook" -> 0.4f;
            case "explore", "patrol", "guard_area" -> 0.7f;
            case "build_structure", "build_bridge", "dig_area" -> 0.8f;
            case "brew", "enchant" -> 0.5f;
            case "fish" -> 0.6f;
            default -> 0.4f;
        };
    }

    private float scoreConsistency(
            TaskPlanner.SkillSpec step,
            String lastFailure,
            String lastCompletedSkill,
            RuntimeBlackboard bb) {

        float score = 1.0f;

        // Penalize repeating a skill that just failed
        if (!"NONE".equals(lastFailure) && step.skillName().equals(lastCompletedSkill)) {
            score *= 0.5f;
        }

        // Penalize if the skill is on cooldown
        if (bb != null) {
            long worldTime = 0; // We don't have world time here, so skip cooldown check
            // Cooldown check requires world time which we don't have in this context
            // The SkillExecutorV2 will handle cooldown enforcement at execution time
        }

        return Math.max(0f, Math.min(1f, score));
    }

    // ── Learning-informed scoring ──────────────────────────────────────────

    /**
     * Scores a step based on learning data: failure atlas, skill priors, preference confidence.
     * Returns 0-1 where 1.0 = great historical performance, 0.0 = very poor.
     */
    private float scoreLearning(
            TaskPlanner.SkillSpec step,
            CompanionEntity companion,
            MemoryFacade facade) {

        if (facade == null) return 0.5f; // neutral if no learning data

        float score = 0.5f; // start neutral

        String skill = step.skillName();

        // 1. Failure Atlas: penalize if this skill has failed at the companion's current location
        try {
            net.minecraft.util.math.BlockPos pos = companion.getBlockPos();
            long worldTick = companion.getWorld().getTime();
            // Check failures in the last ~10 minutes (12000 ticks)
            int recentFailures = facade.failureCountNear(skill, pos, 8.0, worldTick - 12000);
            if (recentFailures > 0) {
                // Each failure reduces score; 3+ failures = heavy penalty
                score -= Math.min(0.4f, recentFailures * 0.15f);
                AiCompanionMod.LOGGER.debug("[AFFORDANCE-LEARN] {} penalized by failure atlas: {} failures nearby",
                    skill, recentFailures);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[AFFORDANCE-LEARN] Failed to query failure atlas for {}", skill, e);
        }

        // 2. Skill Prior: adjust based on historical success rate
        float prior = facade.skillPrior(skill);
        // prior ranges from 0 to 1 (0.5 = no data)
        // Shift score toward prior: high-success skills get a boost, low-success get penalized
        score += (prior - 0.5f) * 0.3f;

        // 3. Preference Confidence: penalize if player often corrects this skill
        float prefConf = facade.preferenceConfidence(skill);
        if (prefConf < 0.3f) {
            score -= 0.15f;
            AiCompanionMod.LOGGER.debug("[AFFORDANCE-LEARN] {} penalized by low preference confidence: {}",
                skill, String.format("%.2f", prefConf));
        } else if (prefConf > 0.7f) {
            score += 0.05f;
        }

        // 4. Route confidence for movement skills
        if ("goto".equals(skill) || "explore".equals(skill) || "patrol".equals(skill)) {
            try {
                JsonObject args = step.args();
                if (args != null && args.has("x") && args.has("y") && args.has("z")) {
                    net.minecraft.util.math.BlockPos target = new net.minecraft.util.math.BlockPos(
                        args.get("x").getAsInt(), args.get("y").getAsInt(), args.get("z").getAsInt());
                    float routeConf = facade.routeConfidence(companion.getBlockPos(), target);
                    if (routeConf < 0.5f) {
                        score -= (0.5f - routeConf) * 0.3f;
                        AiCompanionMod.LOGGER.debug("[AFFORDANCE-LEARN] {} penalized by route confidence: {}",
                            skill, String.format("%.2f", routeConf));
                    }
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[AFFORDANCE-LEARN] Failed to compute route confidence for {}", skill, e);
            }
        }

        return Math.max(0f, Math.min(1f, score));
    }

    // ── Utility methods ─────────────────────────────────────────────────────

    private Map<String, Integer> snapshotInventory(CompanionEntity companion) {
        try {
            InventoryController inv = companion.getInventoryController();
            if (inv != null) {
                return inv.snapshotStoredItemCounts();
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[AFFORDANCE] Failed to snapshot inventory", e);
        }
        return Map.of();
    }

    private boolean hasAnyTool(Map<String, Integer> inventory, Set<String> toolTypes) {
        for (String itemName : inventory.keySet()) {
            String lower = itemName.toLowerCase(java.util.Locale.ROOT);
            for (String toolType : toolTypes) {
                if (lower.contains(toolType)) {
                    return true;
                }
            }
        }
        return false;
    }

    // TODO: Replace hardcoded food name fragment matching with Item.getFoodComponent() != null check.
    private boolean hasAnyFood(Map<String, Integer> inventory) {
        // Common food item name fragments
        for (String itemName : inventory.keySet()) {
            String lower = itemName.toLowerCase(java.util.Locale.ROOT);
            if (lower.contains("beef") || lower.contains("pork") || lower.contains("chicken")
                || lower.contains("mutton") || lower.contains("rabbit") || lower.contains("cod")
                || lower.contains("salmon") || lower.contains("bread") || lower.contains("apple")
                || lower.contains("carrot") || lower.contains("potato") || lower.contains("stew")
                || lower.contains("melon") || lower.contains("berry") || lower.contains("cookie")
                || lower.contains("pie") || lower.contains("cake") || lower.contains("beetroot")) {
                return true;
            }
        }
        return false;
    }

    private String getArgString(JsonObject args, String key) {
        if (args != null && args.has(key) && args.get(key).isJsonPrimitive()) {
            return args.get(key).getAsString();
        }
        return "";
    }
}
