package dev.aicompanion.mod.skill;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.skill.impl.CraftSkill;
import dev.aicompanion.mod.testutil.MinecraftBootstrapExtension;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies all 50 registered skills' contracts without requiring a running Minecraft world.
 * Tests creation, manifest validity, missing-args resilience, item resolution, and planner args parsing.
 */
@ExtendWith(MinecraftBootstrapExtension.class)
class SkillContractTest {

    /** All 50 skill names registered in DefaultSkillRegistry. */
    private static final List<String> ALL_SKILL_NAMES = List.of(
        // Movement & Navigation
        "goto", "follow", "stay", "explore", "retreat", "flee",
        "patrol", "guard_area", "ride", "use_portal", "build_bridge",
        // Mining & Building
        "mine_block", "place_block", "build_structure", "dig_area", "light_area",
        // Combat
        "attack", "defend", "equip_best_weapon",
        // Farming & Gathering
        "harvest_crops", "till_soil", "plant_seed", "fish",
        "collect_eggs", "harvest_honey", "pickup_items",
        // Animal Husbandry
        "feed", "breed", "shear", "milk", "tame",
        // Crafting & Processing
        "craft", "smelt", "cook", "brew", "repair", "enchant",
        // Inventory Management
        "store", "take", "sort_inventory", "give_item",
        "return_item", "drop_item", "accept_item",
        // Survival
        "eat", "sleep",
        // Villager Interaction
        "trade", "find_villager",
        // Information & Observation
        "scan_area",
        // Emote
        "emote"
    );

    /** Skills that typically need args -- creation with empty args must NOT crash. */
    private static final List<String> ARGS_REQUIRED_SKILLS = List.of(
        "goto", "mine_block", "place_block", "build_structure", "craft",
        "smelt", "cook", "brew", "attack", "give_item", "return_item",
        "drop_item", "take", "trade", "find_villager", "explore",
        "scan_area", "emote", "ride", "use_portal", "patrol", "guard_area",
        "dig_area"
    );

    private static DefaultSkillRegistry registry;

    @BeforeAll
    static void setUp() {
        registry = new DefaultSkillRegistry();
    }

    // ── Test 1: Every skill can be created ──────────────────────────────────

    @Test
    void allSkillsCreatable() {
        for (String skillName : ALL_SKILL_NAMES) {
            Skill skill = registry.create(skillName, new JsonObject());
            assertNotNull(skill, skillName + " creation failed");
        }
    }

    @Test
    void registryCoversAllExpectedSkills() {
        // Verify our list matches the actual registry size
        int createdCount = 0;
        for (String skillName : ALL_SKILL_NAMES) {
            if (registry.create(skillName, new JsonObject()) != null) {
                createdCount++;
            }
        }
        assertEquals(ALL_SKILL_NAMES.size(), createdCount,
            "Some skill names in ALL_SKILL_NAMES are not found in DefaultSkillRegistry");
    }

    // ── Test 2: Every skill has valid manifest ──────────────────────────────

    @Test
    void allManifestsValid() {
        for (String skillName : ALL_SKILL_NAMES) {
            Skill skill = registry.create(skillName, new JsonObject());
            assertNotNull(skill, skillName + " creation returned null");

            SkillManifest manifest = skill.manifest();
            assertNotNull(manifest, skillName + " manifest() returned null");
            assertTrue(manifest.timeoutTicks() > 0,
                skillName + " manifest timeoutTicks must be > 0, got " + manifest.timeoutTicks());
            assertNotNull(manifest.name(),
                skillName + " manifest name must not be null");
        }
    }

    @Test
    void manifestNameMatchesSkillName() {
        for (String skillName : ALL_SKILL_NAMES) {
            Skill skill = registry.create(skillName, new JsonObject());
            assertNotNull(skill, skillName + " creation returned null");
            assertEquals(skill.name(), skill.manifest().name(),
                "manifest.name() must match skill.name() for " + skillName);
        }
    }

    @Test
    void allSkillDescriptorsExist() {
        for (String skillName : ALL_SKILL_NAMES) {
            SkillDescriptor desc = registry.descriptor(skillName);
            assertNotNull(desc, skillName + " has no SkillDescriptor");
            assertEquals(skillName, desc.name(),
                "descriptor.name() mismatch for " + skillName);
        }
    }

    // ── Test 3: Missing args produce clean failure ──────────────────────────

    @Test
    void missingArgsProduceCleanFailure() {
        for (String skillName : ARGS_REQUIRED_SKILLS) {
            assertDoesNotThrow(() -> {
                Skill skill = registry.create(skillName, new JsonObject());
                assertNotNull(skill, skillName + " creation with empty args returned null");
            }, skillName + " threw exception on empty args");
        }
    }

    @Test
    void nullArgsProduceCleanFailure() {
        for (String skillName : ALL_SKILL_NAMES) {
            assertDoesNotThrow(() -> {
                Skill skill = registry.create(skillName, null);
                assertNotNull(skill, skillName + " creation with null args returned null");
            }, skillName + " threw exception on null args");
        }
    }

    // ── Test 4: CraftSkill item resolution ──────────────────────────────────

    @Test
    void craftResolveItemId_woodenPickaxeNotOakPlanks() {
        CraftSkill skill = new CraftSkill("wooden_pickaxe", 1);
        // resolvedId is a private field -- use reflection to verify the exact bug
        String resolvedId = getFieldValue(skill, "resolvedId", String.class);
        assertEquals("wooden_pickaxe", resolvedId,
            "wooden_pickaxe must resolve to wooden_pickaxe, NOT oak_planks");
    }

    @Test
    void craftResolveItemId_underscorePreservesId() {
        // Any input with underscore should be preserved as-is (not alias-matched)
        for (String id : List.of("stone_pickaxe", "iron_sword", "diamond_pickaxe",
                                  "crafting_table", "iron_chestplate")) {
            CraftSkill skill = new CraftSkill(id, 1);
            String resolvedId = getFieldValue(skill, "resolvedId", String.class);
            assertEquals(id, resolvedId,
                id + " should resolve to itself, not an alias");
        }
    }

    @Test
    void craftResolveItemId_aliasesResolveCorrectly() {
        // Korean alias tests
        CraftSkill skill1 = new CraftSkill("작업대", 1);
        assertEquals("crafting_table", getFieldValue(skill1, "resolvedId", String.class));

        CraftSkill skill2 = new CraftSkill("철검", 1);
        assertEquals("iron_sword", getFieldValue(skill2, "resolvedId", String.class));

        // English alias tests
        CraftSkill skill3 = new CraftSkill("planks", 1);
        assertEquals("oak_planks", getFieldValue(skill3, "resolvedId", String.class));
    }

    @Test
    void craftResolveItemId_minecraftPrefixStripped() {
        CraftSkill skill = new CraftSkill("minecraft:diamond_sword", 1);
        String resolvedId = getFieldValue(skill, "resolvedId", String.class);
        assertEquals("diamond_sword", resolvedId,
            "minecraft: prefix should be stripped");
    }

    // ── Test 5: Planner args parsing ────────────────────────────────────────

    @Test
    void plannerArgs_digArea() {
        JsonObject args = new JsonObject();
        args.addProperty("length", 8);
        args.addProperty("width", 1);
        args.addProperty("height", 2);
        args.addProperty("direction", "forward");
        Skill dig = registry.create("dig_area", args);
        assertNotNull(dig, "dig_area creation with valid args failed");
        assertEquals("dig_area", dig.name());
    }

    @Test
    void plannerArgs_mineBlock() {
        JsonObject args = new JsonObject();
        args.addProperty("block", "oak_log");
        args.addProperty("count", 8);
        Skill mine = registry.create("mine_block", args);
        assertNotNull(mine, "mine_block creation with valid args failed");
        assertEquals("mine_block", mine.name());
    }

    @Test
    void plannerArgs_giveItem() {
        JsonObject args = new JsonObject();
        args.addProperty("item", "diamond");
        args.addProperty("count", 3);
        Skill give = registry.create("give_item", args);
        assertNotNull(give, "give_item creation with valid args failed");
        assertEquals("give_item", give.name());
    }

    @Test
    void plannerArgs_craft() {
        JsonObject args = new JsonObject();
        args.addProperty("item", "wooden_pickaxe");
        args.addProperty("count", 1);
        Skill craft = registry.create("craft", args);
        assertNotNull(craft, "craft creation with valid args failed");
        assertEquals("craft", craft.name());
    }

    @Test
    void plannerArgs_goto() {
        JsonObject args = new JsonObject();
        args.addProperty("x", 100);
        args.addProperty("y", 64);
        args.addProperty("z", -200);
        Skill go = registry.create("goto", args);
        assertNotNull(go, "goto creation with valid args failed");
        assertEquals("goto", go.name());
    }

    @Test
    void plannerArgs_buildStructure() {
        JsonObject args = new JsonObject();
        args.addProperty("type", "shelter");
        args.addProperty("x", 120);
        args.addProperty("y", 64);
        args.addProperty("z", -32);
        Skill build = registry.create("build_structure", args);
        assertNotNull(build, "build_structure creation with valid args failed");
        assertEquals("build_structure", build.name());
    }

    @Test
    void plannerArgs_smelt() {
        JsonObject args = new JsonObject();
        args.addProperty("item", "iron_ore");
        args.addProperty("count", 8);
        Skill smelt = registry.create("smelt", args);
        assertNotNull(smelt, "smelt creation with valid args failed");
        assertEquals("smelt", smelt.name());
    }

    @Test
    void plannerArgs_placeBlock() {
        JsonObject args = new JsonObject();
        args.addProperty("block", "cobblestone");
        args.addProperty("x", 10);
        args.addProperty("y", 64);
        args.addProperty("z", 20);
        Skill place = registry.create("place_block", args);
        assertNotNull(place, "place_block creation with valid args failed");
        assertEquals("place_block", place.name());
    }

    // ── Test: Alias resolution works ────────────────────────────────────────

    @Test
    void aliasResolution() {
        // "go" is an alias for "goto"
        Skill go = registry.create("go", new JsonObject());
        assertNotNull(go, "alias 'go' should resolve to 'goto'");
        assertEquals("goto", go.name());

        // "make" is an alias for "craft"
        Skill make = registry.create("make", new JsonObject());
        assertNotNull(make, "alias 'make' should resolve to 'craft'");
        assertEquals("craft", make.name());

        // "fight" is an alias for "attack"
        Skill fight = registry.create("fight", new JsonObject());
        assertNotNull(fight, "alias 'fight' should resolve to 'attack'");
        assertEquals("attack", fight.name());
    }

    @Test
    void unknownSkillReturnsNull() {
        Skill skill = registry.create("nonexistent_skill_xyz", new JsonObject());
        assertNull(skill, "Unknown skill name should return null, not throw");
    }

    // ── Utility ─────────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private static <T> T getFieldValue(Object obj, String fieldName, Class<T> type) {
        try {
            Field field = obj.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            return (T) field.get(obj);
        } catch (ReflectiveOperationException e) {
            fail("Could not read field '" + fieldName + "' from " + obj.getClass().getSimpleName() + ": " + e);
            return null; // unreachable
        }
    }
}
