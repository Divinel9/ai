package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.task.skill.SkillLibrary;
import dev.aicompanion.mod.task.skill.SkillRecord;
import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class UtilitySkillSet {
    public static final double LOW_DURABILITY_THRESHOLD = 0.2D;
    public static final int FISHING_TIMEOUT_TICKS = 600;
    public static final int TORCH_SPACING = 7;
    public static final int REQUIRED_BOOKSHELVES = 15;
    public static final int PORTAL_OBSIDIAN_REQUIRED = 10;

    private final GatherSkillSetSupport support = new GatherSkillSetSupport();

    public List<SkillRecord> allSkills() {
        List<SkillRecord> skills = new ArrayList<>();
        skills.add(createChestOrganizationSkill());
        skills.add(createFurnaceManagementSkill());
        skills.add(createEnchantingSkill());
        skills.add(createSleepSkill());
        skills.add(createFoodCookingSkill());
        skills.add(createToolRepairSkill());
        skills.add(createBrewingSkill());
        skills.add(createFishingSkill());
        skills.add(createWaterBucketSkill());
        skills.add(createRedstoneBasicSkill());
        skills.add(createTorchManagementSkill());
        skills.add(createAnvilSkill());
        skills.add(createMapCraftingSkill());
        skills.add(createBookshelfPlacementSkill());
        skills.add(createNetherPortalSkill());
        return List.copyOf(skills);
    }

    public void registerAll(SkillLibrary library) {
        this.support.registerAll(library, allSkills());
    }

    public SkillRecord createChestOrganizationSkill() {
        return utilitySkill("chest_organization", "organize_inventory", "chest", List.of(), "set:workflow=classify_label_store");
    }

    public SkillRecord createFurnaceManagementSkill() {
        return utilitySkill("furnace_management", "smelt_items", "furnace", List.of(), "set:workflow=cycle_fuel_input_output");
    }

    public SkillRecord createEnchantingSkill() {
        return utilitySkill("enchanting_strategy", "enchant_item", "enchanting", List.of(), "require:item=lapis_lazuli", "set:workflow=table_level_cost_scan");
    }

    public SkillRecord createSleepSkill() {
        return utilitySkill("sleep_cycle", "use_bed", "bed", List.of(), "set:workflow=night_safe_rest");
    }

    public SkillRecord createFoodCookingSkill() {
        return utilitySkill("food_cooking", "cook_campfire", "food", List.of("furnace_management"), "set:workflow=raw_food_sort_and_cook");
    }

    public SkillRecord createToolRepairSkill() {
        return utilitySkill("tool_repair", "repair_gear", "repair", List.of(), "set:durability_threshold=" + LOW_DURABILITY_THRESHOLD, "set:workflow=repair_or_merge");
    }

    public SkillRecord createBrewingSkill() {
        return utilitySkill("brewing_cycle", "brew_potion", "potion", List.of(), "set:workflow=water_nether_wart_modifier");
    }

    public SkillRecord createFishingSkill() {
        return utilitySkill("fishing_cycle", "fish", "water", List.of(), "set:fishing_timeout=" + FISHING_TIMEOUT_TICKS, "set:workflow=cast_wait_reel_collect");
    }

    public SkillRecord createWaterBucketSkill() {
        return utilitySkill("water_bucket_use", "place_water", "water", List.of(), "require:item=water_bucket", "set:workflow=place_or_collect_water");
    }

    public SkillRecord createRedstoneBasicSkill() {
        return utilitySkill("redstone_basic", "operate_lever", "redstone", List.of(), "set:workflow=lever_button_toggle");
    }

    public SkillRecord createTorchManagementSkill() {
        return utilitySkill("torch_management", "place_torch", "torch", List.of(), "set:spacing=" + TORCH_SPACING, "set:workflow=dark_area_spacing");
    }

    public SkillRecord createAnvilSkill() {
        return utilitySkill("anvil_operations", "repair_gear", "anvil", List.of("tool_repair"), "set:workflow=rename_merge_enchant");
    }

    public SkillRecord createMapCraftingSkill() {
        return utilitySkill("map_crafting", "arrange_item_frame", "map", List.of("chest_organization"), "set:workflow=map_craft_expand_display");
    }

    public SkillRecord createBookshelfPlacementSkill() {
        return utilitySkill("bookshelf_placement", "enchant_item", "bookshelf", List.of("enchanting_strategy"), "set:required_bookshelves=" + REQUIRED_BOOKSHELVES, "set:workflow=level_thirty_ring");
    }

    public SkillRecord createNetherPortalSkill() {
        return this.support.skill(
            "nether_portal_build",
            "assemble and ignite a minimum obsidian portal frame",
            SkillRegistry.SkillCategory.UTILITY,
            Set.of("utility", "portal", "nether"),
            List.of(),
            "status:skill.execute:utility:portal:start",
            "require:item=obsidian@" + PORTAL_OBSIDIAN_REQUIRED,
            "set:directive=UTILITY_ASSIST",
            "set:requested_utility_action=secure_shelter",
            "set:requested_utility_target=portal_site",
            "set:obsidian_required=" + PORTAL_OBSIDIAN_REQUIRED,
            "set:workflow=frame_build_and_ignite",
            "return:skill.execute:utility:portal:done"
        );
    }

    private SkillRecord utilitySkill(String name, String action, String target, List<String> dependencies, String... extraLines) {
        List<String> lines = new ArrayList<>();
        lines.add("status:skill.execute:utility:" + action + ":start");
        lines.add("set:directive=UTILITY_ASSIST");
        lines.add("set:requested_utility_action=" + action);
        lines.add("set:requested_utility_target=" + target);
        lines.add("expect:move>=1");
        for (String extraLine : extraLines) {
            if (extraLine != null && !extraLine.isBlank()) {
                lines.add(extraLine);
            }
        }
        lines.add("return:skill.execute:utility:" + action + ":done");
        return this.support.skill(name, "utility skill for " + action, SkillRegistry.SkillCategory.UTILITY, new java.util.LinkedHashSet<>(java.util.List.of("utility", action, target)), dependencies, lines.toArray(String[]::new));
    }
}
