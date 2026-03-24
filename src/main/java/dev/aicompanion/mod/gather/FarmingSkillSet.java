package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.task.skill.SkillLibrary;
import dev.aicompanion.mod.task.skill.SkillRecord;
import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class FarmingSkillSet {
    public static final int SUGAR_CANE_MAX_HEIGHT = 3;
    public static final int FARM_SIZE = 9;
    public static final int WATER_HYDRATION_RANGE = 4;
    public static final int MAX_FARM_LAYERS = 5;

    private final GatherSkillSetSupport support = new GatherSkillSetSupport();

    public List<SkillRecord> allSkills() {
        List<SkillRecord> skills = new ArrayList<>();
        skills.add(createWheatFarmingSkill());
        skills.add(createPotatoFarmingSkill());
        skills.add(createCarrotFarmingSkill());
        skills.add(createBeetrootFarmingSkill());
        skills.add(createSugarCaneFarmingSkill());
        skills.add(createPumpkinFarmingSkill());
        skills.add(createMelonFarmingSkill());
        skills.add(createNetherWartFarmingSkill());
        skills.add(createCocoaFarmingSkill());
        skills.add(createAutoFarmLayoutSkill());
        skills.add(createCropGrowthPredictionSkill());
        skills.add(createBoneMealSkill());
        skills.add(createFarmExpansionSkill());
        skills.add(createCropRotationSkill());
        skills.add(createHarvestAndReplantSkill());
        skills.add(createIrrigationSkill());
        skills.add(createMultiLayerFarmSkill());
        return List.copyOf(skills);
    }

    public void registerAll(SkillLibrary library) {
        this.support.registerAll(library, allSkills());
    }

    public SkillRecord createWheatFarmingSkill() {
        return cropSkill("wheat_farm_cycle", "wheat", "harvest_replant_store", "wheat_seeds", "farmland", List.of());
    }

    public SkillRecord createPotatoFarmingSkill() {
        return cropSkill("potato_farm_cycle", "potato", "harvest_store_sort", "potato", "farmland", List.of("wheat_farm_cycle"));
    }

    public SkillRecord createCarrotFarmingSkill() {
        return cropSkill("carrot_farm_cycle", "carrot", "harvest_feed_trade", "carrot", "farmland", List.of("wheat_farm_cycle"));
    }

    public SkillRecord createBeetrootFarmingSkill() {
        return cropSkill("beetroot_farm_cycle", "beetroot", "harvest_seed_soup", "beetroot_seeds", "farmland", List.of("wheat_farm_cycle"));
    }

    public SkillRecord createSugarCaneFarmingSkill() {
        return this.support.skill(
            "sugar_cane_farm_cycle",
            "farm sugar cane near water and harvest only upper segments",
            SkillRegistry.SkillCategory.FARMING,
            Set.of("farming", "sugar_cane", "water_edge"),
            List.of("wheat_farm_cycle"),
            "status:skill.execute:farming:sugar_cane:start",
            "require:block=water@1",
            "set:directive=FARMING_ASSIST",
            "set:requested_farming_action=harvest_special",
            "set:requested_farming_target=sugar_cane",
            "set:workflow=water_edge_replant_height_" + SUGAR_CANE_MAX_HEIGHT,
            "set:target_height=" + SUGAR_CANE_MAX_HEIGHT,
            "expect:move>=1",
            "return:skill.execute:farming:sugar_cane:done"
        );
    }

    public SkillRecord createPumpkinFarmingSkill() {
        return stemSkill("pumpkin_farm_cycle", "pumpkin", List.of("wheat_farm_cycle"));
    }

    public SkillRecord createMelonFarmingSkill() {
        return stemSkill("melon_farm_cycle", "melon", List.of("wheat_farm_cycle"));
    }

    public SkillRecord createNetherWartFarmingSkill() {
        return this.support.skill(
            "nether_wart_farm_cycle",
            "farm nether wart on soul sand for brewing stock",
            SkillRegistry.SkillCategory.FARMING,
            Set.of("farming", "nether_wart", "brewing"),
            List.of("wheat_farm_cycle"),
            "status:skill.execute:farming:nether_wart:start",
            "require:item=nether_wart",
            "require:block=soul_sand@1",
            "set:directive=FARMING_ASSIST",
            "set:requested_farming_action=harvest_ripe",
            "set:requested_farming_target=nether_wart",
            "set:requested_farming_replant=true",
            "set:workflow=brew_stock_cycle",
            "return:skill.execute:farming:nether_wart:done"
        );
    }

    public SkillRecord createCocoaFarmingSkill() {
        return this.support.skill(
            "cocoa_farm_cycle",
            "plant cocoa on jungle logs and harvest when mature",
            SkillRegistry.SkillCategory.FARMING,
            Set.of("farming", "cocoa", "jungle"),
            List.of("wheat_farm_cycle"),
            "status:skill.execute:farming:cocoa:start",
            "require:item=cocoa_beans",
            "set:directive=FARMING_ASSIST",
            "set:requested_farming_action=harvest_special",
            "set:requested_farming_target=cocoa",
            "set:workflow=jungle_log_growth_cycle",
            "return:skill.execute:farming:cocoa:done"
        );
    }

    public SkillRecord createAutoFarmLayoutSkill() {
        return this.support.skill(
            "auto_farm_layout",
            "prepare a nine by nine hydrated farm layout",
            SkillRegistry.SkillCategory.FARMING,
            Set.of("farming", "layout", "hydration"),
            List.of("wheat_farm_cycle"),
            "status:skill.execute:farming:layout:start",
            "set:directive=FARMING_ASSIST",
            "set:requested_farming_action=prepare_farmland",
            "set:requested_farming_target=layout_" + FARM_SIZE,
            "set:workflow=center_water_ring_farmland",
            "set:farm_size=" + FARM_SIZE,
            "expect:move>=1",
            "return:skill.execute:farming:layout:done"
        );
    }

    public SkillRecord createCropGrowthPredictionSkill() {
        return this.support.skill(
            "crop_growth_prediction",
            "estimate growth timing from light hydration and planted crop state",
            SkillRegistry.SkillCategory.FARMING,
            Set.of("farming", "prediction", "growth"),
            List.of("wheat_farm_cycle"),
            "status:skill.execute:farming:prediction:start",
            "set:prediction_mode=growth_eta",
            "set:workflow=light_hydration_progress_scan",
            "set:requested_farming_target=nearby_crops",
            "return:skill.execute:farming:prediction:done"
        );
    }

    public SkillRecord createBoneMealSkill() {
        return this.support.skill(
            "bonemeal_growth_boost",
            "use bonemeal on high value crops with best efficiency",
            SkillRegistry.SkillCategory.FARMING,
            Set.of("farming", "bonemeal", "growth"),
            List.of("crop_growth_prediction"),
            "status:skill.execute:farming:bonemeal:start",
            "require:item=bone_meal",
            "set:directive=FARMING_ASSIST",
            "set:requested_farming_action=apply_bonemeal",
            "set:requested_farming_target=high_value_crop",
            "set:workflow=bone_meal_efficiency_scan",
            "return:skill.execute:farming:bonemeal:done"
        );
    }

    public SkillRecord createFarmExpansionSkill() {
        return this.support.skill(
            "farm_expansion",
            "expand the existing field with another hydrated segment",
            SkillRegistry.SkillCategory.FARMING,
            Set.of("farming", "expansion", "layout"),
            List.of("auto_farm_layout", "irrigation_coverage"),
            "status:skill.execute:farming:expand:start",
            "set:directive=FARMING_ASSIST",
            "set:requested_farming_action=expand_farmland",
            "set:requested_farming_target=adjacent_plot",
            "set:workflow=shared_water_incremental_growth",
            "return:skill.execute:farming:expand:done"
        );
    }

    public SkillRecord createCropRotationSkill() {
        return this.support.skill(
            "crop_rotation",
            "rotate crops across fields to diversify food and trade stock",
            SkillRegistry.SkillCategory.FARMING,
            Set.of("farming", "rotation", "diversity"),
            List.of("wheat_farm_cycle", "potato_farm_cycle", "carrot_farm_cycle"),
            "status:skill.execute:farming:rotation:start",
            "call:wheat_farm_cycle",
            "call:potato_farm_cycle",
            "call:carrot_farm_cycle",
            "set:workflow=rotation_diversity_buffer",
            "return:skill.execute:farming:rotation:done"
        );
    }

    public SkillRecord createHarvestAndReplantSkill() {
        return this.support.skill(
            "harvest_and_replant",
            "harvest ripe crops and replant immediately from seeds or produce",
            SkillRegistry.SkillCategory.FARMING,
            Set.of("farming", "harvest", "replant"),
            List.of("wheat_farm_cycle"),
            "status:skill.execute:farming:harvest_replant:start",
            "set:directive=FARMING_ASSIST",
            "set:requested_farming_action=harvest_ripe",
            "set:requested_farming_target=nearby_crops",
            "set:requested_farming_replant=true",
            "set:workflow=continuous_cycle",
            "return:skill.execute:farming:harvest_replant:done"
        );
    }

    public SkillRecord createIrrigationSkill() {
        return this.support.skill(
            "irrigation_coverage",
            "optimize water placement for hydrated farmland coverage",
            SkillRegistry.SkillCategory.FARMING,
            Set.of("farming", "irrigation", "water"),
            List.of("auto_farm_layout"),
            "status:skill.execute:farming:irrigation:start",
            "set:directive=FARMING_ASSIST",
            "set:requested_farming_action=prepare_farmland",
            "set:requested_farming_target=irrigation_range_" + WATER_HYDRATION_RANGE,
            "set:workflow=hydrate_max_area",
            "return:skill.execute:farming:irrigation:done"
        );
    }

    public SkillRecord createMultiLayerFarmSkill() {
        return this.support.skill(
            "multi_layer_farm",
            "build and operate a vertical farm with ladder connected layers",
            SkillRegistry.SkillCategory.FARMING,
            Set.of("farming", "vertical", "scale"),
            List.of("auto_farm_layout", "farm_expansion"),
            "status:skill.execute:farming:multi_layer:start",
            "set:directive=FARMING_ASSIST",
            "set:requested_farming_action=prepare_farmland",
            "set:requested_farming_target=multi_layer_" + MAX_FARM_LAYERS,
            "set:workflow=vertical_production_stack",
            "return:skill.execute:farming:multi_layer:done"
        );
    }

    private SkillRecord cropSkill(String name, String crop, String workflow, String seedItem, String requiredBlock, List<String> dependencies) {
        return this.support.skill(
            name,
            "farm " + crop + " through plant grow harvest and storage cycle",
            SkillRegistry.SkillCategory.FARMING,
            Set.of("farming", crop, workflow),
            dependencies,
            "status:skill.execute:farming:" + crop + ":start",
            "require:item=" + seedItem,
            "require:block=" + requiredBlock + "@1",
            "set:directive=FARMING_ASSIST",
            "set:requested_farming_action=harvest_ripe",
            "set:requested_farming_target=" + crop,
            "set:requested_farming_replant=true",
            "set:workflow=" + workflow,
            "expect:move>=1",
            "return:skill.execute:farming:" + crop + ":done"
        );
    }

    private SkillRecord stemSkill(String name, String crop, List<String> dependencies) {
        return this.support.skill(
            name,
            "farm " + crop + " by preserving stem and harvesting spawned blocks",
            SkillRegistry.SkillCategory.FARMING,
            Set.of("farming", crop, "stem"),
            dependencies,
            "status:skill.execute:farming:" + crop + ":start",
            "set:directive=FARMING_ASSIST",
            "set:requested_farming_action=harvest_special",
            "set:requested_farming_target=" + crop,
            "set:workflow=stem_preserve_repeat",
            "return:skill.execute:farming:" + crop + ":done"
        );
    }
}
