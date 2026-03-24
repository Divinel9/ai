package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.task.skill.SkillLibrary;
import dev.aicompanion.mod.task.skill.SkillRecord;
import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class AnimalSkillSet {
    public static final int BREEDING_COOLDOWN_TICKS = 6000;
    public static final int EGG_SCAN_RADIUS = 10;
    public static final int PASTURE_SIZE = 16;
    public static final double LURE_RANGE = 8.0D;
    public static final int DEFAULT_TARGET_POPULATION = 10;
    public static final int MIN_KEEP_ALIVE = 2;

    private final GatherSkillSetSupport support = new GatherSkillSetSupport();

    public List<SkillRecord> allSkills() {
        List<SkillRecord> skills = new ArrayList<>();
        skills.add(createCowBreedingSkill());
        skills.add(createSheepBreedingSkill());
        skills.add(createPigBreedingSkill());
        skills.add(createChickenBreedingSkill());
        skills.add(createRabbitBreedingSkill());
        skills.add(createSheepShearingSkill());
        skills.add(createMilkCollectionSkill());
        skills.add(createEggCollectionSkill());
        skills.add(createPastureSkill());
        skills.add(createAnimalLuringSkill());
        skills.add(createBreedingProgramSkill());
        skills.add(createAnimalSlaughterSkill());
        skills.add(createAutoRanchSkill());
        skills.add(createBeeKeepingSkill());
        skills.add(createHorseTamingSkill());
        skills.add(createWolfTamingSkill());
        skills.add(createCatTamingSkill());
        return List.copyOf(skills);
    }

    public void registerAll(SkillLibrary library) {
        this.support.registerAll(library, allSkills());
    }

    public SkillRecord createCowBreedingSkill() {
        return breedingSkill("cow_breeding_cycle", "cow", "wheat", List.of());
    }

    public SkillRecord createSheepBreedingSkill() {
        return breedingSkill("sheep_breeding_cycle", "sheep", "wheat", List.of("cow_breeding_cycle"));
    }

    public SkillRecord createPigBreedingSkill() {
        return breedingSkill("pig_breeding_cycle", "pig", "carrot", List.of("cow_breeding_cycle"));
    }

    public SkillRecord createChickenBreedingSkill() {
        return breedingSkill("chicken_breeding_cycle", "chicken", "wheat_seeds", List.of("cow_breeding_cycle"));
    }

    public SkillRecord createRabbitBreedingSkill() {
        return breedingSkill("rabbit_breeding_cycle", "rabbit", "carrot", List.of("cow_breeding_cycle"));
    }

    public SkillRecord createSheepShearingSkill() {
        return animalActionSkill("sheep_shearing_cycle", "sheep", "shear_sheep", List.of(), "require:item=shears", "set:workflow=wool_collect");
    }

    public SkillRecord createMilkCollectionSkill() {
        return animalActionSkill("milk_collection_cycle", "cow", "milk_cow", List.of(), "require:item=bucket", "set:workflow=milk_collect");
    }

    public SkillRecord createEggCollectionSkill() {
        return this.support.skill(
            "egg_collection_cycle",
            "collect eggs around chicken pens on a periodic route",
            SkillRegistry.SkillCategory.UTILITY,
            Set.of("animal", "egg", "collection"),
            List.of(),
            "status:skill.execute:animal:egg_collect:start",
            "set:directive=ANIMALS_ASSIST",
            "set:requested_animal_action=collect_eggs",
            "set:requested_animal_target=chicken",
            "set:scan_radius=" + EGG_SCAN_RADIUS,
            "set:workflow=egg_route_collect",
            "return:skill.execute:animal:egg_collect:done"
        );
    }

    public SkillRecord createPastureSkill() {
        return this.support.skill(
            "pasture_management",
            "prepare separate pens and move animals into a managed pasture",
            SkillRegistry.SkillCategory.UTILITY,
            Set.of("animal", "pasture", "pen"),
            List.of("animal_lure_route"),
            "status:skill.execute:animal:pasture:start",
            "set:directive=ANIMALS_ASSIST",
            "set:requested_animal_action=lure_animals",
            "set:requested_animal_target=animal",
            "set:pasture_size=" + PASTURE_SIZE,
            "set:workflow=pen_build_and_fill",
            "return:skill.execute:animal:pasture:done"
        );
    }

    public SkillRecord createAnimalLuringSkill() {
        return this.support.skill(
            "animal_lure_route",
            "lure target animals into the active pen using matching food",
            SkillRegistry.SkillCategory.UTILITY,
            Set.of("animal", "lure", "routing"),
            List.of(),
            "status:skill.execute:animal:lure:start",
            "set:directive=ANIMALS_ASSIST",
            "set:requested_animal_action=lure_animals",
            "set:requested_animal_target=animal",
            "set:lure_range=" + LURE_RANGE,
            "set:workflow=target_food_follow",
            "expect:move>=1",
            "return:skill.execute:animal:lure:done"
        );
    }

    public SkillRecord createBreedingProgramSkill() {
        return this.support.skill(
            "breeding_program_manager",
            "maintain target populations by breeding below quota and pausing at target",
            SkillRegistry.SkillCategory.UTILITY,
            Set.of("animal", "breeding", "quota"),
            List.of("cow_breeding_cycle", "sheep_breeding_cycle", "pig_breeding_cycle", "chicken_breeding_cycle", "rabbit_breeding_cycle"),
            "status:skill.execute:animal:program:start",
            "call:cow_breeding_cycle",
            "call:sheep_breeding_cycle",
            "call:pig_breeding_cycle",
            "set:target_population=" + DEFAULT_TARGET_POPULATION,
            "set:cooldown_ticks=" + BREEDING_COOLDOWN_TICKS,
            "return:skill.execute:animal:program:done"
        );
    }

    public SkillRecord createAnimalSlaughterSkill() {
        return this.support.skill(
            "animal_slaughter_balance",
            "cull only surplus animals while preserving a breeding base",
            SkillRegistry.SkillCategory.UTILITY,
            Set.of("animal", "slaughter", "balance"),
            List.of("breeding_program_manager"),
            "status:skill.execute:animal:slaughter:start",
            "set:directive=ANIMALS_ASSIST",
            "set:requested_animal_action=slaughter_animals",
            "set:requested_animal_target=surplus",
            "set:min_keep_alive=" + MIN_KEEP_ALIVE,
            "set:workflow=surplus_only_cull",
            "return:skill.execute:animal:slaughter:done"
        );
    }

    public SkillRecord createAutoRanchSkill() {
        return this.support.skill(
            "auto_ranch_cycle",
            "combine breeding collection and surplus control for a full ranch loop",
            SkillRegistry.SkillCategory.UTILITY,
            Set.of("animal", "ranch", "automation"),
            List.of("breeding_program_manager", "animal_slaughter_balance", "egg_collection_cycle", "milk_collection_cycle", "sheep_shearing_cycle"),
            "status:skill.execute:animal:auto_ranch:start",
            "call:breeding_program_manager",
            "call:sheep_shearing_cycle",
            "call:milk_collection_cycle",
            "call:egg_collection_cycle",
            "call:animal_slaughter_balance",
            "return:skill.execute:animal:auto_ranch:done"
        );
    }

    public SkillRecord createBeeKeepingSkill() {
        return animalActionSkill("beekeeping_cycle", "bee", "harvest_honey", List.of(), "set:workflow=campfire_safe_honey");
    }

    public SkillRecord createHorseTamingSkill() {
        return animalActionSkill("horse_taming_cycle", "horse", "tame_horse", List.of(), "set:workflow=mount_retry_select");
    }

    public SkillRecord createWolfTamingSkill() {
        return animalActionSkill("wolf_taming_cycle", "wolf", "tame_wolf", List.of(), "require:item=bone", "set:workflow=companion_guard");
    }

    public SkillRecord createCatTamingSkill() {
        return animalActionSkill("cat_taming_cycle", "cat", "tame_cat", List.of(), "require:item=cod", "set:workflow=stealth_approach");
    }

    private SkillRecord breedingSkill(String name, String animal, String requiredItem, List<String> dependencies) {
        return this.support.skill(
            name,
            "breed " + animal + " pairs and respect cooldown windows",
            SkillRegistry.SkillCategory.UTILITY,
            Set.of("animal", animal, "breeding"),
            dependencies,
            "status:skill.execute:animal:" + animal + ":breed:start",
            "require:item=" + requiredItem,
            "require:entity=" + animal + "@2",
            "set:directive=ANIMALS_ASSIST",
            "set:requested_animal_action=breed_animals",
            "set:requested_animal_target=" + animal,
            "set:cooldown_ticks=" + BREEDING_COOLDOWN_TICKS,
            "set:workflow=pair_feed_and_count",
            "expect:move>=1",
            "return:skill.execute:animal:" + animal + ":breed:done"
        );
    }

    private SkillRecord animalActionSkill(String name, String animal, String action, List<String> dependencies, String... extraLines) {
        List<String> lines = new ArrayList<>();
        lines.add("status:skill.execute:animal:" + animal + ":start");
        lines.add("set:directive=ANIMALS_ASSIST");
        lines.add("set:requested_animal_action=" + action);
        lines.add("set:requested_animal_target=" + animal);
        lines.add("expect:move>=1");
        for (String extraLine : extraLines) {
            if (extraLine != null && !extraLine.isBlank()) {
                lines.add(extraLine);
            }
        }
        lines.add("return:skill.execute:animal:" + animal + ":done");
        return this.support.skill(name, "animal skill for " + animal + " action " + action, SkillRegistry.SkillCategory.UTILITY, new java.util.LinkedHashSet<>(java.util.List.of("animal", animal, action)), dependencies, lines.toArray(String[]::new));
    }
}
