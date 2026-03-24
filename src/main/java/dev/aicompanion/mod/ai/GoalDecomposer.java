package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Decompose high-level goals into sub-tasks.
 * Example: "build house" flattens to foundation, walls, roof, door, interior.
 */
public final class GoalDecomposer {

    private static final Map<String, List<String>> DECOMPOSITION_MAP = new LinkedHashMap<>();

    static {
        DECOMPOSITION_MAP.put("build_house", List.of(
            "clear_area", "lay_foundation", "build_walls", "build_roof",
            "place_door", "place_windows", "furnish_interior", "light_interior"
        ));
        DECOMPOSITION_MAP.put("build_farm", List.of(
            "clear_area", "till_soil", "irrigate", "plant_seeds", "build_fence"
        ));
        DECOMPOSITION_MAP.put("build_mine", List.of(
            "dig_entrance", "place_supports", "place_torches", "dig_branches", "place_ladder"
        ));
        DECOMPOSITION_MAP.put("prepare_nether", List.of(
            "gather_obsidian", "build_portal_frame", "light_portal", "gather_supplies", "equip_armor"
        ));
        DECOMPOSITION_MAP.put("prepare_combat", List.of(
            "craft_weapons", "craft_armor", "craft_shield", "gather_food", "brew_potions"
        ));
        DECOMPOSITION_MAP.put("setup_village", List.of(
            "build_house", "build_farm", "build_fence", "place_beds", "place_workstations"
        ));
        DECOMPOSITION_MAP.put("organize_storage", List.of(
            "craft_chests", "place_chests", "sort_items", "label_chests"
        ));
        DECOMPOSITION_MAP.put("explore_area", List.of(
            "gather_supplies", "craft_torches", "mark_path", "scout_ahead", "map_area"
        ));
    }

    public List<SubTask> decompose(String goal) {
        try {
            String normalized = goal.toLowerCase().replace(" ", "_").trim();

            List<String> steps = DECOMPOSITION_MAP.get(normalized);
            if (steps == null) {
                return List.of(new SubTask(goal, 0, SubTaskStatus.PENDING));
            }

            List<SubTask> result = new ArrayList<>();
            for (int i = 0; i < steps.size(); i++) {
                result.add(new SubTask(steps.get(i), i, SubTaskStatus.PENDING));
            }
            return Collections.unmodifiableList(result);
        } catch (Exception e) {
            return List.of(new SubTask(goal, 0, SubTaskStatus.PENDING));
        }
    }

    public String evaluate(CompanionEntity companion, String goal) {
        try {
            List<SubTask> subtasks = decompose(goal);
            if (subtasks.isEmpty()) {
                return "decompose:empty";
            }

            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "decompose:" + goal + ":steps=" + subtasks.size());
            return "decompose:ok:" + subtasks.size();
        } catch (Exception e) {
            return "decompose:error";
        }
    }

    public boolean isDecomposable(String goal) {
        String normalized = goal.toLowerCase().replace(" ", "_").trim();
        return DECOMPOSITION_MAP.containsKey(normalized);
    }

    public List<String> getAvailableGoals() {
        return List.copyOf(DECOMPOSITION_MAP.keySet());
    }

    public void registerGoal(String goal, List<String> steps) {
        DECOMPOSITION_MAP.put(goal.toLowerCase().replace(" ", "_"), List.copyOf(steps));
    }

    public enum SubTaskStatus {
        PENDING,
        IN_PROGRESS,
        COMPLETED,
        FAILED,
        SKIPPED
    }

    public record SubTask(String name, int order, SubTaskStatus status) {}
}
