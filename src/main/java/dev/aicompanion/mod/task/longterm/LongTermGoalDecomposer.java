package dev.aicompanion.mod.task.longterm;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class LongTermGoalDecomposer {
    public static final int MAX_DECOMPOSITION_DEPTH = 5;
    public static final int DECOMPOSE_MAX_STEPS = 20;
    private static final int DIAMOND_ARMOR_COST = 24;
    private static final int DIAMOND_SWORD_COST = 2;
    private static final int DIAMOND_PICKAXE_COST = 3;
    private static final int BUILD_PHASE_COUNT = 7;
    private static final int BLOCKS_PER_PHASE_ESTIMATE = 64;
    private static final int OBSIDIAN_FOR_PORTAL = 10;
    private static final int FLINT_STEEL_IRON = 1;
    private static final int FLINT_STEEL_FLINT = 1;
    private static final int TRADE_CROP_THRESHOLD = 64;
    private static final int VILLAGE_VISIT_INTERVAL_DAYS = 3;
    private static final int NEW_FIELD_SIZE = 9;
    private static final int FENCE_PER_FIELD = 40;
    private static final int WATER_SOURCES_PER_FIELD = 5;
    private static final int MAX_DEPENDENCY_DEPTH = 5;
    private static final int MAX_DYNAMIC_SUBGOALS = 5;

    public List<CompanionTask> decompose(LongTermGoalManager.LongTermGoal goal, int maxSteps) {
        if (goal == null) {
            return List.of();
        }
        int safeSteps = Math.max(1, Math.min(DECOMPOSE_MAX_STEPS, maxSteps));
        List<CompanionTask> tasks = new ArrayList<>();
        expand(goal, tasks, 0);
        return List.copyOf(tasks.subList(0, Math.min(safeSteps, tasks.size())));
    }

    private void expand(LongTermGoalManager.LongTermGoal goal, List<CompanionTask> tasks, int depth) {
        if (goal == null || tasks.size() >= DECOMPOSE_MAX_STEPS || depth >= MAX_DECOMPOSITION_DEPTH) {
            return;
        }
        String normalizedType = normalize(goal.goalType());
        String normalizedTarget = normalize(goal.target());
        if (isDiamondEquipmentGoal(normalizedType, normalizedTarget)) {
            addDiamondSet(tasks, depth);
            return;
        }
        if (normalizedTarget.contains("house") || normalizedType.contains("house") || normalizedType.contains("village")) {
            addHouseBuild(tasks, depth, normalizedTarget.contains("village"));
            return;
        }
        if (normalizedTarget.contains("nether_portal") || normalizedType.contains("nether")) {
            addNetherPrep(tasks, depth);
            return;
        }
        if (normalizedTarget.contains("emerald") || normalizedType.contains("savings")) {
            addEmeraldSavings(tasks, depth);
            return;
        }
        if (normalizedTarget.contains("farm_growth") || normalizedType.contains("farm")) {
            addFarmExpansion(tasks, depth);
            return;
        }
        if (normalizedTarget.contains("ender_portal") || normalizedType.contains("ender")) {
            addEnderPrep(tasks, depth);
            return;
        }
        if (normalizedTarget.contains("beacon")) {
            addBeacon(tasks, depth);
            return;
        }
        if (normalizedTarget.contains("automation") || normalizedType.contains("self")) {
            addSelfSufficient(tasks, depth);
            return;
        }
        addTask(tasks, "COMPLETE_GOAL", normalizedTarget, Math.max(1, goal.targetCount()), depth, "complete", List.of());
    }

    public List<LongTermGoalManager.GoalStep> dependencyGraph(LongTermGoalManager.LongTermGoal goal) {
        if (goal == null) {
            return List.of();
        }
        List<CompanionTask> tasks = decompose(goal, DECOMPOSE_MAX_STEPS);
        List<LongTermGoalManager.GoalStep> steps = new ArrayList<>();
        for (int i = 0; i < tasks.size(); i++) {
            CompanionTask task = tasks.get(i);
            List<String> dependencies = i == 0 ? List.of() : List.of("step_" + Math.max(0, i - 1));
            steps.add(new LongTermGoalManager.GoalStep("step_" + i, task.actionId(), task.goal(), extractCount(task), dependencies, false));
        }
        return List.copyOf(steps.subList(0, Math.min(steps.size(), MAX_DEPENDENCY_DEPTH + steps.size())));
    }

    public List<LongTermGoalManager.GoalStep> addDynamicSubGoals(LongTermGoalManager.LongTermGoal goal, List<LongTermGoalManager.GoalStep> existing, String context) {
        List<LongTermGoalManager.GoalStep> updated = new ArrayList<>(existing == null ? List.of() : existing);
        if (updated.size() >= MAX_DYNAMIC_SUBGOALS || context == null || context.isBlank()) {
            return List.copyOf(updated);
        }
        String normalized = normalize(context);
        if (normalized.contains("lava")) {
            updated.add(new LongTermGoalManager.GoalStep("dynamic_lava_bypass", "DIG_TERRAIN", "lava_bypass", 1, List.of(), false));
        } else if (normalized.contains("hostile")) {
            updated.add(new LongTermGoalManager.GoalStep("dynamic_secure_path", "COMBAT_SUPPORT", "secure_path", 1, List.of(), false));
        } else if (normalized.contains("inventory")) {
            updated.add(new LongTermGoalManager.GoalStep("dynamic_inventory_dump", "STORE_ITEMS_IN_CONTAINER", "inventory_relief", 1, List.of(), false));
        }
        return List.copyOf(updated.subList(0, Math.min(MAX_DYNAMIC_SUBGOALS, updated.size())));
    }

    private void addDiamondSet(List<CompanionTask> tasks, int depth) {
        addTask(tasks, "GATHER_RESOURCE", "gather_iron_for_pickaxe", 3, depth, "prereq", List.of());
        addTask(tasks, "CRAFT_ITEM", "craft_iron_pickaxe", 1, depth, "prereq", List.of("gather_iron_for_pickaxe"));
        addTask(tasks, "GATHER_RESOURCE", "gather_diamond_ore", DIAMOND_ARMOR_COST + DIAMOND_SWORD_COST + DIAMOND_PICKAXE_COST, depth, "mine", List.of("craft_iron_pickaxe"));
        addTask(tasks, "CRAFT_ITEM", "craft_diamond_armor", 4, depth, "craft", List.of("gather_diamond_ore"));
        addTask(tasks, "CRAFT_ITEM", "craft_diamond_sword", 1, depth, "craft", List.of("gather_diamond_ore"));
        addTask(tasks, "CRAFT_ITEM", "craft_diamond_pickaxe", 1, depth, "craft", List.of("gather_diamond_ore"));
    }

    private void addHouseBuild(List<CompanionTask> tasks, int depth, boolean villageBuild) {
        String plotKey = villageBuild ? "select_village_plot" : "select_house_plot";
        addTask(tasks, "EXPLORE_AREA", plotKey, 1, depth, "locate", List.of());
        addTask(tasks, "BUILD_STRUCTURE", "house_foundation", BLOCKS_PER_PHASE_ESTIMATE, depth, "foundation", List.of(plotKey));
        addTask(tasks, "BUILD_STRUCTURE", "house_walls", BLOCKS_PER_PHASE_ESTIMATE, depth, "wall", List.of("house_foundation"));
        addTask(tasks, "BUILD_STRUCTURE", "house_roof", BLOCKS_PER_PHASE_ESTIMATE, depth, "roof", List.of("house_walls"));
        addTask(tasks, "BUILD_STRUCTURE", "house_openings", 8, depth, "door_window", List.of("house_roof"));
        addTask(tasks, "BUILD_STRUCTURE", "house_lighting", 8, depth, "light", List.of("house_openings"));
        addTask(tasks, "CRAFT_ITEM", "house_furniture", BUILD_PHASE_COUNT, depth, "furnish", List.of("house_lighting"));
    }

    private void addNetherPrep(List<CompanionTask> tasks, int depth) {
        addTask(tasks, "CRAFT_ITEM", "craft_diamond_pickaxe", 1, depth, "gear", List.of());
        addTask(tasks, "GATHER_RESOURCE", "gather_obsidian", OBSIDIAN_FOR_PORTAL, depth, "mine", List.of("craft_diamond_pickaxe"));
        addTask(tasks, "BUILD_STRUCTURE", "build_nether_portal_frame", 1, depth, "build", List.of("gather_obsidian"));
        addTask(tasks, "CRAFT_ITEM", "craft_flint_and_steel", FLINT_STEEL_IRON + FLINT_STEEL_FLINT, depth, "craft", List.of("build_nether_portal_frame"));
        addTask(tasks, "GATHER_RESOURCE", "stockpile_food", 32, depth, "food", List.of("craft_flint_and_steel"));
        addTask(tasks, "REPAIR_SCAN", "verify_nether_armor", 1, depth, "verify", List.of("stockpile_food"));
    }

    private void addEmeraldSavings(List<CompanionTask> tasks, int depth) {
        addTask(tasks, "FARMING_ASSIST", "grow_trade_crops", TRADE_CROP_THRESHOLD, depth, "farm", List.of());
        addTask(tasks, "FARMING_ASSIST", "harvest_trade_crops", TRADE_CROP_THRESHOLD, depth, "harvest", List.of("grow_trade_crops"));
        addTask(tasks, "EXPLORE_AREA", "visit_village_every_" + VILLAGE_VISIT_INTERVAL_DAYS + "_days", 1, depth, "travel", List.of("harvest_trade_crops"));
        addTask(tasks, "TRADE_ASSIST", "execute_best_crop_trade", 1, depth, "trade", List.of("visit_village_every_3_days"));
        addTask(tasks, "STORE_ITEMS_IN_CONTAINER", "store_emerald_safely", 1, depth, "store", List.of("execute_best_crop_trade"));
    }

    private void addFarmExpansion(List<CompanionTask> tasks, int depth) {
        addTask(tasks, "EXPLORE_AREA", "select_new_field_area", NEW_FIELD_SIZE, depth, "locate", List.of());
        addTask(tasks, "DIG_TERRAIN", "prepare_farmland", NEW_FIELD_SIZE * NEW_FIELD_SIZE, depth, "till", List.of("select_new_field_area"));
        addTask(tasks, "UTILITY_ASSIST", "add_irrigation", WATER_SOURCES_PER_FIELD, depth, "water", List.of("prepare_farmland"));
        addTask(tasks, "GATHER_RESOURCE", "collect_seeds", NEW_FIELD_SIZE * NEW_FIELD_SIZE, depth, "gather", List.of("add_irrigation"));
        addTask(tasks, "FARMING_ASSIST", "plant_new_field", NEW_FIELD_SIZE * NEW_FIELD_SIZE, depth, "plant", List.of("collect_seeds"));
        addTask(tasks, "BUILD_STRUCTURE", "build_field_fence", FENCE_PER_FIELD, depth, "fence", List.of("plant_new_field"));
        addTask(tasks, "BUILD_STRUCTURE", "add_animal_pen", FENCE_PER_FIELD, depth, "pen", List.of("build_field_fence"));
    }

    private void addEnderPrep(List<CompanionTask> tasks, int depth) {
        addTask(tasks, "GATHER_RESOURCE", "collect_blaze_rods", 7, depth, "combat", List.of());
        addTask(tasks, "GATHER_RESOURCE", "collect_ender_pearls", 12, depth, "combat", List.of("collect_blaze_rods"));
        addTask(tasks, "CRAFT_ITEM", "craft_ender_eyes", 12, depth, "craft", List.of("collect_ender_pearls"));
        addTask(tasks, "EXPLORE_AREA", "locate_stronghold", 1, depth, "explore", List.of("craft_ender_eyes"));
        addTask(tasks, "UTILITY_ASSIST", "activate_end_portal", 1, depth, "activate", List.of("locate_stronghold"));
    }

    private void addBeacon(List<CompanionTask> tasks, int depth) {
        addTask(tasks, "COMBAT_SUPPORT", "defeat_wither", 1, depth, "combat", List.of());
        addTask(tasks, "GATHER_RESOURCE", "collect_nether_star", 1, depth, "loot", List.of("defeat_wither"));
        addTask(tasks, "CRAFT_ITEM", "craft_beacon", 1, depth, "craft", List.of("collect_nether_star"));
        addTask(tasks, "BUILD_STRUCTURE", "build_beacon_pyramid", 1, depth, "build", List.of("craft_beacon"));
    }

    private void addSelfSufficient(List<CompanionTask> tasks, int depth) {
        addTask(tasks, "FARMING_ASSIST", "build_food_loop", 1, depth, "farm", List.of());
        addTask(tasks, "CRAFT_ITEM", "prepare_weapon_supply", 2, depth, "craft", List.of("build_food_loop"));
        addTask(tasks, "UTILITY_ASSIST", "build_brewing_setup", 1, depth, "brew", List.of("prepare_weapon_supply"));
    }

    private void addTask(List<CompanionTask> tasks, String actionId, String goal, int count, int depth, String phase, List<String> dependencies) {
        JsonObject params = new JsonObject();
        params.addProperty("count", Math.max(1, count));
        params.addProperty("depth", Math.max(0, depth));
        params.addProperty("phase", phase == null ? "generic" : phase);
        if (dependencies != null && !dependencies.isEmpty()) {
            params.addProperty("depends_on", String.join(",", dependencies));
        }
        tasks.add(new CompanionTask(actionId, goal, "longterm_goal", params, 0L, ""));
    }

    private static int extractCount(CompanionTask task) {
        try {
            return task.params().has("count") ? Math.max(1, task.params().get("count").getAsInt()) : 1;
        } catch (RuntimeException ignored) {
            return 1;
        }
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    private static boolean isDiamondEquipmentGoal(String normalizedType, String normalizedTarget) {
        boolean diamondTarget = normalizedTarget.contains("diamond");
        boolean gearType = normalizedType.contains("equipment")
            || normalizedType.contains("gear")
            || normalizedType.contains("armor")
            || normalizedType.contains("weapon");
        return normalizedTarget.contains("diamond_set") || diamondTarget && gearType;
    }
}
